package com.example.quizgameapp.models;

import java.io.Serializable;

public class Answer implements Serializable {

    private String studentId;        // معرف الطالب
    private String studentName;      // اسم الطالب
    private int questionIndex;       // رقم السؤال
    private int selectedAnswer;      // الإجابة المختارة (0-3)
    private boolean isCorrect;       // هل الإجابة صحيحة؟
    private long answerTime;         // وقت الإجابة (milliseconds)
    private long timestamp;          // طابع زمني للتسجيل
    private int pointsEarned;        // النقاط المكتسبة

    // Constructor فارغ (مطلوب لـ Firebase)
    public Answer() {
    }

    // Constructor رئيسي
    public Answer(String studentId, String studentName, int questionIndex,
                  int selectedAnswer, boolean isCorrect, long answerTime) {
        this.studentId = studentId;
        this.studentName = studentName;
        this.questionIndex = questionIndex;
        this.selectedAnswer = selectedAnswer;
        this.isCorrect = isCorrect;
        this.answerTime = answerTime;
        this.timestamp = System.currentTimeMillis();
        this.pointsEarned = isCorrect ? 10 : 0;
    }

    // ============= Getters and Setters =============

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public int getQuestionIndex() {
        return questionIndex;
    }

    public void setQuestionIndex(int questionIndex) {
        this.questionIndex = questionIndex;
    }

    public int getSelectedAnswer() {
        return selectedAnswer;
    }

    public void setSelectedAnswer(int selectedAnswer) {
        this.selectedAnswer = selectedAnswer;
    }

    public boolean isCorrect() {
        return isCorrect;
    }

    public void setCorrect(boolean correct) {
        isCorrect = correct;
    }

    public long getAnswerTime() {
        return answerTime;
    }

    public void setAnswerTime(long answerTime) {
        this.answerTime = answerTime;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public int getPointsEarned() {
        return pointsEarned;
    }

    public void setPointsEarned(int pointsEarned) {
        this.pointsEarned = pointsEarned;
    }
}