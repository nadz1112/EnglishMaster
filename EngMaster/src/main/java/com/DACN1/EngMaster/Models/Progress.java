package com.DACN1.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.ReadOnlyProperty;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Document("progress")
public class Progress {

    @Id
    private Long id;

    @Indexed(unique = true, sparse = true)
    private String enrollmentKey;

    public void setEnrollmentKey(String enrollmentKey) {
        this.enrollmentKey = enrollmentKey;
    }

    private Date dateStarted; // When progress began

    private Date lastAccessed; // Last time the progress was updated

    private Date dateCompleted; // When progress was completed (optional)

    private String notes; // Allow users to add custom notes

    private String status; // Progress status

    private List<Long> completedSessionIds = new ArrayList<>(); // IDs of completed sessions
    private Map<String, List<String>> completedLessonSkills = new HashMap<>();

    public List<String> completedSkills(Long lessonId) {
        return completedLessonSkills == null ? List.of()
                : completedLessonSkills.getOrDefault(lessonId.toString(), List.of());
    }

    private List<Long> completedTestIds = new ArrayList<>(); // IDs of completed tests

    private CurrentSessionDetails currentSession;

    private CurrentTestDetails currentTest;
    private Map<String, TestResult> testResults = new HashMap<>();

    public Map<String, TestResult> getTestResults() {
        return testResults;
    }

    public record TestResult(int correct, int total) {}

    @Indexed
    private Long courseId;

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ '_id': ?#{#self['courseId']} }")
    @JsonBackReference(value = "course-progresses") // Matches with @JsonManagedReference in Course
    private Course course;

    @Indexed
    private Long userId;

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ '_id': ?#{#self['userId']} }")
    @JsonBackReference(value = "user-progresses") // Matches with @JsonManagedReference in User
    private User user;


    @Override
    public String toString() {
        return "Progress{" +
                "id=" + id +
                ", dateStarted=" + (dateStarted != null ? dateStarted : "N/A") +
                ", lastAccessed=" + (lastAccessed != null ? lastAccessed : "N/A") +
                ", status=" + status +
                ", user=" + (user != null ? user.getId() : "N/A") +
                ", course=" + (course != null ? course.getId() : "N/A") +
                '}';
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Date getDateStarted() {
        return dateStarted;
    }

    public void setDateStarted(Date dateStarted) {
        this.dateStarted = dateStarted;
    }

    public Date getLastAccessed() {
        return lastAccessed;
    }

    public void setLastAccessed(Date lastAccessed) {
        this.lastAccessed = lastAccessed;
    }

    public Date getDateCompleted() {
        return dateCompleted;
    }

    public void setDateCompleted(Date dateCompleted) {
        this.dateCompleted = dateCompleted;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<Long> getCompletedSessionIds() {
        return completedSessionIds;
    }

    public void setCompletedSessionIds(List<Long> completedSessionIds) {
        this.completedSessionIds = completedSessionIds;
    }

    public List<Long> getCompletedTestIds() {
        return completedTestIds;
    }

    public void setCompletedTestIds(List<Long> completedTestIds) {
        this.completedTestIds = completedTestIds;
    }

    public CurrentSessionDetails getCurrentSession() {
        return currentSession;
    }

    public void setCurrentSession(CurrentSessionDetails currentSession) {
        this.currentSession = currentSession;
    }

    public CurrentTestDetails getCurrentTest() {
        return currentTest;
    }

    public void setCurrentTest(CurrentTestDetails currentTest) {
        this.currentTest = currentTest;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.userId = user == null ? null : user.getId();
        this.user = user;
    }

    public Long getCourseId() {
        return courseId;
    }

    @JsonIgnore
    public Long getUserId() {
        return userId;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.courseId = course == null ? null : course.getId();
        this.course = course;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
