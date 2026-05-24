package com.example.quizgameapp.models;

import java.io.Serializable;
import java.util.List;

public class Question implements Serializable {
    private String id;
    private String text;
    private List<String> options;
    private int correctAnswerIndex; // 0, 1, 2, 3
    private String explanation;
    private int timeLimit; // seconds
    private int points;

    public Question() {
        // Required for Firebase
    }

    public Question(String text, List<String> options, int correctAnswerIndex) {
        this.text = text;
        this.options = options;
        this.correctAnswerIndex = correctAnswerIndex;
        this.timeLimit = 30;
        this.points = 10;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options; }

    public int getCorrectAnswerIndex() { return correctAnswerIndex; }
    public void setCorrectAnswerIndex(int correctAnswerIndex) { this.correctAnswerIndex = correctAnswerIndex; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public int getTimeLimit() { return timeLimit; }
    public void setTimeLimit(int timeLimit) { this.timeLimit = timeLimit; }

    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }

    public boolean isAnswerCorrect(int selectedIndex) {
        return selectedIndex == correctAnswerIndex;
    }
}