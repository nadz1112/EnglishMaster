package com.DACN1.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;

@Entity
@Table(name = "Grammar")
public class Grammar {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "grammar_id", nullable = false)
    private Long id;
    private String grammarname;
    private String formula;
    private String example;
    @Column(name = "`usage`")
    private String usage;

    @ManyToOne
    @JoinColumn(name = "session_id")
    @JsonBackReference
    private Session session;

    @Override
    public String toString() {
        return "Grammar{" +
                "id=" + id +
                ", grammar='" + grammarname + '\'' +
                ", formula='" + formula + '\'' +
                ", example='" + example + '\'' +
                ", usage='" + usage + '\'' +
                ", session=" + (session != null ? session.getId() : "N/A") +
                '}';
    }

    public String getGrammarname() {
        return grammarname;
    }

    public void setGrammarname(String grammarname) {
        this.grammarname = grammarname;
    }



    public String getFormula() {
        return formula;
    }

    public void setFormula(String formula) {
        this.formula = formula;
    }

    public String getExample() {
        return example;
    }

    public void setExample(String example) {
        this.example = example;
    }

    public String getUsage() {
        return usage;
    }

    public void setUsage(String usage) {
        this.usage = usage;
    }

    public Session getSession() {
        return session;
    }

    public void setSession(Session session) {
        this.session = session;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
