package com.DA.EngMaster.Repository;

import com.DA.EngMaster.Models.*;
import com.DA.EngMaster.Services.CourseCoverStorage;
import com.DA.EngMaster.Services.LessonVideoStorage;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@Component
public class MongoCascadeDelete {
    private final MongoTemplate mongo;
    private final MongoLargeFiles largeFiles;
    private final CourseCoverStorage covers;
    private final LessonVideoStorage videos;

    MongoCascadeDelete(MongoTemplate mongo, MongoLargeFiles largeFiles, CourseCoverStorage covers, LessonVideoStorage videos) {
        this.mongo = mongo;
        this.largeFiles = largeFiles;
        this.covers = covers;
        this.videos = videos;
    }

    @Transactional
    public void user(Long userId) {
        for (Long courseId : ids(query(where("creatorId").is(userId)), Course.class)) {
            course(courseId);
        }
        for (Long requestId : ids(query(where("userId").is(userId)), BecomeLecRequest.class)) {
            lecturerRequest(requestId);
        }
        mongo.remove(query(where("userId").is(userId)), Progress.class);
        mongo.remove(query(where("userId").is(userId)), LessonScore.class);
        mongo.remove(query(where("userId").is(userId)), PersonalVocab.class);
        mongo.remove(query(where("userId").is(userId)), ChatConversation.class);
        mongo.remove(query(where("_id").is(userId)), User.class);
        largeFiles.deleteAfterCommit("user", userId);
    }

    @Transactional
    public void course(Long courseId) {
        Query coverQuery = query(where("_id").is(courseId));
        coverQuery.fields().include("coverPublicId");
        Course cover = mongo.findOne(coverQuery, Course.class);
        Query children = query(where("courseId").is(courseId));
        for (Long sessionId : ids(children, Session.class)) {
            session(sessionId);
        }
        for (Long testId : ids(children, Test.class)) {
            test(testId);
        }
        mongo.remove(children, Progress.class);
        mongo.remove(query(where("_id").is(courseId)), Course.class);
        largeFiles.deleteAfterCommit("course", courseId);
        if (cover != null) {
            covers.deleteAfterCommit(cover.getCoverPublicId());
        }
    }

    @Transactional
    public void session(Long sessionId) {
        Query children = query(where("sessionId").is(sessionId));
        mongo.remove(children, Grammar.class);
        mongo.remove(children, Vocab.class);
        mongo.remove(query(where("_id").is(sessionId)), LessonAudio.class);
        Query exercises = query(where("lessonId").is(sessionId));
        mongo.remove(exercises, LessonQuestion.class);
        mongo.remove(exercises, LessonScore.class);
        var lesson = mongo.findAndRemove(query(where("_id").is(sessionId)), Session.class);
        if (lesson != null) videos.deleteAfterCommit(lesson.getLectureVideo());
    }

    @Transactional
    public void test(Long testId) {
        mongo.remove(query(where("testId").is(testId)), Quizz.class);
        mongo.remove(query(where("_id").is(testId)), Test.class);
    }

    @Transactional
    public void lecturerRequest(Long requestId) {
        mongo.remove(query(where("_id").is(requestId)), BecomeLecRequest.class);
        largeFiles.deleteAfterCommit("become_lec_request", requestId);
    }

    private List<Long> ids(Query filter, Class<?> type) {
        return mongo.query(type).distinct("_id").matching(filter).as(Long.class).all();
    }
}
