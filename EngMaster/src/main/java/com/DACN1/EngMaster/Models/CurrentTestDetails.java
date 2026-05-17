package com.DACN1.EngMaster.Models;

import jakarta.persistence.Embeddable;

@Embeddable
public class CurrentTestDetails {

    private Long testId; // ID of the test
    private String testTitle; // Title of the test
    private Integer currentScore; // User's current score in this test
    private Integer timeSpentMinutes; // Time spent by the user

    // Constructors, Getters, and Setters
    public CurrentTestDetails() {}



    // Getters and Setters


    public Long getTestId() {
        return testId;
    }

    public void setTestId(Long testId) {
        this.testId = testId;
    }

    public String getTestTitle() {
        return testTitle;
    }

    public void setTestTitle(String testTitle) {
        this.testTitle = testTitle;
    }

    public Integer getCurrentScore() {
        return currentScore;
    }

    public void setCurrentScore(Integer currentScore) {
        this.currentScore = currentScore;
    }

    public Integer getTimeSpentMinutes() {
        return timeSpentMinutes;
    }

    public void setTimeSpentMinutes(Integer timeSpentMinutes) {
        this.timeSpentMinutes = timeSpentMinutes;
    }
}
