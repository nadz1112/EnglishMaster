package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Progress;
import com.DACN1.EngMaster.Models.Session;
import com.DACN1.EngMaster.Models.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Component
public class LessonAccess {
    private final MongoTemplate mongo;

    public LessonAccess(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public Long requireAccess(Long courseId, Long lessonId, HttpSession session) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        Long userId = user.getId();
        boolean owner = mongo.exists(Query.query(where("_id").is(courseId).and("creatorId").is(userId)),
                Course.class);
        if (!owner && !mongo.exists(Query.query(where("courseId").is(courseId).and("userId").is(userId)),
                Progress.class)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!mongo.exists(Query.query(where("_id").is(lessonId).and("courseId").is(courseId)), Session.class)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return userId;
    }
}
