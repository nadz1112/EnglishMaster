package com.DACN1.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.ReadOnlyProperty;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

import java.util.ArrayList;
import java.util.List;

@Document("session")
public class Session {
    @Id
    private Long id;

    private String sessionName;
    private Integer  ordinalNumbers;
    private String description;
    private boolean status;
    private String audioUrl;
    private boolean audioUploaded;
    private String transcript;
    private String passage;
    private String readingTranslation;
    private String readingPrompt;
    // Preserve previously authored prompts when saving an existing lesson.
    private String speakingPrompt;
    private String writingPrompt;
    private LessonVideo lectureVideo;

    @com.fasterxml.jackson.annotation.JsonIgnore
    public LessonVideo getLectureVideo() {
        return lectureVideo;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public boolean isAudioUploaded() {
        return audioUploaded;
    }

    public String getTranscript() {
        return transcript;
    }

    public String getPassage() {
        return passage;
    }

    public String getReadingTranslation() {
        return readingTranslation;
    }

    public String getReadingPrompt() {
        return readingPrompt;
    }

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ 'sessionId': ?#{#self._id} }", sort = "{ '_id': 1 }")
    @JsonManagedReference
    @JsonInclude(JsonInclude.Include.NON_EMPTY)  // Only include non-empty vocabularies
    private List<Grammar> grammar = new ArrayList<>();
    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ 'sessionId': ?#{#self._id} }", sort = "{ '_id': 1 }")
    @JsonManagedReference
    @JsonInclude(JsonInclude.Include.NON_EMPTY)  // Only include non-empty grammars
    private List<Vocab> vocab = new ArrayList<>();

    @Indexed
    private Long courseId;

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ '_id': ?#{#self['courseId']} }")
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
        this.courseId = course == null ? null : course.getId();
        this.course = course;
    }
}
