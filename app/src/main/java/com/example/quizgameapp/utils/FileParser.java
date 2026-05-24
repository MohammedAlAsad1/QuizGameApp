package com.example.quizgameapp.utils;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.example.quizgameapp.models.Question;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class FileParser {
    private static final String TAG = "FileParser";

    // ===================== واجهة الاستماع =====================
    public interface ParseCallback {
        void onSuccess(List<Question> questions);  // عند نجاح التحليل
        void onError(String error);                 // عند حدوث خطأ
    }

    // ===================== الدالة الرئيسية لتحليل الملف =====================
    public static void parseFile(Context context, Uri uri, ParseCallback callback) {
        String mimeType = context.getContentResolver().getType(uri);

        if (mimeType == null) {
            callback.onError("لا يمكن تحديد نوع الملف");
            return;
        }

        if (mimeType.equals("application/vnd.ms-excel") ||
                mimeType.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) {
            parseExcelFile(context, uri, callback);
        } else {
            callback.onError("الرجاء استخدام ملف Excel فقط حالياً");
        }
    }

    // ===================== تحليل ملف Excel =====================
    public static void parseExcelFile(Context context, Uri uri, ParseCallback callback) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            Workbook workbook;

            String filePath = uri.getPath();
            if (filePath != null && filePath.endsWith(".xlsx")) {
                workbook = new XSSFWorkbook(inputStream);  // Excel 2007+
            } else {
                workbook = new HSSFWorkbook(inputStream);  // Excel 97-2003
            }

            Sheet sheet = workbook.getSheetAt(0);  // أول صفحة في الملف
            List<Question> questions = new ArrayList<>();

            int startRow = 1;  // تخطي رأس الجدول (الصف الأول)

            for (int i = startRow; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                try {
                    // قراءة السؤال من العمود الأول
                    String questionText = getCellStringValue(row.getCell(0));
                    if (questionText == null || questionText.trim().isEmpty()) {
                        continue;
                    }

                    // قراءة الخيارات من الأعمدة 1-4
                    List<String> options = new ArrayList<>();
                    for (int j = 1; j <= 4; j++) {
                        String option = getCellStringValue(row.getCell(j));
                        options.add(option != null && !option.isEmpty() ? option : "خيار " + j);
                    }

                    // قراءة الإجابة الصحيحة من العمود الخامس
                    String correctAnswerStr = getCellStringValue(row.getCell(5));
                    int correctAnswerIndex = parseCorrectAnswer(correctAnswerStr, options);

                    // إنشاء كائن السؤال
                    Question question = new Question(questionText, options, correctAnswerIndex);
                    questions.add(question);

                } catch (Exception e) {
                    Log.e(TAG, "Error parsing row " + i, e);
                }
            }

            workbook.close();
            inputStream.close();

            if (questions.isEmpty()) {
                callback.onError("لم يتم العثور على أسئلة في الملف");
            } else {
                callback.onSuccess(questions);
            }

        } catch (Exception e) {
            Log.e(TAG, "Error parsing Excel file", e);
            callback.onError("خطأ في قراءة الملف: " + e.getMessage());
        }
    }

    // ===================== تحويل قيمة الخلية إلى نص =====================
    private static String getCellStringValue(Cell cell) {
        if (cell == null) return "";

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();           // نص عادي
            case NUMERIC:
                double numericValue = cell.getNumericCellValue();
                if (numericValue == (long) numericValue) {
                    return String.valueOf((long) numericValue);  // رقم صحيح
                }
                return String.valueOf(numericValue);        // رقم عشري
            default:
                return "";
        }
    }

    // ===================== تحويل نص الإجابة إلى رقم (0-3) =====================
    private static int parseCorrectAnswer(String answerStr, List<String> options) {
        if (answerStr == null || answerStr.isEmpty()) return 0;

        answerStr = answerStr.trim().toUpperCase();

        // إذا كانت الإجابة حرف (A, B, C, D)
        if (answerStr.length() == 1) {
            char c = answerStr.charAt(0);
            if (c >= 'A' && c <= 'D') {
                return c - 'A';
            }
        }

        // إذا كانت الإجابة رقم (1, 2, 3, 4)
        try {
            int num = Integer.parseInt(answerStr);
            if (num >= 1 && num <= 4) {
                return num - 1;
            }
        } catch (NumberFormatException e) {
            // تجاهل
        }

        return 0;  // افتراضي: الخيار الأول
    }

    // ===================== تحليل الملف مع خيارات متقدمة (عدد الأسئلة، الصعوبة، النوع) =====================
    public static void parseFileWithOptions(Context context, Uri uri, int questionCount,
                                            String difficulty, String questionType,
                                            ParseCallback callback) {
        try {
            String text = "";
            String mimeType = context.getContentResolver().getType(uri);

            // استخراج النص حسب نوع الملف
            if (mimeType != null && mimeType.equals("application/pdf")) {
                text = extractTextFromPDF(context, uri);           // PDF
            } else if (mimeType != null && (mimeType.equals("application/msword") ||
                    mimeType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))) {
                text = extractTextFromWord(context, uri);          // Word
            } else if (mimeType != null && (mimeType.equals("application/vnd.ms-excel") ||
                    mimeType.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))) {
                parseExcelFile(context, uri, callback);            // Excel
                return;
            } else {
                // ملف نصي عادي
                InputStream inputStream = context.getContentResolver().openInputStream(uri);
                BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                text = sb.toString();
                inputStream.close();
            }

            if (text.isEmpty()) {
                callback.onError("لم يتم استخراج نص من الملف");
                return;
            }

            // تحليل النص حسب الخيارات
            List<Question> questions = parseTextWithOptions(text, questionCount, difficulty, questionType);

            if (questions.isEmpty()) {
                callback.onError("لم يتم العثور على أسئلة في الملف");
            } else {
                callback.onSuccess(questions);
            }

        } catch (Exception e) {
            Log.e(TAG, "خطأ في تحليل الملف", e);
            callback.onError("خطأ في قراءة الملف: " + e.getMessage());
        }
    }

    // ===================== استخراج النص من ملف PDF =====================
    private static String extractTextFromPDF(Context context, Uri uri) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            PDDocument document = PDDocument.load(inputStream);          // تحميل ملف PDF
            PDFTextStripper stripper = new PDFTextStripper();            // مستخرج النص
            String text = stripper.getText(document);                    // استخراج النص
            document.close();
            inputStream.close();
            return text;
        } catch (Exception e) {
            return "";
        }
    }

    // ===================== استخراج النص من ملف Word =====================
    private static String extractTextFromWord(Context context, Uri uri) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            XWPFDocument document = new XWPFDocument(inputStream);       // تحميل ملف Word
            StringBuilder text = new StringBuilder();
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                text.append(paragraph.getText()).append("\n");           // إضافة كل فقرة
            }
            document.close();
            inputStream.close();
            return text.toString();
        } catch (Exception e) {
            return "";
        }
    }

    // ===================== تحليل النص مع الخيارات (الصعوبة، النوع) =====================
    private static List<Question> parseTextWithOptions(String text, int questionCount,
                                                       String difficulty, String questionType) {
        // استخراج جميع الأسئلة من النص
        List<Question> allQuestions = parseTextFormat(text);
        List<Question> filteredQuestions = new ArrayList<>();

        // فلترة الأسئلة حسب مستوى الصعوبة (محاكاة بسيطة)
        for (Question q : allQuestions) {
            if (difficulty.equals("easy") && q.getText().length() < 50) {
                filteredQuestions.add(q);           // سؤال سهل: نص قصير
            } else if (difficulty.equals("medium") && q.getText().length() >= 50 && q.getText().length() < 100) {
                filteredQuestions.add(q);           // سؤال متوسط: نص متوسط
            } else if (difficulty.equals("hard") && q.getText().length() >= 100) {
                filteredQuestions.add(q);           // سؤال صعب: نص طويل
            } else if (difficulty.equals("medium")) {
                filteredQuestions.add(q);           // افتراضي
            }
        }

        // إذا لم يتم العثور على أسئلة بالصعوبة المطلوبة، استخدم كل الأسئلة
        if (filteredQuestions.isEmpty()) {
            filteredQuestions = allQuestions;
        }

        // أخذ العدد المطلوب من الأسئلة (أو كل الأسئلة إن كانت أقل)
        int maxCount = Math.min(questionCount, filteredQuestions.size());
        return filteredQuestions.subList(0, maxCount);
    }

    // ===================== تحليل النص العادي واستخراج الأسئلة =====================
    private static List<Question> parseTextFormat(String text) {
        List<Question> questions = new ArrayList<>();
        String[] lines = text.split("\n");

        String currentQuestion = null;
        List<String> currentOptions = new ArrayList<>();
        int currentAnswer = -1;

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            // تنسيق: 1. نص السؤال (أرقام)
            if (line.matches("^\\d+\\..*")) {
                // حفظ السؤال السابق
                if (currentQuestion != null && currentOptions.size() == 4 && currentAnswer != -1) {
                    questions.add(new Question(currentQuestion, currentOptions, currentAnswer));
                }
                // بدء سؤال جديد
                currentQuestion = line.substring(line.indexOf('.') + 1).trim();
                currentOptions.clear();
                currentAnswer = -1;
            }
            // تنسيق: سؤال: نص السؤال
            else if (line.startsWith("سؤال:") || line.startsWith("Question:")) {
                if (currentQuestion != null && currentOptions.size() == 4 && currentAnswer != -1) {
                    questions.add(new Question(currentQuestion, currentOptions, currentAnswer));
                }
                currentQuestion = line.substring(line.indexOf(':') + 1).trim();
                currentOptions.clear();
                currentAnswer = -1;
            }
            // الخيارات: أ. نص الخيار
            else if (line.matches("^[أ-د][\\.\\)\\-].*") || line.matches("^[A-Da-d][\\.\\)\\-].*")) {
                String option = line.substring(line.indexOf('.') + 1).trim();
                if (option.isEmpty() && line.length() > 2) {
                    option = line.substring(2).trim();
                }
                currentOptions.add(option);
            }
            // الخيارات: أ- نص الخيار
            else if (line.matches("^[أ-د]-.*") || line.matches("^[A-Da-d]-.*")) {
                String option = line.substring(2).trim();
                currentOptions.add(option);
            }
            // الإجابة: الإجابة: أ
            else if (line.toLowerCase().startsWith("answer:") ||
                    line.startsWith("الإجابة:") ||
                    line.startsWith("الجواب:")) {
                String answer = line.substring(line.indexOf(':') + 1).trim();
                if (answer.length() == 1) {
                    char c = answer.charAt(0);
                    if (c == 'أ' || c == 'ا') currentAnswer = 0;
                    else if (c == 'ب') currentAnswer = 1;
                    else if (c == 'ج') currentAnswer = 2;
                    else if (c == 'د') currentAnswer = 3;
                    else if (c == 'A' || c == 'a') currentAnswer = 0;
                    else if (c == 'B' || c == 'b') currentAnswer = 1;
                    else if (c == 'C' || c == 'c') currentAnswer = 2;
                    else if (c == 'D' || c == 'd') currentAnswer = 3;
                }
            }
            // إذا كان السطر يبدو كسؤال (ينتهي بعلامة استفهام)
            else if ((line.endsWith("؟") || line.endsWith("?")) && currentQuestion == null) {
                if (currentQuestion != null && currentOptions.size() == 4 && currentAnswer != -1) {
                    questions.add(new Question(currentQuestion, currentOptions, currentAnswer));
                }
                currentQuestion = line;
                currentOptions.clear();
                currentAnswer = -1;
            }
        }

        // إضافة آخر سؤال
        if (currentQuestion != null && currentOptions.size() == 4 && currentAnswer != -1) {
            questions.add(new Question(currentQuestion, currentOptions, currentAnswer));
        }

        return questions;
    }
}