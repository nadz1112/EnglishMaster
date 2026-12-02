package com.DA.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.ReadOnlyProperty;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

import java.util.*;
import java.util.stream.Collectors;

@Document("user")
public class User {
    @Id
    private Long id;
    @Indexed
    private String userName;
    private String passWord;
    private String email;
    private Date joinedAt;
    private boolean locked;
    private String accessRevision;

    private String role;
    @JsonIgnore
    private List<Long> savedCourseIds = new ArrayList<>();

    private byte[] UserAvatar;
    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ 'creatorId': ?#{#self._id} }", sort = "{ '_id': 1 }")
    @JsonManagedReference(value = "user-createdCourses")
    private List<Course> createdCourses;

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ 'userId': ?#{#self._id} }", sort = "{ '_id': 1 }")
    @JsonManagedReference(value = "user-progresses") // Manages JSON serialization for Progress relationship
    private List<Progress> progress ;

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", userName='" + (userName != null ? userName : "N/A") + '\'' +
                ", email='" + (email != null ? email : "N/A") + '\'' +
                ", role='" + (role != null ? role : "N/A") + '\'' +
                ", UserAvatar=" + (UserAvatar != null ? Arrays.toString(UserAvatar) : "N/A") +
                // For createdCourses, print only the IDs or relevant information
                ", createdCourses=" + (createdCourses != null ? createdCourses.stream().map(course -> course.getCourseName()).collect(Collectors.toList()) : "N/A") +
                // For progress, print only the IDs or relevant information
                ", progress=" + (progress != null ? progress.stream().map(p -> p.getId()).collect(Collectors.toList()) : "N/A") +
                '}';
    }



    public List<Progress> getProgress() {
        return progress;
    }

    public void setProgress(List<Progress> progress) {
        this.progress = progress;
    }

    public List<Course> getCreatedCourses() {
        return createdCourses;
    }

    public void setCreatedCourses(List<Course> createdCourses) {
        this.createdCourses = createdCourses;
    }

    public byte[] getUserAvatar() {
        return UserAvatar;
    }

    public void setUserAvatar(byte[] userAvatar) {
        UserAvatar = userAvatar;
    }


    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public String getPassWord() {
        return passWord;
    }

    public void setPassWord(String passWord) {
        this.passWord = passWord;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Date getJoinedAt() { return joinedAt; }

    public void setJoinedAt(Date joinedAt) { this.joinedAt = joinedAt; }

    @JsonIgnore
    public boolean isLocked() { return locked; }

    @JsonIgnore
    public String getAccessRevision() { return accessRevision; }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
