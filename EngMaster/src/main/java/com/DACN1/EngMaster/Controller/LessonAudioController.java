package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.LessonAudio;
import com.DACN1.EngMaster.Services.LessonAccess;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class LessonAudioController {
    private final MongoTemplate mongo;
    private final LessonAccess access;

    public LessonAudioController(MongoTemplate mongo, LessonAccess access) {
        this.mongo = mongo;
        this.access = access;
    }

    @GetMapping("/MainUI/courses/{courseId}/lessons/{lessonId}/audio")
    public ResponseEntity<Resource> play(@PathVariable Long courseId, @PathVariable Long lessonId,
                                         HttpSession session) {
        access.requireAccess(courseId, lessonId, session);
        LessonAudio audio = mongo.findById(lessonId, LessonAudio.class);
        if (audio == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(audio.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .body(new ByteArrayResource(audio.content()));
    }
}
