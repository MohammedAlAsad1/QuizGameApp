package com.example.quizgameapp.activities;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.quizgameapp.R;
import com.example.quizgameapp.models.Question;
import com.example.quizgameapp.models.Student;
import com.example.quizgameapp.firebase.FirebaseHelper;

import java.util.Locale;
import java.util.Map;

public class StudentActivity extends AppCompatActivity {

    // عناصر الواجهة
    private TextView tvQuestionText, tvTimer, tvScore, tvRank;
    private Button btnOption1, btnOption2, btnOption3, btnOption4;
    private CardView cvQuestion;

    // متغيرات
    private String groupId;
    private String studentId;
    private String studentName;
    private int currentScore = 0;
    private int currentRank = 0;
    private boolean hasAnswered = false;
    private CountDownTimer countDownTimer;

    // Firebase
    private FirebaseHelper firebaseHelper;

    // السؤال الحالي
    private Question currentQuestion;
    private int currentQuestionIndex;
    private long questionStartTime;
    private int timeLimit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student);

        // استلام البيانات من JoinActivity
        groupId = getIntent().getStringExtra("group_id");
        studentId = getIntent().getStringExtra("student_id");
        studentName = getIntent().getStringExtra("student_name");

        if (groupId == null || studentId == null) {
            Toast.makeText(this, "خطأ في بيانات الانضمام", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupClickListeners();

        firebaseHelper = FirebaseHelper.getInstance();

        // الاستماع للأسئلة القادمة
        listenForQuestions();

        // الاستماع لتحديث النقاط والترتيب
        listenForScoreUpdates();
    }

    private void initViews() {
        tvQuestionText = findViewById(R.id.tv_question_text);
        tvTimer = findViewById(R.id.tv_timer);
        tvScore = findViewById(R.id.tv_score);
        tvRank = findViewById(R.id.tv_rank);
        btnOption1 = findViewById(R.id.btn_option_1);
        btnOption2 = findViewById(R.id.btn_option_2);
        btnOption3 = findViewById(R.id.btn_option_3);
        btnOption4 = findViewById(R.id.btn_option_4);
        cvQuestion = findViewById(R.id.cv_question);

        // تعطيل الأزرار في البداية
        setButtonsEnabled(false);
        tvQuestionText.setText("انتظر بدء الاختبار...");
    }

    private void setupClickListeners() {
        btnOption1.setOnClickListener(v -> submitAnswer(0));
        btnOption2.setOnClickListener(v -> submitAnswer(1));
        btnOption3.setOnClickListener(v -> submitAnswer(2));
        btnOption4.setOnClickListener(v -> submitAnswer(3));
    }

    private void listenForQuestions() {
        firebaseHelper.listenToCurrentQuestion(groupId, new FirebaseHelper.CurrentQuestionCallback() {
            @Override
            public void onSuccess(int questionIndex, Question question, long startTime, int timeLimit) {
                runOnUiThread(() -> {
                    currentQuestionIndex = questionIndex;
                    currentQuestion = question;
                    questionStartTime = startTime;
                    StudentActivity.this.timeLimit = timeLimit;
                    hasAnswered = false;

                    // عرض السؤال
                    displayQuestion(question);

                    // بدء المؤقت
                    startTimer();
                });
            }

            @Override
            public void onFailure(String error) {
                // لا شيء
            }
        });
    }

    private void displayQuestion(Question question) {
        setButtonsEnabled(true);
        tvQuestionText.setText(question.getText());

        // عرض الخيارات
        if (question.getOptions() != null && question.getOptions().size() >= 4) {
            btnOption1.setText(question.getOptions().get(0));
            btnOption2.setText(question.getOptions().get(1));
            btnOption3.setText(question.getOptions().get(2));
            btnOption4.setText(question.getOptions().get(3));
        }

        cvQuestion.setVisibility(View.VISIBLE);
    }

    private void startTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        countDownTimer = new CountDownTimer(timeLimit * 1000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int seconds = (int) (millisUntilFinished / 1000);
                tvTimer.setText(String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60));

                // تحذير عند آخر 5 ثواني
                if (seconds <= 5) {
                    tvTimer.setTextColor(0xFFFF0000);
                } else {
                    tvTimer.setTextColor(0xFF000000);
                }
            }

            @Override
            public void onFinish() {
                tvTimer.setText("00:00");
                if (!hasAnswered) {
                    // لم يجب الطالب في الوقت المحدد
                    setButtonsEnabled(false);
                    Toast.makeText(StudentActivity.this, "انتهى الوقت!", Toast.LENGTH_SHORT).show();
                }
            }
        }.start();
    }

    private void submitAnswer(int selectedIndex) {
        if (hasAnswered) {
            Toast.makeText(this, "لقد أجبت بالفعل على هذا السؤال", Toast.LENGTH_SHORT).show();
            return;
        }

        hasAnswered = true;

        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        long answerTime = System.currentTimeMillis();
        boolean isCorrect = currentQuestion.isAnswerCorrect(selectedIndex);
        int points = currentQuestion.getPoints();

        // تعطيل الأزرار
        setButtonsEnabled(false);

        // إظهار نتيجة الإجابة
        if (isCorrect) {
            Toast.makeText(this, "✅ إجابة صحيحة! +" + points + " نقطة", Toast.LENGTH_SHORT).show();
        } else {
            String correctAnswer = getCorrectAnswerText();
            Toast.makeText(this, "❌ إجابة خاطئة! الإجابة الصحيحة: " + correctAnswer, Toast.LENGTH_SHORT).show();
        }

        // إرسال الإجابة إلى Firebase
        firebaseHelper.submitAnswer(groupId, studentId, studentName,
                currentQuestionIndex, selectedIndex, answerTime,
                currentQuestion.getCorrectAnswerIndex(), points,
                new FirebaseHelper.AnswerCallback() {
                    @Override
                    public void onSuccess(boolean isCorrect, int pointsEarned) {
                        // تم تسجيل الإجابة بنجاح
                        if (isCorrect) {
                            currentScore += pointsEarned;
                            updateScoreDisplay();
                        }
                    }

                    @Override
                    public void onFailure(String error) {
                        runOnUiThread(() -> {
                            Toast.makeText(StudentActivity.this, "فشل تسجيل الإجابة: " + error, Toast.LENGTH_SHORT).show();
                        });
                    }
                });
    }

    // دالة مساعدة للحصول على نص الإجابة الصحيحة
    private String getCorrectAnswerText() {
        if (currentQuestion != null && currentQuestion.getOptions() != null) {
            int correctIndex = currentQuestion.getCorrectAnswerIndex();
            if (correctIndex >= 0 && correctIndex < currentQuestion.getOptions().size()) {
                return currentQuestion.getOptions().get(correctIndex);
            }
        }
        return "غير معروف";
    }

    private void listenForScoreUpdates() {
        firebaseHelper.listenToStudents(groupId, new FirebaseHelper.StudentsListCallback() {
            @Override
            public void onSuccess(Map<String, Student> students) {
                runOnUiThread(() -> {
                    if (students != null && students.containsKey(studentId)) {
                        Student student = students.get(studentId);
                        if (student != null) {
                            currentScore = student.getScore();
                            currentRank = student.getCurrentRank();
                            updateScoreDisplay();
                        }
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(StudentActivity.this, "خطأ في تحديث النقاط: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void updateScoreDisplay() {
        tvScore.setText("نقاطي: " + currentScore);
        tvRank.setText("الترتيب: " + (currentRank > 0 ? currentRank : "-"));
    }

    private void setButtonsEnabled(boolean enabled) {
        btnOption1.setEnabled(enabled);
        btnOption2.setEnabled(enabled);
        btnOption3.setEnabled(enabled);
        btnOption4.setEnabled(enabled);

        int alpha = enabled ? 255 : 128;
        btnOption1.setAlpha(alpha);
        btnOption2.setAlpha(alpha);
        btnOption3.setAlpha(alpha);
        btnOption4.setAlpha(alpha);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}