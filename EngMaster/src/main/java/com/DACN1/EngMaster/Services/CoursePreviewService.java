package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Progress;
import com.DACN1.EngMaster.Models.Session;
import com.DACN1.EngMaster.Models.Test;
import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class CoursePreviewService {
    public static final List<String> LESSON_SKILLS = List.of("video", "listening", "reading", "vocabulary", "grammar");
    private static final Map<String, String> SKILL_LABELS = Map.of("video", "Video bài giảng", "listening", "Nghe",
            "reading", "Đọc", "vocabulary", "Từ vựng", "grammar", "Ngữ pháp");
    private final MongoTemplate mongo;

    public CoursePreviewService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public Preview load(Long courseId) {
        var query = Query.query(where("_id").is(courseId));
        query.fields().include("courseName", "author", "description", "level", "difficulty", "coverUrl", "dateCreated");
        Course course = mongo.findOne(query, Course.class);
        if (course == null) return null;

        var unitQuery = Query.query(where("courseId").is(courseId)).with(Sort.by("ordinalNumbers", "_id"));
        unitQuery.fields().include("sessionName", "ordinalNumbers", "description", "audioUploaded", "audioUrl", "transcript",
                "passage", "readingTranslation", "readingPrompt", "lectureVideo");
        var sessions = mongo.find(unitQuery, Session.class);
        var ids = sessions.stream().map(Session::getId).toList();
        var words = counts("vocab", "sessionId", ids, "");
        var grammar = counts("grammar", "sessionId", ids, "");
        var listening = counts("lesson_question", "lessonId", ids, "listening");
        var reading = counts("lesson_question", "lessonId", ids, "reading");
        var units = new ArrayList<Unit>();
        for (Session session : sessions) {
            Long id = session.getId();
            int vocabulary = words.getOrDefault(id, 0);
            int grammarCount = grammar.getOrDefault(id, 0);
            int listeningCount = listening.getOrDefault(id, 0);
            int readingCount = reading.getOrDefault(id, 0);
            var content = new ArrayList<Section>();
            if (session.getLectureVideo() != null) content.add(new Section("video", SKILL_LABELS.get("video"), 0, ""));
            if (session.isAudioUploaded() || present(session.getAudioUrl()) || present(session.getTranscript()) || listeningCount > 0) {
                content.add(new Section("listening", SKILL_LABELS.get("listening"), listeningCount, "câu hỏi"));
            }
            if (present(session.getPassage()) || present(session.getReadingTranslation())
                    || present(session.getReadingPrompt()) || readingCount > 0) {
                content.add(new Section("reading", SKILL_LABELS.get("reading"), readingCount, "câu hỏi"));
            }
            if (vocabulary > 0) {
                content.add(new Section("vocabulary", SKILL_LABELS.get("vocabulary"), vocabulary, "từ mới"));
                content.add(new Section("flashcards", "Flashcards", vocabulary, "thẻ"));
            }
            if (grammarCount > 0) content.add(new Section("grammar", SKILL_LABELS.get("grammar"), grammarCount, "chủ điểm"));
            units.add(new Unit(id, session.getOrdinalNumbers() == null ? units.size() + 1 : session.getOrdinalNumbers(),
                    session.getSessionName(), session.getDescription(), content,
                    content.stream().map(Section::key).collect(Collectors.joining(" "))));
        }

        var testQuery = Query.query(where("courseId").is(courseId)).with(Sort.by("testNumber", "_id"));
        testQuery.fields().include("testName", "testNumber");
        var tests = mongo.find(testQuery, Test.class);
        var questions = counts("quizz", "testId", tests.stream().map(Test::getId).toList(), "");
        List<Assessment> assessments = tests.stream().map(test -> new Assessment(test.getId(), test.getTestName(),
                questions.getOrDefault(test.getId(), 0))).toList();

        List<String> outcomes = new ArrayList<>();
        if (!listening.isEmpty() || units.stream().anyMatch(unit -> unit.skills().contains("listening"))) {
            outcomes.add("Luyện nghe và nhận biết ý chính trong bài.");
        }
        if (!reading.isEmpty() || units.stream().anyMatch(unit -> unit.skills().contains("reading"))) {
            outcomes.add("Luyện đọc hiểu qua nội dung từng unit.");
        }
        if (!words.isEmpty()) outcomes.add("Học từ vựng theo chủ đề và ôn lại với flashcards.");
        if (!grammar.isEmpty()) outcomes.add("Ôn tập các cấu trúc ngữ pháp của khóa học.");
        if (!assessments.isEmpty()) outcomes.add("Tự kiểm tra kiến thức qua bài trắc nghiệm.");
        int checks = listening.values().stream().mapToInt(Integer::intValue).sum()
                + reading.values().stream().mapToInt(Integer::intValue).sum();
        return new Preview(course, units, assessments, checks, outcomes);
    }

    public LearningPlan learningPlan(Preview preview, Progress progress) {
        Set<Long> doneUnits = progress.getCompletedSessionIds() == null ? Set.of()
                : new HashSet<>(progress.getCompletedSessionIds());
        Set<Long> doneTests = progress.getCompletedTestIds() == null ? Set.of()
                : new HashSet<>(progress.getCompletedTestIds());
        var unitIds = preview.units().stream().map(Unit::id).collect(Collectors.toSet());
        var testIds = preview.tests().stream().map(Assessment::id).collect(Collectors.toSet());
        var completion = CourseCompletion.measure(unitIds, testIds, doneUnits, doneTests);
        Unit nextUnit = preview.units().stream().filter(unit -> !doneUnits.contains(unit.id())).findFirst().orElse(null);
        Assessment nextTest = preview.tests().stream()
                .filter(test -> test.questions() > 0 && !doneTests.contains(test.id())).findFirst().orElse(null);
        Long expandedUnit = nextUnit != null ? nextUnit.id()
                : preview.units().stream().findFirst().map(Unit::id).orElse(null);
        Map<Long, Progress.TestResult> scores = new java.util.HashMap<>();
        for (Assessment test : preview.tests()) {
            var result = progress.getTestResults() == null ? null : progress.getTestResults().get(test.id().toString());
            var last = progress.getCurrentTest();
            if (result == null && last != null && test.id().equals(last.getTestId())
                    && last.getCurrentScore() != null && test.questions() > 0) {
                result = new Progress.TestResult(last.getCurrentScore(), test.questions());
            }
            if (result != null) scores.put(test.id(), result);
        }
        return new LearningPlan(doneUnits, doneTests, completion.lessons(), completion.tests(), completion.percent(),
                nextUnit, nextTest, expandedUnit, scores);
    }

    private Map<Long, Integer> counts(String collection, String field, List<Long> ids, String skill) {
        if (ids.isEmpty()) return Map.of();
        var filter = new Document(field, new Document("$in", ids));
        if (!skill.isEmpty()) filter.append("skill", skill);
        var aggregate = List.of(new Document("$match", filter),
                new Document("$group", new Document("_id", "$" + field).append("count", new Document("$sum", 1))));
        var counts = new java.util.HashMap<Long, Integer>();
        for (Document row : mongo.getCollection(collection).aggregate(aggregate)) {
            counts.put(row.get("_id", Number.class).longValue(), row.get("count", Number.class).intValue());
        }
        return counts;
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }

    public record Section(String key, String label, int count, String unit) {
        public String icon() {
            return switch (key) {
                case "video" -> "fa-circle-play";
                case "listening" -> "fa-headphones";
                case "reading" -> "fa-file-lines";
                case "flashcards" -> "fa-clone";
                default -> "fa-book-open";
            };
        }
    }
    public record Unit(Long id, int number, String name, String description, List<Section> content, String skills) {
        public Map<String, Section> skillPages() {
            Map<String, Section> pages = new LinkedHashMap<>();
            for (String key : LESSON_SKILLS) {
                pages.put(key, new Section(key, SKILL_LABELS.get(key), 0, ""));
            }
            for (Section section : content) {
                if (pages.containsKey(section.key())) pages.put(section.key(), section);
            }
            return pages;
        }

        public List<String> availableSkills() {
            return content.stream().map(Section::key).filter(LESSON_SKILLS::contains).toList();
        }

    }
    public record Assessment(Long id, String name, int questions) {}
    public record Preview(Course course, List<Unit> units, List<Assessment> tests, int practiceQuestions, List<String> outcomes) {}
    public record LearningPlan(Set<Long> doneUnits, Set<Long> doneTests, int completedUnits, int completedTests,
                               int percent, Unit nextUnit, Assessment nextTest, Long expandedUnit,
                               Map<Long, Progress.TestResult> scores) {}
}
