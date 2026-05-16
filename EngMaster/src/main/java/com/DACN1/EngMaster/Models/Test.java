package com.DACS4.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;

import java.util.List;

@Entity
@Table(name = "Test")
public class Test {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "test_id", nullable = false)
    private Long id;

    private String testName;
    private Integer testNumber;

    private Integer numberOfQuizz;
    @Transient
    private Integer numberOfRightQuizz;

    @OneToMany(mappedBy = "test", cascade = CascadeType.ALL)
    @JsonManagedReference(value = "Test-Quizzs")
    private List<Quizz> quizz;

    @ManyToOne
    @JoinColumn(name = "course_id")
    @JsonBackReference(value = "Course-Tests")
    private Course course;


    @Override
    public String toString() {
        return "Test{" +
                "id=" + id +
                ", testName='" + testName + '\'' +
                ", testNumber=" + testNumber +
                ", numberOfQuizz=" + numberOfQuizz +
                ", numberOfRightQuizz=" + numberOfRightQuizz +
                ", quizz=" + quizz +
                ", course=" + (course != null ? course.getId() : "N/A") +
                '}';
    }

    public Integer getTestNumber() {
        return testNumber;
    }

    public void setTestNumber(Integer testNumber) {
        this.testNumber = testNumber;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTestName() {
        return testName;
    }

    public void setTestName(String testName) {
        this.testName = testName;
    }

    public Integer getNumberOfQuizz() {
        return numberOfQuizz;
    }

    public void setNumberOfQuizz(Integer numberOfQuizz) {
        this.numberOfQuizz = numberOfQuizz;
    }

    public Integer getNumberOfRightQuizz() {
        return numberOfRightQuizz;
    }

    public void setNumberOfRightQuizz(Integer numberOfRightQuizz) {
        this.numberOfRightQuizz = numberOfRightQuizz;
    }

    public List<Quizz> getQuizz() {
        return quizz;
    }

    public void setQuizz(List<Quizz> quizz) {
        this.quizz = quizz;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }
}
