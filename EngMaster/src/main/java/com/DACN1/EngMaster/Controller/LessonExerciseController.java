package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.LessonQuestion;
import com.DACN1.EngMaster.Models.LessonScore;
import com.DACN1.EngMaster.Services.LessonAccess;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@RestController
@RequestMapping("/MainUI/courses/{courseId}/lessons/{lessonId}/exercises/{skill}")
public class LessonExerciseController {
    private final MongoTemplate mongo;
    private final LessonAccess access;
    public LessonExerciseController(MongoTemplate mongo, LessonAccess access) {
        this.mongo = mongo;
        this.access = access;
    }

    @GetMapping
    public Exercise view(@PathVariable Long courseId, @PathVariable Long lessonId, @PathVariable String skill,
                         HttpSession session) {
        Long userId = access.requireAccess(courseId, lessonId, session);
        List<LessonQuestion> questions = questions(lessonId, skill);
        String revision = LessonQuestion.exerciseRevision(questions);
        LessonScore previous = mongo.findById(scoreId(lessonId, userId, skill), LessonScore.class);
        Score score = previous == null || !revision.equals(previous.revision())
                ? null : new Score(previous.correct(), previous.total());
        return new Exercise(revision, questions.stream().map(question ->
                new Question(question.id(), question.title(), question.options())).toList(), score);
    }

    @PostMapping
    public Result grade(@PathVariable Long courseId, @PathVariable Long lessonId, @PathVariable String skill,
                        @RequestBody Submission submission, HttpSession session) {
        Long userId = access.requireAccess(courseId, lessonId, session);
        List<LessonQuestion> questions = questions(lessonId, skill);
        String revision = LessonQuestion.exerciseRevision(questions);
        if (!revision.equals(submission.revision())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        Map<Long, Integer> answers = submission.answers();
        if (questions.isEmpty() || answers == null || answers.size() != questions.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        var feedback = new LinkedHashMap<Long, Boolean>();
        var solutions = new LinkedHashMap<Long, Solution>();
        int correct = 0;
        for (LessonQuestion question : questions) {
            Integer option = answers.get(question.id());
            if (option == null || option < 0 || option >= question.options().size()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            }
            int correctOption = question.correctAnswer().charAt(0) - 'A';
            boolean matches = option == correctOption;
            feedback.put(question.id(), matches);
            solutions.put(question.id(), new Solution(question.correctAnswer(),
                    question.options().get(correctOption), question.explanation()));
            if (matches) {
                correct++;
            }
        }

        mongo.save(new LessonScore(scoreId(lessonId, userId, skill), lessonId, userId, revision,
                correct, questions.size()));
        return new Result(new Score(correct, questions.size()), feedback, solutions);
    }

    private List<LessonQuestion> questions(Long lessonId, String skill) {
        if (!"listening".equals(skill) && !"reading".equals(skill)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return mongo.find(Query.query(where("lessonId").is(lessonId).and("skill").is(skill))
                .with(Sort.by("num", "_id")), LessonQuestion.class);
    }

    private static String scoreId(Long lessonId, Long userId, String skill) {
        return lessonId + ":" + userId + ":" + skill;
    }

    public record Question(Long id, String title, List<String> options) {}
    public record Score(int correct, int total) {}
    public record Exercise(String revision, List<Question> questions, Score latestScore) {}
    public record Submission(String revision, Map<Long, Integer> answers) {}
    public record Solution(String option, String answer, String explanation) {}
    public record Result(Score score, Map<Long, Boolean> feedback, Map<Long, Solution> solutions) {}
}
