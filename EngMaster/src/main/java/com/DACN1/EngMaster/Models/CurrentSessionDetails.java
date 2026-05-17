package com.DACN1.EngMaster.Models;

import jakarta.persistence.Embeddable;
// dành cho tiến do
//class nhúng (@Embeddable) dùng để lưu thông tin chi tiết về session hiện tại của người dùng.
@Embeddable
public class CurrentSessionDetails {

    private Long sessionId; // ID of the session
    private String sessionName; // Name of the session
    private String description; // Description of the session
    private Integer ordinalNumber; // Ordinal number (e.g., 1, 2, 3...)
    private Integer progressPercentage; // User's progress in this session

    // Constructors, Getters, and Setters
    public CurrentSessionDetails() {}

    public CurrentSessionDetails(Long sessionId, String sessionName, String description, Integer ordinalNumber, Integer progressPercentage) {
        this.sessionId = sessionId;
        this.sessionName = sessionName;
        this.description = description;
        this.ordinalNumber = ordinalNumber;
        this.progressPercentage = progressPercentage;
    }

    // Getters and Setters

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long sessionId) {
        this.sessionId = sessionId;
    }

    public String getSessionName() {
        return sessionName;
    }

    public void setSessionName(String sessionName) {
        this.sessionName = sessionName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getOrdinalNumber() {
        return ordinalNumber;
    }

    public void setOrdinalNumber(Integer ordinalNumber) {
        this.ordinalNumber = ordinalNumber;
    }

    public Integer getProgressPercentage() {
        return progressPercentage;
    }

    public void setProgressPercentage(Integer progressPercentage) {
        this.progressPercentage = progressPercentage;
    }
}
