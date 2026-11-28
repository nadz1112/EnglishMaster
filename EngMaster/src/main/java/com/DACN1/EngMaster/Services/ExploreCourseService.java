package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.User;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class ExploreCourseService {
    private static final int PAGE_SIZE = 12;
    private static final List<String> LEVELS = List.of("A1", "A2", "B1", "B2", "C1", "C2");
    private static final List<String> DIFFICULTIES = List.of("easy", "medium", "hard");
    private final MongoTemplate mongo;

    public ExploreCourseService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public Catalog load(Long userId, Filters filters) {
        Set<Long> saved = savedIds(userId);
        var query = new Query();
        query.fields().include("courseName", "author", "creatorId", "dateCreated", "description", "level", "difficulty", "coverUrl");
        var courses = mongo.find(query, Document.class, "course");
        Map<Long, String> instructors = instructorNames(courses);
        List<Document> visible = courses.stream().filter(course -> !filters.saved() || saved.contains(id(course, "_id"))).toList();
        List<String> authors = visible.stream().map(course -> author(course, instructors)).distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER).toList();

        var matched = visible.stream().filter(course -> matches(course, author(course, instructors), filters)).toList();
        var ids = matched.stream().map(course -> id(course, "_id")).toList();
        Map<Long, Integer> lessons = counts("session", ids, false);
        Map<Long, Integer> enrollments = counts("progress", ids, true);
        List<CourseCard> cards = new ArrayList<>();
        for (Document course : matched) {
            Long courseId = id(course, "_id");
            int lessonCount = lessons.getOrDefault(courseId, 0);
            if ("short".equals(filters.lessons()) && lessonCount > 5
                    || "extended".equals(filters.lessons()) && lessonCount < 6) {
                continue;
            }
            cards.add(new CourseCard(courseId, display(course, "courseName", "Untitled course"),
                    author(course, instructors), display(course, "description", ""), display(course, "level", ""),
                    display(course, "difficulty", ""), coverUrl(course), course.getDate("dateCreated"),
                    lessonCount, enrollments.getOrDefault(courseId, 0), saved.contains(courseId)));
        }
        Comparator<CourseCard> newest = Comparator.comparing(CourseCard::created,
                Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(CourseCard::id, Comparator.reverseOrder());
        Comparator<CourseCard> popular = Comparator.comparingInt(CourseCard::enrollments).reversed().thenComparing(newest);
        CourseCard featured = filters.saved() ? null : cards.stream().min(popular).orElse(null);
        cards.sort(switch (filters.sort()) {
            case "newest" -> newest;
            case "title" -> Comparator.comparing(CourseCard::name, String.CASE_INSENSITIVE_ORDER).thenComparing(newest);
            default -> popular;
        });
        int pages = Math.ceilDiv(cards.size(), PAGE_SIZE);
        int page = Math.min(filters.page(), Math.max(0, pages - 1));
        int start = page * PAGE_SIZE;
        return new Catalog(cards.subList(start, Math.min(start + PAGE_SIZE, cards.size())), featured,
                authors, LEVELS, DIFFICULTIES, page, pages, cards.size());
    }

    public boolean setSaved(Long userId, Long courseId, boolean save) {
        if (save && !mongo.exists(Query.query(where("_id").is(courseId)), Course.class)) {
            return false;
        }
        Update update = new Update();
        if (save) {
            update.addToSet("savedCourseIds", courseId);
        } else {
            update.pull("savedCourseIds", courseId);
        }
        return mongo.updateFirst(Query.query(where("_id").is(userId)), update, User.class).getMatchedCount() > 0;
    }

    public boolean isSaved(Long userId, Long courseId) {
        return savedIds(userId).contains(courseId);
    }

    Set<Long> savedIds(Long userId) {
        Query query = Query.query(where("_id").is(userId));
        query.fields().include("savedCourseIds");
        Document user = mongo.findOne(query, Document.class, "user");
        if (user == null) {
            return Set.of();
        }
        return user.getList("savedCourseIds", Number.class, List.of()).stream().filter(Objects::nonNull)
                .map(Number::longValue).collect(Collectors.toSet());
    }

    Map<Long, String> instructorNames(List<Document> courses) {
        var ids = courses.stream().filter(course -> display(course, "author", "").isEmpty())
                .map(course -> id(course, "creatorId")).filter(Objects::nonNull).distinct().toList();
        var names = new HashMap<Long, String>();
        if (!ids.isEmpty()) {
            Query query = Query.query(where("_id").in(ids));
            query.fields().include("userName");
            for (Document user : mongo.find(query, Document.class, "user")) {
                names.put(id(user, "_id"), display(user, "userName", "MasterEnglish"));
            }
        }
        return names;
    }

    static String author(Document course, Map<Long, String> instructors) {
        return display(course, "author", instructors.getOrDefault(id(course, "creatorId"), "MasterEnglish"));
    }

    private Map<Long, Integer> counts(String collection, List<Long> ids, boolean distinctUsers) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        var criteria = new Document("courseId", new Document("$in", ids));
        var pipeline = new ArrayList<Document>();
        if (distinctUsers) {
            criteria.append("userId", new Document("$ne", null));
        }
        pipeline.add(new Document("$match", criteria));
        if (distinctUsers) {
            pipeline.add(new Document("$group", new Document("_id", new Document("course", "$courseId").append("user", "$userId"))));
        }
        pipeline.add(new Document("$group", new Document("_id", distinctUsers ? "$_id.course" : "$courseId").append("count", new Document("$sum", 1))));
        Map<Long, Integer> counts = new HashMap<>();
        for (Document row : mongo.getCollection(collection).aggregate(pipeline)) {
            counts.put(id(row, "_id"), row.get("count", Number.class).intValue());
        }
        return counts;
    }

    private static boolean matches(Document course, String author, Filters filters) {
        if (!filters.level().isEmpty() && !filters.level().equalsIgnoreCase(display(course, "level", ""))
                || !filters.difficulty().isEmpty() && !filters.difficulty().equalsIgnoreCase(display(course, "difficulty", ""))
                || !filters.lecturer().isEmpty() && !filters.lecturer().equals(author)) {
            return false;
        }
        String text = String.join(" ", display(course, "courseName", ""), author, display(course, "description", ""));
        return text.toLowerCase(Locale.ROOT).contains(filters.q().toLowerCase(Locale.ROOT));
    }

    private static Long id(Document document, String key) {
        Number value = document.get(key, Number.class);
        return value == null ? null : value.longValue();
    }

    private static String display(Document doc, String key, String fallback) {
        String value = doc.getString(key);
        return value == null || value.isBlank() ? fallback : value.strip();
    }

    static String coverUrl(Document course) {
        String url = display(course, "coverUrl", "");
        return url.startsWith("https://") ? url : null;
    }

    public record Filters(String q, String level, String difficulty, String lessons, String lecturer, String sort,
                          Boolean saved, Integer page) {
        public Filters {
            q = clean(q, 120);
            level = clean(level, 12).toUpperCase(Locale.ROOT);
            difficulty = clean(difficulty, 12);
            lessons = clean(lessons, 12);
            lecturer = clean(lecturer, 150);
            sort = clean(sort, 12);
            sort = sort.equals("newest") || sort.equals("title") ? sort : "popular";
            saved = Boolean.TRUE.equals(saved);
            page = page == null ? 0 : Math.max(0, page);
        }

        private static String clean(String text, int limit) {
            String value = text == null ? "" : text.strip();
            return value.substring(0, Math.min(limit, value.length()));
        }
    }

    public record CourseCard(Long id, String name, String author, String description, String level, String difficulty,
                             String coverUrl, Date created, int lessons, int enrollments, boolean saved) {}
    public record Catalog(List<CourseCard> courses, CourseCard featured, List<String> authors, List<String> levels,
                          List<String> difficulties, int page, int pages, int total) {}
}
