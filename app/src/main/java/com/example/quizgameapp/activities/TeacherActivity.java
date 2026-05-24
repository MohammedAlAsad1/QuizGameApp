package com.example.quizgameapp.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizgameapp.R;
import com.example.quizgameapp.adapters.QuestionPreviewAdapter;
import com.example.quizgameapp.adapters.StudentAdapter;
import com.example.quizgameapp.models.Question;
import com.example.quizgameapp.models.Student;
import com.example.quizgameapp.utils.FileParser;
import com.example.quizgameapp.utils.GeminiHelper;
import com.example.quizgameapp.utils.QRCodeHelper;
import com.example.quizgameapp.firebase.FirebaseHelper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;



public class TeacherActivity extends AppCompatActivity {

    // ===================== عناصر الواجهة =====================
    private TextView tvGroupCode, tvStudentCount, tvCurrentQuestion;
    private Button btnSelectFile, btnCreateGroup, btnStartQuiz, btnNextQuestion, btnAnalyzeFile;
    private ImageView ivQRCode;
    private RecyclerView rvStudents;
    private StudentAdapter studentAdapter;

    // ===================== متغيرات =====================
    private String groupId;
    private List<Question> allQuestions;
    private List<Question> selectedQuestions;
    private int currentQuestionIndex = 0;
    private int totalQuestions = 0;
    private boolean isQuizActive = false;

    // ===================== Firebase =====================
    private FirebaseHelper firebaseHelper;

    // ===================== Gemini AI =====================
    private GeminiHelper geminiHelper;

    // ===================== عرض قائمة الأسئلة =====================
    private QuestionPreviewAdapter questionAdapter;
    private AlertDialog questionsDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher);

        initViews();
        setupClickListeners();

        firebaseHelper = FirebaseHelper.getInstance();
        geminiHelper = new GeminiHelper();
        allQuestions = new ArrayList<>();
        selectedQuestions = new ArrayList<>();

        // إنشاء معرف فريد للمجموعة
        groupId = "group_" + UUID.randomUUID().toString().substring(0, 8);
        tvGroupCode.setText("🔑 كود المجموعة: " + groupId);

        // إعداد RecyclerView للطلاب
        studentAdapter = new StudentAdapter();
        rvStudents.setLayoutManager(new LinearLayoutManager(this));
        rvStudents.setAdapter(studentAdapter);
    }

    private void initViews() {

        tvGroupCode = findViewById(R.id.tv_group_code);
        tvStudentCount = findViewById(R.id.tv_student_count);
        tvCurrentQuestion = findViewById(R.id.tv_current_question);
        btnSelectFile = findViewById(R.id.btn_select_file);
        btnCreateGroup = findViewById(R.id.btn_create_group);
        btnStartQuiz = findViewById(R.id.btn_start_quiz);
        btnNextQuestion = findViewById(R.id.btn_next_question);
        btnAnalyzeFile = findViewById(R.id.btn_analyze_file);
        ivQRCode = findViewById(R.id.iv_qr_code);
        rvStudents = findViewById(R.id.rv_students);

        // تعطيل الأزرار حتى يتم اختيار الملف
        btnCreateGroup.setEnabled(false);
        btnStartQuiz.setEnabled(false);
        btnNextQuestion.setEnabled(false);

        tvCurrentQuestion.setText("📖 انتظر اختيار ملف الأسئلة...");
    }

    private void setupClickListeners() {
        btnSelectFile.setOnClickListener(v -> openFilePicker());
        btnCreateGroup.setOnClickListener(v -> createGroupAndShowQR());
        btnStartQuiz.setOnClickListener(v -> startQuiz());
        btnNextQuestion.setOnClickListener(v -> sendNextQuestion());
        btnAnalyzeFile.setOnClickListener(v -> openFileForAnalysis());
    }

    // ===================== اختيار ملف الأسئلة العادي =====================

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        String[] mimeTypes = {
                "application/vnd.ms-excel",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/pdf",
                "application/msword",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        };
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        startActivityForResult(Intent.createChooser(intent, "اختر ملف الأسئلة"), 100);
    }

    // ===================== اختيار ملف المادة للتحليل بـ AI =====================

    private void openFileForAnalysis() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        String[] mimeTypes = {
                "application/pdf",
                "application/msword",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "text/plain"
        };
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        startActivityForResult(Intent.createChooser(intent, "اختر ملف المادة"), 200);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            // معالجة ملف الأسئلة العادي
            Uri fileUri = data.getData();
            Toast.makeText(this, "📂 جاري تحليل الملف...", Toast.LENGTH_SHORT).show();

            FileParser.parseFile(this, fileUri, new FileParser.ParseCallback() {
                @Override
                public void onSuccess(List<Question> questions) {
                    runOnUiThread(() -> {
                        // عرض قائمة الأسئلة بدلاً من الاختيار التلقائي
                        showQuestionsPreviewDialog(questions);
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        Toast.makeText(TeacherActivity.this, "❌ خطأ: " + error, Toast.LENGTH_LONG).show();
                    });
                }
            });
        }
        else if (requestCode == 200 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            // معالجة ملف المادة للتحليل بـ AI
            Uri fileUri = data.getData();
            analyzeFileWithAI(fileUri);
        }
    }

    // ===================== تحليل الملف بـ AI =====================

    private void analyzeFileWithAI(Uri fileUri) {
        Toast.makeText(this, "🤖 جاري تحليل الملف وإنشاء الأسئلة...", Toast.LENGTH_LONG).show();

        // استخراج النص من الملف
        String text = "";
        String mimeType = getContentResolver().getType(fileUri);

        if (mimeType != null && mimeType.equals("application/pdf")) {
            text = GeminiHelper.extractTextFromPDF(this, fileUri);  // ✅ static call
        }
        else if (mimeType != null && (mimeType.equals("application/msword") ||
                mimeType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))) {
            text = GeminiHelper.extractTextFromWord(this, fileUri);  // ✅ static call
        }
        else {
            // ملف نصي
            try {
                InputStream inputStream = getContentResolver().openInputStream(fileUri);
                BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                text = sb.toString();
                inputStream.close();
            } catch (Exception e) {
                Toast.makeText(this, "خطأ في قراءة الملف", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        if (text.isEmpty()) {
            Toast.makeText(this, "لم يتم استخراج نص من الملف", Toast.LENGTH_SHORT).show();
            return;
        }

        // إظهار نافذة لتحديد عدد الأسئلة
        showQuestionCountDialog(text);
    }

    // نافذة تحديد عدد الأسئلة
    private void showQuestionCountDialog(String text) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("عدد الأسئلة المطلوب إنشاؤها");

        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText("10");
        builder.setView(input);

        builder.setPositiveButton("إنشاء", (dialog, which) -> {
            int count = Integer.parseInt(input.getText().toString());
            generateQuestionsWithAI(text, count);
        });

        builder.setNegativeButton("إلغاء", null);
        builder.show();
    }

    // إنشاء الأسئلة باستخدام AI
    private void generateQuestionsWithAI(String text, int questionCount) {
        Toast.makeText(this, "🤖 جاري إنشاء " + questionCount + " سؤال...", Toast.LENGTH_LONG).show();

        geminiHelper.generateQuestionsFromText(text, questionCount, new GeminiHelper.QuestionsCallback() {
            @Override
            public void onSuccess(List<Question> questions) {
                runOnUiThread(() -> {
                    // عرض قائمة الأسئلة
                    showQuestionsPreviewDialog(questions);
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(TeacherActivity.this,
                            "❌ فشل إنشاء الأسئلة: " + error,
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    // ===================== عرض قائمة الأسئلة =====================

    private void showQuestionsPreviewDialog(List<Question> questions) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_questions_preview, null);

        RecyclerView rvQuestions = view.findViewById(R.id.rv_questions_preview);
        Button btnConfirm = view.findViewById(R.id.btn_confirm_questions);
        TextView tvSelectedCount = view.findViewById(R.id.tv_selected_count);

        rvQuestions.setLayoutManager(new LinearLayoutManager(this));

        questionAdapter = new QuestionPreviewAdapter(questions, new QuestionPreviewAdapter.OnQuestionActionListener() {
            @Override
            public void onEditClick(int position, Question question) {
                showEditQuestionDialog(position, question);
            }

            @Override
            public void onDeleteClick(int position) {
                questionAdapter.deleteQuestion(position);
                updateSelectedCount(tvSelectedCount);
            }

            @Override
            public void onSendStatusChanged(int position, boolean isSelected) {
                updateSelectedCount(tvSelectedCount);
            }
        });

        rvQuestions.setAdapter(questionAdapter);
        updateSelectedCount(tvSelectedCount);

        builder.setView(view);
        builder.setCancelable(false);

        questionsDialog = builder.create();

        btnConfirm.setOnClickListener(v -> {
            List<Question> selectedQuestionsList = questionAdapter.getSelectedQuestions();

            if (selectedQuestionsList.isEmpty()) {
                Toast.makeText(this, "❌ لم يتم اختيار أي سؤال للإرسال", Toast.LENGTH_SHORT).show();
                return;
            }

            // حفظ الأسئلة المختارة
            this.selectedQuestions.clear();
            this.selectedQuestions.addAll(selectedQuestionsList);
            this.allQuestions.clear();
            this.allQuestions.addAll(questions);
            this.totalQuestions = this.selectedQuestions.size();

            Toast.makeText(this, "✅ تم اختيار " + totalQuestions + " سؤال للإرسال", Toast.LENGTH_SHORT).show();
            tvCurrentQuestion.setText("📚 تم تحميل " + totalQuestions + " سؤال");
            btnCreateGroup.setEnabled(true);

            questionsDialog.dismiss();
        });

        questionsDialog.show();
    }

    private void updateSelectedCount(TextView tvSelectedCount) {
        if (questionAdapter != null) {
            int count = questionAdapter.getSelectedQuestions().size();
            tvSelectedCount.setText("✓ الأسئلة المختارة للإرسال: " + count);
        }
    }

    // ===================== نافذة تعديل السؤال =====================

    private void showEditQuestionDialog(int position, Question oldQuestion) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_edit_question, null);

        EditText etQuestion = view.findViewById(R.id.et_edit_question_text);
        EditText etOption1 = view.findViewById(R.id.et_edit_option_1);
        EditText etOption2 = view.findViewById(R.id.et_edit_option_2);
        EditText etOption3 = view.findViewById(R.id.et_edit_option_3);
        EditText etOption4 = view.findViewById(R.id.et_edit_option_4);
        Spinner spinnerCorrect = view.findViewById(R.id.spinner_edit_correct_answer);
        Button btnCancel = view.findViewById(R.id.btn_cancel_edit);
        Button btnSave = view.findViewById(R.id.btn_save_edit);

        // ملء الحقول بالبيانات القديمة
        etQuestion.setText(oldQuestion.getText());
        if (oldQuestion.getOptions() != null && oldQuestion.getOptions().size() >= 4) {
            etOption1.setText(oldQuestion.getOptions().get(0));
            etOption2.setText(oldQuestion.getOptions().get(1));
            etOption3.setText(oldQuestion.getOptions().get(2));
            etOption4.setText(oldQuestion.getOptions().get(3));
        }

        // إعداد Spinner للإجابة الصحيحة
        String[] options = {"الخيار الأول (أ)", "الخيار الثاني (ب)", "الخيار الثالث (ج)", "الخيار الرابع (د)"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, options);
        spinnerCorrect.setAdapter(adapter);
        spinnerCorrect.setSelection(oldQuestion.getCorrectAnswerIndex());

        AlertDialog dialog = builder.create();
        dialog.setView(view);

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String questionText = etQuestion.getText().toString().trim();
            String opt1 = etOption1.getText().toString().trim();
            String opt2 = etOption2.getText().toString().trim();
            String opt3 = etOption3.getText().toString().trim();
            String opt4 = etOption4.getText().toString().trim();
            int correctIndex = spinnerCorrect.getSelectedItemPosition();

            if (questionText.isEmpty() || opt1.isEmpty() || opt2.isEmpty() || opt3.isEmpty() || opt4.isEmpty()) {
                Toast.makeText(this, "الرجاء ملء جميع الحقول", Toast.LENGTH_SHORT).show();
                return;
            }

            List<String> optionList = Arrays.asList(opt1, opt2, opt3, opt4);
            Question newQuestion = new Question(questionText, optionList, correctIndex);
            newQuestion.setTimeLimit(oldQuestion.getTimeLimit());
            newQuestion.setPoints(oldQuestion.getPoints());

            questionAdapter.updateQuestion(position, newQuestion);
            dialog.dismiss();

            Toast.makeText(this, "✅ تم تعديل السؤال بنجاح", Toast.LENGTH_SHORT).show();
        });

        dialog.show();
    }

    // ===================== إنشاء المجموعة وعرض الباركود =====================

    private void createGroupAndShowQR() {
        Toast.makeText(this, "🔗 جاري إنشاء المجموعة...", Toast.LENGTH_SHORT).show();

        firebaseHelper.createGroup(groupId, "teacher_001", "الأستاذ", totalQuestions,
                new FirebaseHelper.Callback<String>() {
                    @Override
                    public void onSuccess(String groupId) {
                        // إضافة الأسئلة
                        firebaseHelper.addQuestions(groupId, selectedQuestions,
                                new FirebaseHelper.Callback<Void>() {
                                    @Override
                                    public void onSuccess(Void result) {
                                        runOnUiThread(() -> {
                                            Toast.makeText(TeacherActivity.this,
                                                    "✅ تم إنشاء المجموعة بنجاح", Toast.LENGTH_SHORT).show();

                                            // إنشاء الباركود
                                            String qrData = QRCodeHelper.createGroupData(groupId, "الأستاذ", "");
                                            Bitmap qrBitmap = QRCodeHelper.generateQRCode(qrData, 500, 500);
                                            if (qrBitmap != null) {
                                                ivQRCode.setImageBitmap(qrBitmap);
                                                ivQRCode.setVisibility(View.VISIBLE);
                                            }

                                            btnStartQuiz.setEnabled(true);
                                            tvCurrentQuestion.setText("👥 انتظار انضمام الطلاب...");

                                            // الاستماع للطلاب المنضمين
                                            listenToStudents();
                                        });
                                    }

                                    @Override
                                    public void onFailure(String error) {
                                        runOnUiThread(() -> {
                                            Toast.makeText(TeacherActivity.this,
                                                    "❌ فشل إضافة الأسئلة: " + error, Toast.LENGTH_SHORT).show();
                                        });
                                    }
                                });
                    }

                    @Override
                    public void onFailure(String error) {
                        runOnUiThread(() -> {
                            Toast.makeText(TeacherActivity.this,
                                    "❌ فشل إنشاء المجموعة: " + error, Toast.LENGTH_SHORT).show();
                        });
                    }
                });
    }

    // ===================== الاستماع للطلاب =====================

    private void listenToStudents() {
        firebaseHelper.listenToStudents(groupId, new FirebaseHelper.StudentsListCallback() {
            @Override
            public void onSuccess(Map<String, Student> students) {
                runOnUiThread(() -> {
                    int count = students != null ? students.size() : 0;
                    tvStudentCount.setText("👥 عدد الطلاب: " + count);
                    studentAdapter.setStudents(students);

                    if (count > 0 && !isQuizActive) {
                        tvCurrentQuestion.setText("✅ يوجد " + count + " طالب جاهز");
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                // تجاهل الأخطاء
            }
        });
    }

    // ===================== بدء الاختبار =====================

    private void startQuiz() {
        if (selectedQuestions.isEmpty()) {
            Toast.makeText(this, "❌ لا توجد أسئلة", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "🚀 جاري بدء الاختبار...", Toast.LENGTH_SHORT).show();

        firebaseHelper.startQuiz(groupId, new FirebaseHelper.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                runOnUiThread(() -> {
                    isQuizActive = true;
                    currentQuestionIndex = 0;
                    btnStartQuiz.setEnabled(false);
                    btnNextQuestion.setEnabled(true);
                    sendNextQuestion();
                });
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(TeacherActivity.this, "❌ فشل بدء الاختبار: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    // ===================== إرسال السؤال التالي =====================

    private void sendNextQuestion() {
        if (currentQuestionIndex >= selectedQuestions.size()) {
            finishQuiz();
            return;
        }

        Question question = selectedQuestions.get(currentQuestionIndex);
        long startTime = System.currentTimeMillis();
        int timeLimit = question.getTimeLimit();

        firebaseHelper.sendQuestion(groupId, currentQuestionIndex, startTime, timeLimit);

        runOnUiThread(() -> {
            tvCurrentQuestion.setText("📖 السؤال " + (currentQuestionIndex + 1) + " من " + totalQuestions);
            Toast.makeText(this, "📨 تم إرسال السؤال " + (currentQuestionIndex + 1), Toast.LENGTH_SHORT).show();
        });

        currentQuestionIndex++;
    }

    // ===================== إنهاء الاختبار =====================

    private void finishQuiz() {
        firebaseHelper.finishQuiz(groupId, new FirebaseHelper.VoidCallback() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    isQuizActive = false;
                    btnNextQuestion.setEnabled(false);
                    tvCurrentQuestion.setText("🏆 انتهى الاختبار! 🏆");
                    Toast.makeText(TeacherActivity.this, "🎉 انتهى الاختبار بنجاح", Toast.LENGTH_LONG).show();

                    // الحصول على النتائج النهائية
                    firebaseHelper.getFinalRankings(groupId, new FirebaseHelper.StudentsListCallback() {
                        @Override
                        public void onSuccess(Map<String, Student> students) {
                            StringBuilder result = new StringBuilder("🏆 النتائج النهائية:\n\n");
                            int rank = 1;
                            for (Student s : students.values()) {
                                if (rank == 1) result.append("🥇 ");
                                else if (rank == 2) result.append("🥈 ");
                                else if (rank == 3) result.append("🥉 ");
                                else result.append("  ");

                                result.append(rank).append(". ")
                                        .append(s.getName()).append(": ")
                                        .append(s.getScore()).append(" نقطة\n");
                                rank++;
                            }
                            runOnUiThread(() -> {
                                Toast.makeText(TeacherActivity.this, result.toString(), Toast.LENGTH_LONG).show();
                            });
                        }

                        @Override
                        public void onFailure(String error) {
                            // تجاهل
                        }
                    });
                });
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(TeacherActivity.this, "❌ فشل إنهاء الاختبار: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
}