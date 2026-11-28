package com.DACN1.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.ReadOnlyProperty;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

import java.util.List;

@Document("test")
public class Test {
    @Id
    private Long id;

    private String testName;
    private Integer testNumber;

    private Integer numberOfQuizz;
    @Transient
    private Integer numberOfRightQuizz;

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ 'testId': ?#{#self._id} }", sort = "{ '_id': 1 }")
    @JsonManagedReference(value = "Test-Quizzs")
    private List<Quizz> quizz;

    @Indexed
    private Long courseId;

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ '_id': ?#{#self['courseId']} }")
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
        this.courseId = course == null ? null : course.getId();
        this.course = course;
    }
}
