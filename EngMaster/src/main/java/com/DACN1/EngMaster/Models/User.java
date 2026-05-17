package com.DACN1.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;

import java.util.*;
import java.util.stream.Collectors;

@Entity
@Table(name = "user")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id", nullable = false)
    private Long id;
    @Column(name = "user_name")   // ✅ map đúng cột DB
    private String userName;
    @Column(name = "pass_word")   // ✅ map đúng cột DB
    private String passWord;
    @Column(name = "email")
    private String email;

    private String role;

    @Lob
    @Column(name = "user_avatar")
    private byte[] UserAvatar;
    @OneToMany(cascade = CascadeType.ALL,mappedBy = "creator", fetch = FetchType.LAZY)
    @JsonManagedReference(value = "user-createdCourses")
    private List<Course> createdCourses;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonManagedReference(value = "user-progresses") // Manages JSON serialization for Progress relationship
    private List<Progress> progress ;

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", userName='" + (userName != null ? userName : "N/A") + '\'' +
                ", passWord='" + (passWord != null ? passWord : "N/A") + '\'' +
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

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
