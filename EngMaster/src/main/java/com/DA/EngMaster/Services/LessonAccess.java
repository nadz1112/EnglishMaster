package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.Progress;
import com.DA.EngMaster.Models.Session;
import com.DA.EngMaster.Models.User;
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
        String role = user.getRole();
        if ("lecturer".equalsIgnoreCase(role)) {
            boolean owner = mongo.exists(Query.query(where("_id").is(courseId).and("creatorId").is(userId)),
                    Course.class);
            if (!owner) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
        } else if ("learner".equalsIgnoreCase(role)) {
            boolean enrolled = mongo.exists(Query.query(where("courseId").is(courseId).and("userId").is(userId)),
                    Progress.class);
            if (!enrolled) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!mongo.exists(Query.query(where("_id").is(lessonId).and("courseId").is(courseId)), Session.class)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return userId;
    }
}
