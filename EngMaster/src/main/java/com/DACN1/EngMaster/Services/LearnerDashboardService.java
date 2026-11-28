package com.DACN1.EngMaster.Services;

import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class LearnerDashboardService {
    private static final int LIBRARY_PAGE_SIZE = 12;
    private final MongoTemplate mongo;
    private final ExploreCourseService explore;

    public LearnerDashboardService(MongoTemplate mongo, ExploreCourseService explore) {
        this.mongo = mongo;
        this.explore = explore;
    }

    public Overview load(Long userId) {
        if (userId == null) {
            return Overview.empty();
        }
        Map<Long, Enrollment> enrollments = enrollments(userId);
        if (enrollments.isEmpty()) {
            return Overview.empty();
        }

        var courses = find("course", where("_id").in(enrollments.keySet()), "courseName");
        var courseIds = courses.stream().map(course -> id(course, "_id")).toList();
        Map<Long, Set<Long>> lessons = contentIds("session", courseIds);
        Map<Long, Set<Long>> tests = contentIds("test", courseIds);
        List<RecentCourse> recent = new ArrayList<>();
        int completedLessons = 0;
        int completedTests = 0;
        int total = 0;
        for (Document course : courses) {
            Long courseId = id(course, "_id");
            Enrollment entry = enrollments.get(courseId);
            CourseCompletion progress = CourseCompletion.measure(lessons.getOrDefault(courseId, Set.of()),
                    tests.getOrDefault(courseId, Set.of()), entry.lessons, entry.tests);
            completedLessons += progress.lessons();
            completedTests += progress.tests();
            total += progress.totalLessons() + progress.totalTests();
            if (entry.lastActivity != null) {
                String name = course.getString("courseName");
                recent.add(new RecentCourse(courseId, name == null || name.isBlank() ? "Untitled course" : name,
                        progress.percent(), entry.lastActivity));
            }
        }
        List<RecentCourse> latest = recent.stream()
                .sorted(Comparator.comparing(RecentCourse::date).reversed().thenComparing(RecentCourse::id))
                .limit(12).toList();
        Integer percent = total == 0 ? null : (int) (100L * (completedLessons + completedTests) / total);
        return new Overview(courses.size(), completedLessons, completedTests, percent, latest);
    }

    public Library library(Long userId, LibraryFilters filters) {
        Map<Long, Enrollment> enrollments = enrollments(userId);
        if (enrollments.isEmpty()) return new Library(List.of(), List.of(), List.of(), 0, 0, 0, 0, 0);

        var courses = find("course", where("_id").in(enrollments.keySet()),
                "courseName", "author", "creatorId", "description", "level", "coverUrl");
        var courseIds = courses.stream().map(course -> id(course, "_id")).toList();
        var instructors = explore.instructorNames(courses);
        var saved = explore.savedIds(userId);
        var lessons = orderedContent("session", courseIds, "ordinalNumbers", "sessionName");
        var tests = orderedContent("test", courseIds, "testNumber", "testName");
        List<LearningCourse> cards = new ArrayList<>();
        for (Document course : courses) {
            Long courseId = id(course, "_id");
            Enrollment enrollment = enrollments.get(courseId);
            var units = lessons.getOrDefault(courseId, Map.of());
            var assessments = tests.getOrDefault(courseId, Map.of());
            var progress = CourseCompletion.measure(units.keySet(), assessments.keySet(), enrollment.lessons, enrollment.tests);
            var nextUnit = units.keySet().stream().filter(unit -> !enrollment.lessons.contains(unit)).findFirst().orElse(null);
            String next = nextUnit == null
                    ? assessments.entrySet().stream().filter(item -> !enrollment.tests.contains(item.getKey()))
                            .map(Map.Entry::getValue).findFirst().orElse("")
                    : units.get(nextUnit);
            String status = progress.percent() == 100 ? "completed"
                    : progress.lessons() + progress.tests() > 0 ? "in-progress" : "not-started";
            cards.add(new LearningCourse(courseId, display(course, "courseName", "Untitled course"),
                    ExploreCourseService.author(course, instructors), display(course, "description", ""),
                    display(course, "level", ""), ExploreCourseService.coverUrl(course),
                    progress.totalLessons(), progress.totalTests(), progress.percent(), status, nextUnit, next,
                    enrollment.lastActivity, saved.contains(courseId)));
        }
        Comparator<LearningCourse> recent = Comparator.comparing(LearningCourse::lastActivity,
                Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(LearningCourse::id);
        cards.sort(recent);
        List<LearningCourse> activity = cards.stream().filter(course -> course.lastActivity() != null).limit(8).toList();
        List<String> levels = cards.stream().map(LearningCourse::level).filter(level -> !level.isBlank())
                .map(level -> level.toUpperCase(Locale.ROOT)).distinct().sorted().toList();
        int completed = (int) cards.stream().filter(course -> course.status().equals("completed")).count();
        int inProgress = (int) cards.stream().filter(course -> course.status().equals("in-progress")).count();
        List<LearningCourse> matched = cards.stream().filter(course -> filters.matches(course)).sorted(switch (filters.sort()) {
            case "progress" -> Comparator.comparingInt(LearningCourse::percent).reversed().thenComparing(recent);
            case "title" -> Comparator.comparing(LearningCourse::name, String.CASE_INSENSITIVE_ORDER).thenComparing(recent);
            default -> recent;
        }).toList();
        int pages = Math.ceilDiv(matched.size(), LIBRARY_PAGE_SIZE);
        int page = Math.min(filters.page(), Math.max(0, pages - 1));
        int start = page * LIBRARY_PAGE_SIZE;
        return new Library(matched.subList(start, Math.min(start + LIBRARY_PAGE_SIZE, matched.size())),
                levels, activity, cards.size(), inProgress, completed, page, pages);
    }

    private Map<Long, Enrollment> enrollments(Long userId) {
        Map<Long, Enrollment> enrollments = new HashMap<>();
        for (Document progress : find("progress", where("userId").is(userId),
                "courseId", "completedSessionIds", "completedTestIds", "dateStarted", "lastAccessed")) {
            Long courseId = id(progress, "courseId");
            if (courseId != null) enrollments.computeIfAbsent(courseId, ignored -> new Enrollment()).merge(progress);
        }
        return enrollments;
    }

    private Map<Long, Map<Long, String>> orderedContent(String collection, List<Long> courseIds, String order, String title) {
        if (courseIds.isEmpty()) return Map.of();
        var query = Query.query(where("courseId").in(courseIds)).with(Sort.by(order, "_id"));
        query.fields().include("courseId", title);
        Map<Long, Map<Long, String>> grouped = new HashMap<>();
        for (Document item : mongo.find(query, Document.class, collection)) {
            grouped.computeIfAbsent(id(item, "courseId"), ignored -> new java.util.LinkedHashMap<>())
                    .put(id(item, "_id"), display(item, title, collection.equals("session") ? "Unit" : "Test"));
        }
        return grouped;
    }

    private static String display(Document item, String key, String fallback) {
        String value = item.getString(key);
        return value == null || value.isBlank() ? fallback : value.strip();
    }

    private Map<Long, Set<Long>> contentIds(String collection, List<Long> courseIds) {
        Map<Long, Set<Long>> items = new HashMap<>();
        if (!courseIds.isEmpty()) {
            for (Document item : find(collection, where("courseId").in(courseIds), "courseId")) {
                items.computeIfAbsent(id(item, "courseId"), ignored -> new HashSet<>()).add(id(item, "_id"));
            }
        }
        return items;
    }

    private List<Document> find(String collection, Criteria criteria, String... fields) {
        var query = Query.query(criteria);
        query.fields().include(fields);
        return mongo.find(query, Document.class, collection);
    }

    private static Long id(Document document, String key) {
        Number value = document.get(key, Number.class);
        return value == null ? null : value.longValue();
    }

    private static class Enrollment {
        private final Set<Long> lessons = new HashSet<>();
        private final Set<Long> tests = new HashSet<>();
        private Date lastActivity;

        private void merge(Document progress) {
            addIds(lessons, progress, "completedSessionIds");
            addIds(tests, progress, "completedTestIds");
            Date date = progress.getDate("lastAccessed");
            if (date == null) {
                date = progress.getDate("dateStarted");
            }
            if (date != null && (lastActivity == null || date.after(lastActivity))) {
                lastActivity = date;
            }
        }

        private static void addIds(Set<Long> target, Document document, String field) {
            for (Number value : document.getList(field, Number.class, List.of())) {
                if (value != null) {
                    target.add(value.longValue());
                }
            }
        }
    }

    public record RecentCourse(Long id, String name, int percent, Date date) {}
    public record LearningCourse(Long id, String name, String author, String description, String level, String coverUrl,
                                 int units, int tests, int percent, String status, Long nextUnit, String next,
                                 Date lastActivity, boolean saved) {}
    public record Library(List<LearningCourse> courses, List<String> levels, List<LearningCourse> activity,
                          int total, int inProgress, int completed, int page, int pages) {
        public int notStarted() {
            return total - inProgress - completed;
        }
    }
    public record LibraryFilters(String q, String level, String status, String sort, Integer page) {
        public LibraryFilters {
            q = clean(q, 120);
            level = clean(level, 20);
            status = clean(status, 15);
            sort = clean(sort, 15);
            page = page == null ? 0 : Math.max(0, page);
        }

        private boolean matches(LearningCourse course) {
            String keywords = String.join(" ", course.name(), course.author(), course.description());
            return (level.isEmpty() || level.equalsIgnoreCase(course.level()))
                    && (status.isEmpty() || status.equals(course.status()))
                    && keywords.toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT));
        }

        private static String clean(String input, int max) {
            String value = input == null ? "" : input.strip();
            return value.substring(0, Math.min(value.length(), max));
        }
    }
    public record Overview(int courseCount, int completedLessons, int completedTests, Integer completionRate,
                           List<RecentCourse> recent) {
        public static Overview empty() {
            return new Overview(0, 0, 0, null, List.of());
        }
    }
}
