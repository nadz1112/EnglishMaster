package com.DACN1.EngMaster.Models;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("lesson_audio")
public record LessonAudio(@Id Long lessonId, String contentType, byte[] content) {
    public static final int MAX_BYTES = 10 * 1024 * 1024;
}
