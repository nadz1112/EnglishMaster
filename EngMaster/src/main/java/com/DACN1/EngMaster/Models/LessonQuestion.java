package com.DACN1.EngMaster.Models;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;
import java.util.HexFormat;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Document("lesson_question")
@CompoundIndex(def = "{'lessonId': 1, 'skill': 1, 'num': 1}")
public record LessonQuestion(@Id Long id, Long lessonId, String skill, String title, Integer num,
                             String answerA, String answerB, String answerC, String answerD,
                             String correctAnswer, String explanation, String revision) {
    public List<String> options() {
        return List.of(answerA, answerB, answerC, answerD);
    }

    public static String exerciseRevision(List<LessonQuestion> questions) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (LessonQuestion question : questions) {
                digest.update(question.revision().getBytes(StandardCharsets.UTF_8));
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("Could not identify lesson exercise revision", error);
        }
    }
}
