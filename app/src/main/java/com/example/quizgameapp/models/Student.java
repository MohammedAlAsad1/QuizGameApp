package com.example.quizgameapp.models;

import java.io.Serializable;

public class Student implements Serializable {
    private String id;
    private String name;
    private int score;
    private int correctAnswers;
    private long lastAnswerTime;
    private int currentRank;
    private boolean isConnected;
    private String groupId;  // ← أضف هذا المتغير

    public Student() {
        // Required for Firebase
    }

    public Student(String id, String name) {
        this.id = id;
        this.name = name;
        this.score = 0;
        this.correctAnswers = 0;
        this.isConnected = true;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public void addPoints(int points) { this.score += points; }

    public int getCorrectAnswers() { return correctAnswers; }
    public void setCorrectAnswers(int correctAnswers) { this.correctAnswers = correctAnswers; }
    public void incrementCorrectAnswers() { this.correctAnswers++; }

    public long getLastAnswerTime() { return lastAnswerTime; }
    public void setLastAnswerTime(long lastAnswerTime) { this.lastAnswerTime = lastAnswerTime; }

    public int getCurrentRank() { return currentRank; }
    public void setCurrentRank(int currentRank) { this.currentRank = currentRank; }

    public boolean isConnected() { return isConnected; }
    public void setConnected(boolean connected) { isConnected = connected; }

    public String getGroupId() { return groupId; }           // ← أضف هذه الدالة
    public void setGroupId(String groupId) { this.groupId = groupId; }  // ← أضف هذه الدالة
}