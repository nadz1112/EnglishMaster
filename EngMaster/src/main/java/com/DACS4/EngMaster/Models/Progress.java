package com.DACS4.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "Progress")
public class Progress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "progress_id", nullable = false)
    private Long id;

    @Temporal(TemporalType.TIMESTAMP)
    private Date dateStarted; // When progress began

    @Temporal(TemporalType.TIMESTAMP)
    private Date lastAccessed; // Last time the progress was updated

    @Temporal(TemporalType.TIMESTAMP)
    private Date dateCompleted; // When progress was completed (optional)

    @Column()
    private String notes; // Allow users to add custom notes

    @Column(nullable = true)
    private String status; // Progress status

    @ElementCollection
    @CollectionTable(name = "progress_completed_sessions", joinColumns = @JoinColumn(name = "progress_id"))
    @Column(name = "session_id")
    private List<Long> completedSessionIds = new ArrayList<>(); // IDs of completed sessions

    @ElementCollection
    @CollectionTable(name = "progress_completed_tests", joinColumns = @JoinColumn(name = "progress_id"))
    @Column(name = "test_id")
    private List<Long> completedTestIds = new ArrayList<>(); // IDs of completed tests

    @Embedded
    private CurrentSessionDetails currentSession;

    @Embedded
    private CurrentTestDetails currentTest;

    @ManyToOne
    @JoinColumn(name = "course_id", nullable = false)
    @JsonBackReference(value = "course-progresses") // Matches with @JsonManagedReference in Course
    private Course course;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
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
        this.user = user;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}