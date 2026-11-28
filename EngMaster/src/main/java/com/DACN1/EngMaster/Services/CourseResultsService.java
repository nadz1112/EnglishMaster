package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.CurrentTestDetails;
import com.DACN1.EngMaster.Models.LessonQuestion;
import com.DACN1.EngMaster.Models.LessonScore;
import com.DACN1.EngMaster.Models.Progress;
import com.DACN1.EngMaster.Models.Quizz;
import com.DACN1.EngMaster.Models.Session;
import com.DACN1.EngMaster.Models.Test;
import com.DACN1.EngMaster.Models.User;
import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class CourseResultsService {
    private final MongoTemplate mongo;

    public CourseResultsService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public Map<Long, Integer> enrollmentCounts(List<Long> courseIds) {
        if (courseIds.isEmpty()) {
            return Map.of();
        }
        Query query = Query.query(where("courseId").in(courseIds).and("userId").ne(null));
        query.fields().include("courseId", "userId").exclude("_id");
        Map<Long, Set<Long>> enrolled = new HashMap<>();
        for (Document row : mongo.find(query, Document.class, "progress")) {
            long course = row.get("courseId", Number.class).longValue();
            enrolled.computeIfAbsent(course, ignored -> new HashSet<>()).add(row.get("userId", Number.class).longValue());
        }
        Map<Long, Integer> counts = new HashMap<>();
        enrolled.forEach((course, students) -> counts.put(course, students.size()));
        return counts;
    }

    public Overview load(Long courseId, List<Session> lessons, List<Test> tests, String selection) {
        Query progressQuery = Query.query(where("courseId").is(courseId).and("userId").ne(null)).with(Sort.by("_id"));
        progressQuery.fields().include("userId", "completedSessionIds", "completedTestIds", "currentTest", "testResults");
        Map<Long, List<Progress>> progressByUser = new HashMap<>();
        for (Progress progress : mongo.find(progressQuery, Progress.class)) {
            progressByUser.computeIfAbsent(progress.getUserId(), ignored -> new ArrayList<>()).add(progress);
        }
        Query namesQuery = Query.query(where("_id").in(progressByUser.keySet()));
        namesQuery.fields().include("userName");
        Map<Long, String> names = new HashMap<>();
        for (User user : mongo.find(namesQuery, User.class)) {
            names.put(user.getId(), user.getUserName());
        }

        Set<Long> lessonIds = new HashSet<>(lessons.stream().map(Session::getId).toList());
        Set<Long> testIds = new HashSet<>(tests.stream().map(Test::getId).toList());
        List<Student> students = new ArrayList<>();
        progressByUser.forEach((id, rows) -> {
            String name = names.getOrDefault(id, "Học viên #" + id);
            Set<Long> completedLessons = new HashSet<>();
            Set<Long> completedTests = new HashSet<>();
            for (Progress row : rows) {
                if (row.getCompletedSessionIds() != null) completedLessons.addAll(row.getCompletedSessionIds());
                if (row.getCompletedTestIds() != null) completedTests.addAll(row.getCompletedTestIds());
            }
            CourseCompletion progress = CourseCompletion.measure(lessonIds, testIds, completedLessons, completedTests);
            students.add(new Student(name, progress.lessons(), progress.tests(), progress.percent(), progress.percent() == 100));
        });
        students.sort(Comparator.comparing(Student::name, String.CASE_INSENSITIVE_ORDER));

        List<Assessment> assessments = new ArrayList<>();
        for (Test test : tests) {
            assessments.add(new Assessment("test-" + test.getId(), test.getId(), "test",
                    "Bài kiểm tra " + test.getTestNumber() + " · " + test.getTestName()));
        }
        if (!lessonIds.isEmpty()) {
            Query questionQuery = Query.query(where("lessonId").in(lessonIds));
            questionQuery.fields().include("lessonId", "skill").exclude("_id");
            Set<String> skills = new HashSet<>();
            for (LessonQuestion question : mongo.find(questionQuery, LessonQuestion.class)) {
                skills.add(question.skill() + "-" + question.lessonId());
            }
            for (Session lesson : lessons) {
                for (String skill : List.of("listening", "reading")) {
                    String key = skill + "-" + lesson.getId();
                    if (skills.contains(key)) {
                        String label = skill.equals("listening") ? "Nghe" : "Đọc";
                        assessments.add(new Assessment(key, lesson.getId(), skill,
                                "Unit " + lesson.getOrdinalNumbers() + " · " + lesson.getSessionName() + " · " + label));
                    }
                }
            }
        }
        Assessment selected = assessments.stream().filter(entry -> entry.key().equals(selection)).findFirst()
                .orElse(assessments.isEmpty() ? null : assessments.getFirst());
        Map<Long, Progress.TestResult> results = selected == null ? Map.of()
                : selected.skill().equals("test") ? courseTestScores(selected.id(), progressByUser)
                : lessonScores(selected, progressByUser.keySet());
        return new Overview(students, lessons.size(), tests.size(), assessments, selected, rank(results, names));
    }

    private Map<Long, Progress.TestResult> courseTestScores(Long testId, Map<Long, List<Progress>> enrollment) {
        int questionCount = Math.toIntExact(mongo.count(Query.query(where("testId").is(testId)), Quizz.class));
        Map<Long, Progress.TestResult> scores = new HashMap<>();
        enrollment.forEach((user, rows) -> {
            for (Progress row : rows) {
                Progress.TestResult score = row.getTestResults() == null ? null : row.getTestResults().get(testId.toString());
                if (score != null) {
                    scores.put(user, score);
                    return;
                }
            }
            for (Progress row : rows) {
                CurrentTestDetails last = row.getCurrentTest();
                if (last != null && testId.equals(last.getTestId()) && last.getCurrentScore() != null
                        && last.getCurrentScore() >= 0 && last.getCurrentScore() <= questionCount) {
                    scores.put(user, new Progress.TestResult(last.getCurrentScore(), questionCount));
                    return;
                }
            }
        });
        return scores;
    }

    private Map<Long, Progress.TestResult> lessonScores(Assessment assessment, Set<Long> enrolled) {
        Map<Long, Progress.TestResult> scores = new HashMap<>();
        var questions = mongo.find(Query.query(where("lessonId").is(assessment.id()).and("skill").is(assessment.skill()))
                .with(Sort.by("num", "_id")), LessonQuestion.class);
        String revision = LessonQuestion.exerciseRevision(questions);
        Query filter = Query.query(where("lessonId").is(assessment.id()).and("userId").in(enrolled).and("revision").is(revision));
        for (LessonScore score : mongo.find(filter, LessonScore.class)) {
            if (score.id().endsWith(":" + assessment.skill())) {
                scores.put(score.userId(), new Progress.TestResult(score.correct(), score.total()));
            }
        }
        return scores;
    }

    private static List<Rank> rank(Map<Long, Progress.TestResult> scores, Map<Long, String> names) {
        var sorted = scores.entrySet().stream()
                .filter(entry -> entry.getValue().total() > 0)
                .sorted(Comparator.<Map.Entry<Long, Progress.TestResult>>comparingDouble(entry -> ratio(entry.getValue()))
                        .reversed().thenComparing(entry -> names.getOrDefault(entry.getKey(), ""), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Map.Entry::getKey))
                .toList();
        List<Rank> ranks = new ArrayList<>();
        double previous = -1;
        int rank = 0;
        for (var entry : sorted) {
            var score = entry.getValue();
            double fraction = ratio(score);
            if (fraction != previous) {
                rank = ranks.size() + 1;
                previous = fraction;
            }
            String name = names.getOrDefault(entry.getKey(), "Học viên #" + entry.getKey());
            ranks.add(new Rank(rank, name, score.correct(), score.total(), Math.round(fraction * 1000) / 10.0));
        }
        return ranks;
    }

    private static double ratio(Progress.TestResult score) {
        return (double) score.correct() / score.total();
    }

    public record Student(String name, int lessons, int tests, int percent, boolean completed) {}
    public record Assessment(String key, Long id, String skill, String title) {}
    public record Rank(int place, String name, int correct, int total, double percent) {}
    public record Overview(List<Student> students, int lessonCount, int testCount, List<Assessment> assessments,
                           Assessment selected, List<Rank> ranking) {}
}
