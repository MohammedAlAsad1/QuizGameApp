package com.example.quizgameapp.utils;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.example.quizgameapp.models.Question;
import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.java.GenerativeModelFutures;
import com.google.ai.client.generativeai.type.Content;
import com.google.ai.client.generativeai.type.GenerateContentResponse;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;



import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;


import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class GeminiHelper {
    private static final String TAG = "GeminiHelper";
    private static final String API_KEY = "AIzaSyCxxxxxxxxxxxxxx"; // ضع مفتاح API الخاص بك هنا

    private GenerativeModelFutures model;
    private Executor executor = Executors.newSingleThreadExecutor();

    public interface QuestionsCallback {
        void onSuccess(List<Question> questions);
        void onError(String error);
    }

    public GeminiHelper() {
        try {
            GenerativeModel gm = new GenerativeModel("gemini-pro", API_KEY);
            model = GenerativeModelFutures.from(gm);
        } catch (Exception e) {
            Log.e(TAG, "خطأ في تهيئة Gemini", e);
        }
    }

    // ===================== دوال استخراج النص من الملفات (static) =====================

    public static String extractTextFromPDF(Context context, Uri uri) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            PDDocument document = PDDocument.load(inputStream);
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            document.close();
            inputStream.close();
            return text;
        } catch (Exception e) {
            Log.e(TAG, "خطأ في استخراج النص من PDF", e);
            return "";
        }
    }

    public static String extractTextFromWord(Context context, Uri uri) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            XWPFDocument document = new XWPFDocument(inputStream);
            StringBuilder text = new StringBuilder();

            for (XWPFParagraph paragraph : document.getParagraphs()) {
                text.append(paragraph.getText()).append("\n");
            }

            document.close();
            inputStream.close();
            return text.toString();
        } catch (Exception e) {
            Log.e(TAG, "خطأ في استخراج النص من Word", e);
            return "";
        }
    }

    public static String extractTextFromTextFile(Context context, Uri uri) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            inputStream.close();
            return sb.toString();
        } catch (Exception e) {
            Log.e(TAG, "خطأ في استخراج النص من ملف نصي", e);
            return "";
        }
    }

    // ===================== إنشاء الأسئلة باستخدام AI =====================

    public void generateQuestionsFromText(String text, int numberOfQuestions, QuestionsCallback callback) {
        String prompt = createPrompt(text, numberOfQuestions);

        Content content = new Content.Builder()
                .addText(prompt)
                .build();

        ListenableFuture<GenerateContentResponse> response = model.generateContent(content);

        Futures.addCallback(response, new FutureCallback<GenerateContentResponse>() {
            @Override
            public void onSuccess(GenerateContentResponse result) {
                String responseText = result.getText();
                Log.d(TAG, "رد Gemini: " + responseText);

                List<Question> questions = parseQuestionsFromResponse(responseText);

                if (questions.isEmpty()) {
                    callback.onError("لم يتم استخراج أسئلة من الرد");
                } else {
                    callback.onSuccess(questions);
                }
            }

            @Override
            public void onFailure(Throwable t) {
                Log.e(TAG, "فشل الاتصال بـ Gemini", t);
                callback.onError("فشل الاتصال بـ Gemini: " + t.getMessage());
            }
        }, executor);
    }

    private String createPrompt(String text, int numberOfQuestions) {
        return "أنت مساعد تعليمي متخصص في إنشاء أسئلة اختبار.\n\n" +
                "بناءً على النص التالي، قم بإنشاء " + numberOfQuestions + " أسئلة اختبار.\n" +
                "لكل سؤال، يجب أن تحتوي على:\n" +
                "1. نص السؤال\n" +
                "2. 4 خيارات (أ، ب، ج، د)\n" +
                "3. الإجابة الصحيحة (أ، ب، ج، د)\n\n" +
                "قم بتنسيق الإجابة بهذا الشكل:\n" +
                "سؤال: [نص السؤال]\n" +
                "أ: [الخيار الأول]\n" +
                "ب: [الخيار الثاني]\n" +
                "ج: [الخيار الثالث]\n" +
                "د: [الخيار الرابع]\n" +
                "الإجابة: [أ/ب/ج/د]\n\n" +
                "---\n" +
                "النص:\n" + text + "\n" +
                "---\n\n" +
                "قم بإنشاء " + numberOfQuestions + " أسئلة فقط. ركز على أهم النقاط في النص.";
    }

    private List<Question> parseQuestionsFromResponse(String response) {
        List<Question> questions = new ArrayList<>();
        String[] lines = response.split("\n");

        String currentQuestion = null;
        List<String> currentOptions = new ArrayList<>();
        int currentAnswer = -1;

        for (String line : lines) {
            line = line.trim();

            if (line.startsWith("سؤال:")) {
                if (currentQuestion != null && currentOptions.size() == 4 && currentAnswer != -1) {
                    questions.add(new Question(currentQuestion, currentOptions, currentAnswer));
                }
                currentQuestion = line.substring(4).trim();
                currentOptions.clear();
                currentAnswer = -1;
            }
            else if (line.matches("^[أبجد]:.*")) {
                String option = line.substring(2).trim();
                currentOptions.add(option);
            }
            else if (line.startsWith("الإجابة:")) {
                String answer = line.substring(5).trim();
                if (answer.equals("أ")) currentAnswer = 0;
                else if (answer.equals("ب")) currentAnswer = 1;
                else if (answer.equals("ج")) currentAnswer = 2;
                else if (answer.equals("د")) currentAnswer = 3;
            }
        }

        if (currentQuestion != null && currentOptions.size() == 4 && currentAnswer != -1) {
            questions.add(new Question(currentQuestion, currentOptions, currentAnswer));
        }

        return questions;
    }
}