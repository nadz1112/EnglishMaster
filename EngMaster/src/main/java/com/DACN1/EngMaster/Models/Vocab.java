package com.DACN1.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;

@Entity
@Table(name = "Vocab")
public class Vocab {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // tự đông tăng id khi thêm bản ghi mới
    @Column(name = "vocab_id", nullable = false)
    private Long id;

    private String vocabulary;
    private String meaning;
    private String phonetic ;

    @ManyToOne
    @JoinColumn(name = "session_id")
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
        this.session = session;
    }
}
