package com.DACN1.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.ReadOnlyProperty;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

@Document("vocab")
public class Vocab {
    @Id
    private Long id;

    private String vocabulary;
    private String meaning;
    private String phonetic ;
    private String flashcardFront;
    private String flashcardBack;
    private String flashcardExample;

    public String getFlashcardFront() {
        return flashcardFront;
    }

    public String getFlashcardBack() {
        return flashcardBack;
    }

    public String getFlashcardExample() {
        return flashcardExample;
    }

    public void setFlashcardExample(String flashcardExample) {
        this.flashcardExample = flashcardExample;
    }

    public String cardFront() {
        return flashcardFront == null || flashcardFront.isBlank() ? vocabulary : flashcardFront;
    }

    public String cardBack() {
        return flashcardBack == null || flashcardBack.isBlank() ? meaning : flashcardBack;
    }

    @Indexed
    private Long sessionId;

    @ReadOnlyProperty
    @DocumentReference(lazy = true, lookup = "{ '_id': ?#{#self['sessionId']} }")
    @JsonBackReference
    private Session session;

    @Override
    public String toString() {
        return "Vocab{" +
                "id=" + id +
                ", vocabulary='" + vocabulary + '\'' +
                ", meaning='" + meaning + '\'' +
                ", phonetic='" + phonetic + '\'' +
                ", session=" + (session != null ? session.getId() : "N/A") +
                '}';
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getVocabulary() {
        return vocabulary;
    }

    public void setVocabulary(String vocabulary) {
        this.vocabulary = vocabulary;
    }

    public String getMeaning() {
        return meaning;
    }

    public void setMeaning(String meaning) {
        this.meaning = meaning;
    }

    public String getPhonetic() {
        return phonetic;
    }

    public void setPhonetic(String phonic) {
        this.phonetic = phonic;
    }

    public Session getSession() {
        return session;
    }

    public void setSession(Session session) {
        this.sessionId = session == null ? null : session.getId();
        this.session = session;
    }
}
