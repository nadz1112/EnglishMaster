package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Session;
import com.DACN1.EngMaster.Services.LessonAccess;
import com.DACN1.EngMaster.Services.LessonVideoStorage;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@RestController
public class LessonVideoController {
    private final MongoTemplate mongo;
    private final LessonAccess access;
    private final LessonVideoStorage videos;

    public LessonVideoController(MongoTemplate mongo, LessonAccess access, LessonVideoStorage videos) {
        this.mongo = mongo;
        this.access = access;
        this.videos = videos;
    }

    @GetMapping("/MainUI/courses/{courseId}/lessons/{lessonId}/video")
    public ResponseEntity<StreamingResponseBody> play(@PathVariable Long courseId, @PathVariable Long lessonId,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader, HttpSession session) {
        access.requireAccess(courseId, lessonId, session);
        var query = Query.query(where("_id").is(lessonId).and("courseId").is(courseId));
        query.fields().include("lectureVideo");
        var lesson = mongo.findOne(query, Session.class);
        if (lesson == null || lesson.getLectureVideo() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        var video = lesson.getLectureVideo();
        long start = 0;
        long end = video.length() - 1;
        var response = ResponseEntity.ok();
        if (rangeHeader != null) {
            try {
                var ranges = HttpRange.parseRanges(rangeHeader);
                if (ranges.size() != 1) throw new IllegalArgumentException();
                start = ranges.getFirst().getRangeStart(video.length());
                end = ranges.getFirst().getRangeEnd(video.length());
                if (start > end) throw new IllegalArgumentException();
                response = ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                        .header(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + video.length());
            } catch (IllegalArgumentException ex) {
                return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                        .header(HttpHeaders.CONTENT_RANGE, "bytes */" + video.length()).build();
            }
        }
        long offset = start;
        long count = end - start + 1;
        return response.header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(video.contentType()))
                .contentLength(count)
                .body(output -> videos.stream(video, offset, count, output));
    }
}
