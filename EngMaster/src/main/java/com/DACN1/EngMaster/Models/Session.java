package com.DACN1.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "Session")
public class Session {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "session_id", nullable = false)
    private Long id;

    private String sessionName;
    private Integer  ordinalNumbers;
    private String description;
    private boolean status;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL)
    @JsonManagedReference
    @JsonInclude(JsonInclude.Include.NON_EMPTY)  // Only include non-empty vocabularies
    private List<Grammar> grammar = new ArrayList<>();
    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL)
    @JsonManagedReference
    @JsonInclude(JsonInclude.Include.NON_EMPTY)  // Only include non-empty grammars
    private List<Vocab> vocab = new ArrayList<>();

    @ManyToOne
    @JoinColumn(name = "course_id")
    @JsonBackReference(value = "Course-Sessions")
    private Course course;

    @Override
    public String toString() {
        return "Session{" +
                "id=" + id +
                ", sessionName='" + sessionName + '\'' +
                ", OrdinalNumbers='" + ordinalNumbers + '\'' +
                ", status=" + status +
                ", grammar=" + (grammar != null ? grammar.stream().map(Grammar::getGrammarname).toList() : "N/A") +
                ", vocabulary=" + (vocab != null ? vocab.stream().map(Vocab::getVocabulary).toList() : "N/A") +
                ", course=" + (course != null ? course.getId() + " Name: " + course.getCourseName() : "null") +
                '}';
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSessionName() {
        return sessionName;
    }

    public void setSessionName(String sessionName) {
        this.sessionName = sessionName;
    }

    public Integer  getOrdinalNumbers() {
        return ordinalNumbers;
    }

    public void setOrdinalNumbers(Integer  OrdinalNumbers) {
        this.ordinalNumbers = OrdinalNumbers;
    }

    public List<Vocab> getVocab() {
        return vocab;
    }

    public void setVocab(List<Vocab> vocab) {
        this.vocab = vocab;
    }

    public List<Grammar> getGrammar() {
        return grammar;
    }

    public void setGrammar(List<Grammar> grammar) {
        this.grammar = grammar;
    }

    public boolean isStatus() {
        return status;
    }

    public void setStatus(boolean status) {
        this.status = status;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }
}