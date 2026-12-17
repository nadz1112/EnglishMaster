package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.Grammar;
import com.DA.EngMaster.Models.Quizz;
import com.DA.EngMaster.Models.Session;
import com.DA.EngMaster.Models.Test;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Models.Vocab;
import jakarta.servlet.http.HttpSession;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Component
public class CourseOwnershipGuard {
    private final MongoTemplate mongo;

    public CourseOwnershipGuard(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public User requireLecturer(HttpSession session) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập.");
        }
        if (!"lecturer".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chỉ giảng viên được thực hiện thao tác này.");
        }
        return user;
    }

    public Course requireOwnedCourse(Long courseId, HttpSession session) {
        User lecturer = requireLecturer(session);
        if (courseId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu mã khóa học.");
        }
        Course course = mongo.findOne(
                Query.query(where("_id").is(courseId).and("creatorId").is(lecturer.getId())),
                Course.class);
        if (course == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khóa học thuộc quyền sở hữu của bạn.");
        }
        return course;
    }

    public Session requireOwnedSession(Long sessionId, HttpSession session) {
        requireLecturer(session);
        if (sessionId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu mã chương học.");
        }
        Long courseId = readForeignKey(Session.class, sessionId, "courseId");
        requireOwnedCourse(courseId, session);
        Session lesson = mongo.findById(sessionId, Session.class);
        if (lesson == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chương học.");
        }
        return lesson;
    }

    public Test requireOwnedTest(Long testId, HttpSession session) {
        requireLecturer(session);
        if (testId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu mã bài kiểm tra.");
        }
        Long courseId = readForeignKey(Test.class, testId, "courseId");
        requireOwnedCourse(courseId, session);
        Test test = mongo.findById(testId, Test.class);
        if (test == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bài kiểm tra.");
        }
        return test;
    }

    public void requireOwnedVocab(Long vocabId, HttpSession session) {
        requireLecturer(session);
        if (vocabId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu mã từ vựng.");
        }
        Long sessionId = readForeignKey(Vocab.class, vocabId, "sessionId");
        requireOwnedSession(sessionId, session);
    }

    public void requireOwnedGrammar(Long grammarId, HttpSession session) {
        requireLecturer(session);
        if (grammarId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu mã ngữ pháp.");
        }
        Long sessionId = readForeignKey(Grammar.class, grammarId, "sessionId");
        requireOwnedSession(sessionId, session);
    }

    public void requireOwnedQuizz(Long quizzId, HttpSession session) {
        requireLecturer(session);
        if (quizzId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu mã câu hỏi.");
        }
        Long testId = readForeignKey(Quizz.class, quizzId, "testId");
        requireOwnedTest(testId, session);
    }

    private Long readForeignKey(Class<?> entityType, Long id, String field) {
        Query query = Query.query(where("_id").is(id));
        query.fields().include(field);
        Document doc = mongo.findOne(query, Document.class, mongo.getCollectionName(entityType));
        if (doc == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu.");
        }
        Object value = doc.get(field);
        if (!(value instanceof Number number)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không xác định được quyền sở hữu.");
        }
        return number.longValue();
    }
}
