package com.example.quizgameapp.firebase;

import android.util.Log;
import androidx.annotation.NonNull;

import com.example.quizgameapp.models.Answer;
import com.example.quizgameapp.models.Question;
import com.example.quizgameapp.models.Student;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.example.quizgameapp.models.Group;

public class FirebaseHelper {
    private static final String TAG = "FirebaseHelper";
    private static FirebaseHelper instance;
    private DatabaseReference databaseReference;

    private FirebaseHelper() {
        databaseReference = FirebaseDatabase.getInstance().getReference();
    }

    public static synchronized FirebaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseHelper();
        }
        return instance;
    }

    // ===================== واجهات الاستماع (Callbacks) =====================

    public interface Callback<T> {
        void onSuccess(T result);
        void onFailure(String error);
    }

    public interface GroupListener {
        void onGroupUpdate(DataSnapshot snapshot);
        void onError(String error);
    }

    public interface QuestionsCallback {
        void onSuccess(List<Question> questions);
        void onFailure(String error);
    }

    public interface StudentCallback {
        void onSuccess(Student student);
        void onFailure(String error);
    }

    public interface VoidCallback {
        void onSuccess();
        void onFailure(String error);
    }

    public interface GroupDataCallback {
        void onSuccess(Group group);
        void onFailure(String error);
    }

    public interface StudentsListCallback {
        void onSuccess(Map<String, Student> students);
        void onFailure(String error);
    }

    public interface AnswerCallback {
        void onSuccess(boolean isCorrect, int pointsEarned);
        void onFailure(String error);
    }

    public interface CurrentQuestionCallback {
        void onSuccess(int questionIndex, Question question, long startTime, int timeLimit);
        void onFailure(String error);
    }

    // ===================== 1. إنشاء مجموعة جديدة =====================

    public void createGroup(String groupId, String teacherId, String teacherName,
                            int totalQuestions, Callback<String> callback) {
        Map<String, Object> group = new HashMap<>();
        group.put("teacherId", teacherId);
        group.put("teacherName", teacherName);
        group.put("totalQuestions", totalQuestions);
        group.put("currentQuestion", 0);
        group.put("status", "waiting"); // waiting, active, finished
        group.put("createdAt", ServerValue.TIMESTAMP);

        databaseReference.child("groups").child(groupId).setValue(group)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "تم إنشاء المجموعة: " + groupId);
                    if (callback != null) callback.onSuccess(groupId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "فشل إنشاء المجموعة", e);
                    if (callback != null) callback.onFailure(e.getMessage());
                });
    }

    // ===================== 2. إضافة أسئلة للمجموعة =====================

    public void addQuestions(String groupId, List<Question> questions, Callback<Void> callback) {
        Map<String, Object> questionsMap = new HashMap<>();

        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            Map<String, Object> questionMap = new HashMap<>();
            questionMap.put("text", q.getText());
            questionMap.put("options", q.getOptions());
            questionMap.put("correctAnswer", q.getCorrectAnswerIndex());
            questionMap.put("timeLimit", q.getTimeLimit());
            questionMap.put("points", q.getPoints());

            questionsMap.put(String.valueOf(i), questionMap);
        }

        databaseReference.child("groups").child(groupId).child("questions")
                .setValue(questionsMap)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "تم إضافة " + questions.size() + " سؤال");
                    if (callback != null) callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "فشل إضافة الأسئلة", e);
                    if (callback != null) callback.onFailure(e.getMessage());
                });
    }

    // ===================== 3. انضمام طالب للمجموعة =====================

    public void joinGroup(String groupId, Student student, Callback<Student> callback) {
        String studentId = student.getId();

        databaseReference.child("groups").child(groupId).child("students").child(studentId)
                .setValue(student)
                .addOnSuccessListener(aVoid -> {
                    // إضافة إلى قائمة المنضمين
                    databaseReference.child("groups").child(groupId).child("joinedStudents")
                            .child(studentId).setValue(student.getName());

                    Log.d(TAG, "انضم الطالب: " + student.getName() + " للمجموعة: " + groupId);
                    if (callback != null) callback.onSuccess(student);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "فشل انضمام الطالب", e);
                    if (callback != null) callback.onFailure(e.getMessage());
                });
    }

    // ===================== 4. بدء الاختبار =====================

    public void startQuiz(String groupId, Callback<Void> callback) {
        databaseReference.child("groups").child(groupId).child("status").setValue("active")
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "بدأ الاختبار للمجموعة: " + groupId);
                    if (callback != null) callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onFailure(e.getMessage());
                });
    }

    // ===================== 5. إرسال سؤال جديد =====================

    public void sendQuestion(String groupId, int questionIndex, long startTime, int timeLimit) {
        Map<String, Object> currentQuestion = new HashMap<>();
        currentQuestion.put("index", questionIndex);
        currentQuestion.put("startTime", startTime);
        currentQuestion.put("timeLimit", timeLimit);
        currentQuestion.put("isActive", true);

        databaseReference.child("groups").child(groupId).child("currentQuestion")
                .setValue(currentQuestion);

        Log.d(TAG, "تم إرسال السؤال رقم: " + questionIndex);
    }

    // ===================== 6. تسجيل إجابة طالب =====================

    public void submitAnswer(String groupId, String studentId, String studentName,
                             int questionIndex, int answerIndex, long answerTime,
                             int correctAnswerIndex, int points, AnswerCallback callback) {

        boolean isCorrect = (answerIndex == correctAnswerIndex);
        int pointsEarned = isCorrect ? points : 0;

        // إنشاء كائن الإجابة
        Answer answer = new Answer(studentId, studentName, questionIndex,
                answerIndex, isCorrect, answerTime);
        answer.setPointsEarned(pointsEarned);

        // حفظ الإجابة
        String answerKey = "answers/" + questionIndex + "/" + studentId;
        databaseReference.child("groups").child(groupId).child(answerKey)
                .setValue(answer)
                .addOnSuccessListener(aVoid -> {
                    // تحديث نقاط الطالب إذا كانت الإجابة صحيحة
                    if (isCorrect) {
                        updateStudentScore(groupId, studentId, pointsEarned, answerTime);
                    }

                    Log.d(TAG, "تم تسجيل إجابة الطالب: " + studentName +
                            " - صحيحة: " + isCorrect);
                    if (callback != null) callback.onSuccess(isCorrect, pointsEarned);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "فشل تسجيل الإجابة", e);
                    if (callback != null) callback.onFailure(e.getMessage());
                });
    }

    // تحديث نقاط الطالب
    private void updateStudentScore(String groupId, String studentId, int pointsToAdd, long answerTime) {
        databaseReference.child("groups").child(groupId).child("students").child(studentId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Student student = snapshot.getValue(Student.class);
                        if (student != null) {
                            student.addPoints(pointsToAdd);
                            student.setLastAnswerTime(answerTime);
                            student.incrementCorrectAnswers();

                            databaseReference.child("groups").child(groupId)
                                    .child("students").child(studentId).setValue(student);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e(TAG, "فشل تحديث النقاط", error.toException());
                    }
                });
    }

    // ===================== 7. الاستماع للسؤال الحالي (للواجهة) =====================

    public void listenToCurrentQuestion(String groupId, CurrentQuestionCallback callback) {
        databaseReference.child("groups").child(groupId).child("currentQuestion")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            Integer questionIndex = snapshot.child("index").getValue(Integer.class);
                            Long startTime = snapshot.child("startTime").getValue(Long.class);
                            Integer timeLimit = snapshot.child("timeLimit").getValue(Integer.class);

                            if (questionIndex != null && startTime != null && timeLimit != null) {
                                getQuestion(groupId, questionIndex, new QuestionsCallback() {
                                    @Override
                                    public void onSuccess(List<Question> questions) {
                                        if (questions != null && !questions.isEmpty()) {
                                            if (callback != null) {
                                                callback.onSuccess(questionIndex, questions.get(0),
                                                        startTime, timeLimit);
                                            }
                                        }
                                    }

                                    @Override
                                    public void onFailure(String error) {
                                        if (callback != null) callback.onFailure(error);
                                    }
                                });
                            }
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        if (callback != null) callback.onFailure(error.getMessage());
                    }
                });
    }

    // ===================== 8. جلب سؤال محدد =====================

    private void getQuestion(String groupId, int questionIndex, QuestionsCallback callback) {
        databaseReference.child("groups").child(groupId).child("questions")
                .child(String.valueOf(questionIndex))
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            String text = snapshot.child("text").getValue(String.class);
                            List<String> options = new ArrayList<>();
                            if (snapshot.child("options").exists()) {
                                for (DataSnapshot optSnapshot : snapshot.child("options").getChildren()) {
                                    options.add(optSnapshot.getValue(String.class));
                                }
                            }
                            Integer correctAnswer = snapshot.child("correctAnswer").getValue(Integer.class);
                            Integer timeLimit = snapshot.child("timeLimit").getValue(Integer.class);
                            Integer points = snapshot.child("points").getValue(Integer.class);

                            Question question = new Question(text, options, correctAnswer != null ? correctAnswer : 0);
                            if (timeLimit != null) question.setTimeLimit(timeLimit);
                            if (points != null) question.setPoints(points);

                            List<Question> questions = new ArrayList<>();
                            questions.add(question);
                            callback.onSuccess(questions);
                        } else {
                            callback.onFailure("السؤال غير موجود");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onFailure(error.getMessage());
                    }
                });
    }

    // ===================== 9. الاستماع لقائمة الطلاب =====================

    public void listenToStudents(String groupId, StudentsListCallback callback) {
        databaseReference.child("groups").child(groupId).child("students")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Map<String, Student> students = new HashMap<>();
                        for (DataSnapshot studentSnapshot : snapshot.getChildren()) {
                            Student student = studentSnapshot.getValue(Student.class);
                            if (student != null) {
                                students.put(studentSnapshot.getKey(), student);
                            }
                        }
                        if (callback != null) callback.onSuccess(students);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        if (callback != null) callback.onFailure(error.getMessage());
                    }
                });
    }

    // ===================== 10. الحصول على الترتيب النهائي =====================

    public void getFinalRankings(String groupId, StudentsListCallback callback) {
        databaseReference.child("groups").child(groupId).child("students")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<Student> studentList = new ArrayList<>();
                        for (DataSnapshot studentSnapshot : snapshot.getChildren()) {
                            Student student = studentSnapshot.getValue(Student.class);
                            if (student != null) {
                                studentList.add(student);
                            }
                        }

                        // ترتيب الطلاب حسب النقاط (الأعلى أولاً)
                        studentList.sort((s1, s2) -> Integer.compare(s2.getScore(), s1.getScore()));

                        Map<String, Student> rankedStudents = new HashMap<>();
                        for (int i = 0; i < studentList.size(); i++) {
                            Student s = studentList.get(i);
                            s.setCurrentRank(i + 1);
                            rankedStudents.put(s.getId(), s);
                        }

                        if (callback != null) callback.onSuccess(rankedStudents);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        if (callback != null) callback.onFailure(error.getMessage());
                    }
                });
    }

    // ===================== 11. إنهاء الاختبار =====================

    public void finishQuiz(String groupId, VoidCallback callback) {
        databaseReference.child("groups").child(groupId).child("status").setValue("finished")
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "تم إنهاء الاختبار للمجموعة: " + groupId);
                    if (callback != null) callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onFailure(e.getMessage());
                });
    }

    // ===================== 12. الاستماع للتغييرات في المجموعة =====================

    public void listenToGroup(String groupId, GroupListener listener) {
        databaseReference.child("groups").child(groupId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (listener != null) {
                            listener.onGroupUpdate(snapshot);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        if (listener != null) {
                            listener.onError(error.getMessage());
                        }
                    }
                });
    }
}