package com.DA.EngMaster.Services;

import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class TeacherDashboardService {
    private final MongoTemplate mongo;

    public TeacherDashboardService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public Overview load(Long lecturerId, boolean thisMonth) {
        List<Document> courses = find("course", where("creatorId").is(lecturerId), "courseName", "dateCreated");
        List<Long> courseIds = courses.stream().map(course -> id(course, "_id")).toList();
        if (courseIds.isEmpty()) {
            return new Overview(0, 0, 0, null, List.of(), List.of(), List.of());
        }

        ZoneId zone = ZoneId.systemDefault();
        LocalDate firstOfMonth = LocalDate.now(zone).withDayOfMonth(1);
        Date monthStart = Date.from(firstOfMonth.atStartOfDay(zone).toInstant());
        Date nextMonthStart = Date.from(firstOfMonth.plusMonths(1).atStartOfDay(zone).toInstant());
        List<Document> lessons = find("session", where("courseId").in(courseIds), "courseId");
        List<Document> tests = find("test", where("courseId").in(courseIds), "courseId");
        Map<Long, Set<Long>> lessonIds = byCourse(lessons);
        Map<Long, Set<Long>> testIds = byCourse(tests);
        List<Document> enrollments = find("progress", where("courseId").in(courseIds),
                "courseId", "userId", "dateStarted", "dateCompleted", "completedSessionIds", "completedTestIds");
        Set<Long> studentIds = new HashSet<>();
        for (Document enrollment : enrollments) {
            Long studentId = id(enrollment, "userId");
            if (studentId != null) {
                studentIds.add(studentId);
            }
        }
        Map<Long, String> students = new HashMap<>();
        if (!studentIds.isEmpty()) {
            for (Document student : find("user", where("_id").in(studentIds), "userName")) {
                students.put(id(student, "_id"), label(student, "userName", "Student"));
            }
        }

        Map<Long, String> courseNames = new HashMap<>();
        Set<Long> coursesInPeriod = new HashSet<>();
        List<Activity> activity = new ArrayList<>();
        for (Document course : courses) {
            Long courseId = id(course, "_id");
            String name = label(course, "courseName", "Untitled course");
            Date created = course.getDate("dateCreated");
            courseNames.put(courseId, name);
            if (inPeriod(created, thisMonth, monthStart, nextMonthStart)) {
                coursesInPeriod.add(courseId);
            }
            if (created != null) {
                activity.add(new Activity(name, null, created));
            }
        }

        Map<Enrollment, Progress> progress = new HashMap<>();
        Set<Enrollment> inPeriod = new HashSet<>();
        for (Document enrollment : enrollments) {
            Long studentId = id(enrollment, "userId");
            if (!students.containsKey(studentId)) {
                continue;
            }
            Long courseId = id(enrollment, "courseId");
            Date started = enrollment.getDate("dateStarted");
            if (started != null) {
                activity.add(new Activity(courseNames.get(courseId), students.get(studentId), started));
            }
            var key = new Enrollment(studentId, courseId);
            progress.computeIfAbsent(key, ignored -> new Progress()).merge(enrollment);
            if (inPeriod(started, thisMonth, monthStart, nextMonthStart)) {
                inPeriod.add(key);
            }
        }

        Map<Long, List<StudentCourse>> studentCourses = new HashMap<>();
        Map<Long, CourseTotals> courseTotals = new HashMap<>();
        int eligible = 0;
        int completed = 0;
        for (var entry : progress.entrySet()) {
            Enrollment key = entry.getKey();
            Progress record = entry.getValue();
            CourseCompletion completion = CourseCompletion.measure(lessonIds.getOrDefault(key.courseId(), Set.of()),
                    testIds.getOrDefault(key.courseId(), Set.of()), record.lessons, record.tests);
            studentCourses.computeIfAbsent(key.studentId(), ignored -> new ArrayList<>())
                    .add(new StudentCourse(key.courseId(), courseNames.get(key.courseId()), completion.lessons(),
                            completion.totalLessons(), completion.tests(), completion.totalTests(), completion.percent()));
            if (!inPeriod.contains(key)) {
                continue;
            }
            boolean finished = record.markedComplete || completion.percent() == 100;
            courseTotals.computeIfAbsent(key.courseId(), ignored -> new CourseTotals())
                    .add(finished, completion.percent());
            if (record.markedComplete || completion.totalLessons() + completion.totalTests() > 0) {
                eligible++;
                if (finished) completed++;
            }
        }
        List<Student> roster = studentCourses.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new Student(students.get(entry.getKey()), entry.getValue().stream()
                        .sorted(Comparator.comparing(StudentCourse::name, String.CASE_INSENSITIVE_ORDER)
                                .thenComparing(StudentCourse::id))
                        .toList()))
                .sorted(Comparator.comparing(Student::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
        List<Activity> recent = activity.stream().sorted(Comparator.comparing(Activity::date).reversed())
                .distinct().limit(12).toList();
        long lessonCount = lessons.stream().filter(lesson -> coursesInPeriod.contains(id(lesson, "courseId"))).count();
        Integer rate = eligible == 0 ? null : (int) Math.round(100.0 * completed / eligible);
        long studentCount = inPeriod.stream().map(Enrollment::studentId).distinct().count();
        List<CourseStatistics> statistics = courseNames.entrySet().stream()
                .map(course -> {
                    Long id = course.getKey();
                    CourseTotals totals = courseTotals.get(id);
                    return totals == null
                            ? new CourseStatistics(id, course.getValue(), 0, 0, null)
                            : totals.statistics(id, course.getValue());
                })
                .sorted(Comparator.comparing(CourseStatistics::enrollments).reversed()
                        .thenComparing(CourseStatistics::name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(CourseStatistics::id))
                .toList();
        return new Overview(coursesInPeriod.size(), studentCount, lessonCount, rate, roster, recent, statistics);
    }

    private List<Document> find(String collection, Criteria criteria, String... fields) {
        Query query = Query.query(criteria);
        query.fields().include(fields);
        return mongo.find(query, Document.class, collection);
    }

    private static boolean inPeriod(Date date, boolean thisMonth, Date monthStart, Date nextMonthStart) {
        return !thisMonth || (date != null && !date.before(monthStart) && date.before(nextMonthStart));
    }

    private static Long id(Document document, String key) {
        Number value = document.get(key, Number.class);
        return value == null ? null : value.longValue();
    }

    private static String label(Document document, String field, String fallback) {
        String value = document.getString(field);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static Map<Long, Set<Long>> byCourse(List<Document> rows) {
        Map<Long, Set<Long>> result = new HashMap<>();
        for (Document row : rows) {
            result.computeIfAbsent(id(row, "courseId"), ignored -> new HashSet<>()).add(id(row, "_id"));
        }
        return result;
    }

    private static final class Progress {
        private final Set<Long> lessons = new HashSet<>();
        private final Set<Long> tests = new HashSet<>();
        private boolean markedComplete;

        void merge(Document enrollment) {
            addIds(enrollment, "completedSessionIds", lessons);
            addIds(enrollment, "completedTestIds", tests);
            markedComplete |= enrollment.getDate("dateCompleted") != null;
        }

        private static void addIds(Document enrollment, String field, Set<Long> target) {
            for (Number value : enrollment.getList(field, Number.class, List.of())) {
                if (value != null) {
                    target.add(value.longValue());
                }
            }
        }
    }

    private static final class CourseTotals {
        private int enrollments;
        private int completed;
        private long totalProgress;

        void add(boolean finished, int percent) {
            enrollments++;
            if (finished) {
                completed++;
            }
            totalProgress += finished ? 100 : percent;
        }

        CourseStatistics statistics(Long id, String name) {
            int average = (int) Math.round((double) totalProgress / enrollments);
            return new CourseStatistics(id, name, enrollments, completed, average);
        }
    }

    public record Student(String name, List<StudentCourse> courses) {
        public int courseCount() {
            return courses.size();
        }
    }
    public record StudentCourse(Long id, String name, int lessons, int totalLessons, int tests, int totalTests, int percent) {}
    public record Activity(String courseName, String studentName, Date date) {}
    public record CourseStatistics(Long id, String name, int enrollments, int completed, Integer averageProgress) {}
    public record Overview(long courseCount, long studentCount, long lessonCount, Integer completionRate,
                           List<Student> students, List<Activity> activity, List<CourseStatistics> courseStatistics) {}
    private record Enrollment(Long studentId, Long courseId) {}
}
