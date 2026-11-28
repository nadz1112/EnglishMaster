package com.DACN1.EngMaster.Models;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("lesson_score")
public record LessonScore(@Id String id, @Indexed Long lessonId, @Indexed Long userId,
                          String revision, int correct, int total) {
}
