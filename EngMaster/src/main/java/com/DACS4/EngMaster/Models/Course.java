package com.DACS4.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;

import java.sql.Date;
import java.util.List;
import java.util.stream.Collectors;


@Entity
@Table(name = "Course")
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "course_id", nullable = false)

    private Long id;
    private String courseName;
    private String author;
    private Date dateCreated;
    private String difficulty;
    private String level;
    private boolean status;
    private String description;
// dùng lob để lưu
    @Lob
    private byte[] imageAvatar;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id", referencedColumnName = "user_id") // foreign key in the Course table referencing User
    @JsonBackReference(value = "user-createdCourses")
    private User creator;

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonManagedReference(value = "course-progresses")  // Breaks the circular reference with Progress
    private List<Progress> progress;

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL)
    @JsonManagedReference(value = "Course-Tests")
    private List<Test> tests;

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL)
    @JsonManagedReference(value = "Course-Sessions")
    private List<Session> session;

    @Override
    public String toString() {
        return "Course{" +
                "id=" + id +
                ", courseName='" + (courseName != null ? courseName : "N/A") + '\'' +
                ", description='" + (description != null ? description : "N/A") + '\'' +
                ", author='" + (author != null ? author : "N/A") + '\'' +
                ", dateCreated=" + (dateCreated != null ? dateCreated.toString() : "N/A") +
                ", difficulty='" + (difficulty != null ? difficulty : "N/A") + '\'' +
                ", level='" + (level != null ? level : "N/A") + '\'' +
                ", status=" + (status) +
                ", session=" + (session != null ? session.stream().map(session -> session.getId()).collect(Collectors.toList()) : "N/A") +
                ", tests=" + (tests != null ? tests.stream().map(tests -> tests.getId()).collect(Collectors.toList()) : "N/A") +
                ", creatorId=" + (creator != null ? creator.getId() : "N/A") +
                '}';
    }

    public byte[] getImageAvatar() {
        return imageAvatar;
    }

    public void setImageAvatar(byte[] imageAvatar) {
        this.imageAvatar = imageAvatar;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public User getCreator() {
        return creator;
    }

    public void setCreator(User creator) {
        this.creator = creator;
    }

    public List<Progress> getProgress() {
        return progress;
    }

    public void setProgress(List<Progress> progress) {
        this.progress = progress;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public Date getDateCreated() {
        return dateCreated;
    }

    public void setDateCreated(Date dateCreated) {
        this.dateCreated = dateCreated;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public boolean isStatus() {
        return status;
    }

    public void setStatus(boolean status) {
        this.status = status;
    }



    public List<Test> getTests() {
        return tests;
    }

    public void setTests(List<Test> tests) {
        this.tests = tests;
    }

    public List<Session> getSession() {
        return session;
    }

    public void setSession(List<Session> session) {
        this.session = session;
    }
}
