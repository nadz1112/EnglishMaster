package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Progress;
import com.DA.EngMaster.Models.CurrentTestDetails;
import com.DA.EngMaster.Models.Quizz;
import com.DA.EngMaster.Models.Test;
import com.DA.EngMaster.Models.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.Date;
import java.util.Map;
import java.util.Objects;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@RestController
public class CourseTestController {
    private final MongoTemplate mongo;

    public CourseTestController(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @PostMapping("/MainUI/courses/{courseId}/tests/{testId}/submit")
    @Transactional
    public Progress.TestResult submit(@PathVariable Long courseId, @PathVariable Long testId,
                                      @RequestBody Map<Long, Integer> answers, HttpSession session) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!"learner".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        Query enrolled = Query.query(where("courseId").is(courseId).and("userId").is(user.getId()))
                .with(Sort.by("_id"));
        Test test = mongo.findOne(Query.query(where("_id").is(testId).and("courseId").is(courseId)), Test.class);
        if (test == null || !mongo.exists(enrolled, Progress.class)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        var questions = mongo.find(Query.query(where("testId").is(testId)), Quizz.class);
        if (questions.isEmpty() || answers.size() > questions.size()
                || answers.values().stream().anyMatch(option -> option == null || option < 0 || option > 3)
                || !questions.stream().map(Quizz::getId).collect(java.util.stream.Collectors.toSet()).containsAll(answers.keySet())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        int correct = 0;
        for (Quizz question : questions) {
            Integer option = answers.get(question.getId());
            String expected = question.getCorrectAnswer();
            var choices = Arrays.asList(question.getAnswerA(), question.getAnswerB(), question.getAnswerC(), question.getAnswerD());
            if (option != null && expected != null && Objects.equals(choices.get(option), expected)) {
                correct++;
            }
        }
        var result = new Progress.TestResult(correct, questions.size());
        var latest = new CurrentTestDetails();
        latest.setTestId(testId);
        latest.setTestTitle(test.getTestName());
        latest.setCurrentScore(correct);
        var update = new Update().set("testResults." + testId, result).set("currentTest", latest)
                .set("lastAccessed", new Date()).addToSet("completedTestIds", testId);
        Progress previous = mongo.findAndModify(enrolled, update, Progress.class);
        if (previous == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        preserveLegacyResult(previous, courseId, testId);
        return result;
    }

    private void preserveLegacyResult(Progress previous, Long courseId, Long submittedTest) {
        CurrentTestDetails last = previous.getCurrentTest();
        if (last == null || last.getTestId() == null || last.getCurrentScore() == null
                || submittedTest.equals(last.getTestId()) || last.getCurrentScore() < 0) {
            return;
        }
        Long oldTest = last.getTestId();
        String field = "testResults." + oldTest;
        if ((previous.getTestResults() != null && previous.getTestResults().containsKey(oldTest.toString()))
                || !mongo.exists(Query.query(where("_id").is(oldTest).and("courseId").is(courseId)), Test.class)) {
            return;
        }
        int total = Math.toIntExact(mongo.count(Query.query(where("testId").is(oldTest)), Quizz.class));
        if (total > 0 && last.getCurrentScore() <= total) {
            mongo.updateFirst(Query.query(where("_id").is(previous.getId()).and(field).exists(false)),
                    new Update().set(field, new Progress.TestResult(last.getCurrentScore(), total)), Progress.class);
        }
    }
}
