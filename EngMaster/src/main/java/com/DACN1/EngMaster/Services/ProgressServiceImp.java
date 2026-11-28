package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.*;
import com.DACN1.EngMaster.Repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class ProgressServiceImp implements ProgressService {
    private final ProgressRepository progressRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final MongoTemplate mongo;

    @Autowired
    public ProgressServiceImp(ProgressRepository progressRepository, UserRepository userRepository,
                              CourseRepository courseRepository, MongoTemplate mongo) {
        this.progressRepository = progressRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.mongo = mongo;
    }

    @Override
    public Boolean AddProgress(Long courseId, Long userId) {
        try {
            if (courseId == null || userId == null) return false;
            var user = userRepository.findById(userId);
            var course = courseRepository.findById(courseId);
            if (user.isEmpty() || course.isEmpty()) {
                return false;
            }
            if (isEnrolled(courseId, userId)) return true;

            Date now = new Date();
            Progress progress = new Progress();
            progress.setDateStarted(now);
            progress.setLastAccessed(now);
            progress.setCourse(course.get());
            progress.setUser(user.get());
            progress.setEnrollmentKey(courseId + ":" + userId);
            progressRepository.insert(progress);
            return true;
        } catch (DuplicateKeyException retry) {
            return isEnrolled(courseId, userId);
        } catch (RuntimeException error) {
            org.slf4j.LoggerFactory.getLogger(ProgressServiceImp.class)
                    .warn("Enrollment failed ({})", error.getClass().getSimpleName());
            return false;
        }
    }

    public boolean isEnrolled(Long courseId, Long userId) {
        return mongo.exists(enrollment(courseId, userId), Progress.class);
    }

    @Override
    public Progress getProgress(Long userId, Long courseId) {
        Progress progress = mongo.findAndModify(enrollment(courseId, userId),
                new Update().set("lastAccessed", new Date()),
                FindAndModifyOptions.options().returnNew(true), Progress.class);
        if (progress == null) {
            throw new java.util.NoSuchElementException("Progress not found for this course");
        }
        return progress;
    }

    public Boolean updateSessionProgress(Long courseId, Long userId, Long sessionId) {
        Session lesson = mongo.findOne(Query.query(where("_id").is(sessionId).and("courseId").is(courseId)), Session.class);
        if (lesson == null) {
            return false;
        }
        var current = new CurrentSessionDetails();
        current.setSessionId(lesson.getId());
        current.setSessionName(lesson.getSessionName());
        current.setOrdinalNumber(lesson.getOrdinalNumbers());
        var update = new Update().addToSet("completedSessionIds", sessionId).set("currentSession", current)
                .set("lastAccessed", new Date());
        return mongo.findAndModify(enrollment(courseId, userId), update, Progress.class) != null;
    }

    public boolean completeLessonSkill(Long courseId, Long userId, Long lessonId, String skill, List<String> required) {
        Progress progress = mongo.findAndModify(enrollment(courseId, userId),
                new Update().addToSet("completedLessonSkills." + lessonId, skill).set("lastAccessed", new Date()),
                FindAndModifyOptions.options().returnNew(true), Progress.class);
        if (progress == null) return false;
        if (progress.completedSkills(lessonId).containsAll(required)) {
            updateSessionProgress(courseId, userId, lessonId);
        }
        return true;
    }

    private static Query enrollment(Long courseId, Long userId) {
        return Query.query(where("courseId").is(courseId).and("userId").is(userId)).with(Sort.by("_id"));
    }
}
