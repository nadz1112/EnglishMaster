package com.DACN1.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.ReadOnlyProperty;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;


@Document("course")
public class Course {
    @Id
    private Long id;
    private String courseName;
    private String author;
    private Date dateCreated;
    private String difficulty;
    private String level;
    private boolean status;
    private String description;
    private byte[] imageAvatar;
    private String coverUrl;
    private String coverPublicId;


    @Indexed
    private Long creatorId;

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ '_id': ?#{#self['creatorId']} }")
    @JsonBackReference(value = "user-createdCourses")
    private User creator;

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ 'courseId': ?#{#self._id} }", sort = "{ '_id': 1 }")
    @JsonIgnore
    private List<Progress> progress;

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ 'courseId': ?#{#self._id} }", sort = "{ '_id': 1 }")
    @JsonManagedReference(value = "Course-Tests")
    private List<Test> tests;

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ 'courseId': ?#{#self._id} }", sort = "{ '_id': 1 }")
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

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    @JsonIgnore
    public String getCoverPublicId() {
        return coverPublicId;
    }

    public void setCoverPublicId(String coverPublicId) {
        this.coverPublicId = coverPublicId;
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
        this.creatorId = creator == null ? null : creator.getId();
        this.creator = creator;
    }

    @JsonIgnore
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
