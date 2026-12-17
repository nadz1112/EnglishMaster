import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoException;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import org.bson.Document;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Projections.include;
import static com.mongodb.client.model.Updates.inc;

class ImportToeicSample {
    private static final String SEED_KEY = "toeic-sample-v1";

    public static void main(String[] args) throws Exception {
        var data = Document.parse(Files.readString(Path.of(args[0])));
        var units = data.getList("units", Document.class);
        var tests = data.getList("tests", Document.class);
        for (var unit : units) validateQuestions(rows(unit, "questions"), true);
        for (var test : tests) validateQuestions(rows(test, "questions"), false);
        if ("validate".equals(args[2])) {
            System.out.printf("Verified: %d units, %d tests, %d lesson questions, %d test questions.%n",
                    units.size(), tests.size(), countQuestions(units), countQuestions(tests));
            return;
        }

        String uri = env("MONGODB_URI", "mongodb://localhost:27017/engmaster");
        String database = env("MONGODB_DATABASE", "engmaster");
        var settings = MongoClientSettings.builder().applyConnectionString(new ConnectionString(uri))
                .applyToClusterSettings(cluster -> cluster.serverSelectionTimeout(5, TimeUnit.SECONDS)).build();
        try (var client = MongoClients.create(settings)) {
            var db = client.getDatabase(database);
            var owner = db.getCollection("user").find(and(eq("userName", args[1]), eq("role", "lecturer")))
                    .projection(include("_id", "userName")).first();
            if (owner == null) {
                System.err.printf("No lecturer named '%s' was found in '%s'. No data was written.%n", args[1], database);
                System.exit(2);
                return;
            }
            try (var session = client.startSession()) {
                var result = session.withTransaction(() -> importCourse(db, session, owner, data, units, tests));
                System.out.printf("%s TOEIC course %d in %s for %s.%n", result.created() ? "Created" : "Found existing",
                        result.id(), database, owner.getString("userName"));
                System.out.printf("Course Studio: /MainUI/CourseStudio/%d?tab=lessons%n", result.id());
            }
        } catch (MongoException e) {
            System.err.printf("MongoDB import did not complete (%s, error %d). Check the configured database and replica set.%n",
                    e.getClass().getSimpleName(), e.getCode());
            System.exit(1);
        }
    }

    private static ImportResult importCourse(MongoDatabase db, ClientSession session, Document owner, Document data,
                                             List<Document> units, List<Document> tests) {
        long creatorId = number(owner, "_id");
        var courses = db.getCollection("course");
        var existing = courses.find(session, and(eq("creatorId", creatorId), eq("sampleKey", SEED_KEY))).first();
        if (existing != null) return new ImportResult(number(existing, "_id"), false);

        var course = new Document(data.get("course", Document.class)).append("creatorId", creatorId)
                .append("author", owner.getString("userName")).append("dateCreated", new Date())
                .append("status", false).append("sampleKey", SEED_KEY);
        long courseId = insert(db, session, "course", course);
        for (int index = 0; index < units.size(); index++) {
            var unit = units.get(index);
            String skill = unit.getString("skill");
            var lesson = new Document("courseId", courseId).append("ordinalNumbers", index + 1)
                    .append("sessionName", unit.getString("title")).append("description", unit.getString("description"))
                    .append("status", false).append("audioUploaded", false);
            if ("listening".equals(skill)) lesson.append("transcript", unit.getString("transcript"));
            if ("reading".equals(skill)) lesson.append("passage", unit.getString("passage"));
            long lessonId = insert(db, session, "session", lesson);
            for (var word : rows(unit, "words")) {
                insert(db, session, "vocab", new Document("sessionId", lessonId).append("vocabulary", word.get(0))
                        .append("meaning", word.get(1)).append("flashcardExample", word.get(2)));
            }
            var grammar = unit.getList("grammar", String.class);
            insert(db, session, "grammar", new Document("sessionId", lessonId).append("grammarname", grammar.get(0))
                    .append("formula", grammar.get(1)).append("example", grammar.get(2)).append("usage", grammar.get(3)));
            var questions = rows(unit, "questions");
            for (int q = 0; q < questions.size(); q++) {
                var item = questions.get(q);
                var question = question(item, q + 1, false).append("lessonId", lessonId).append("skill", skill)
                        .append("explanation", item.get(3)).append("revision", UUID.randomUUID().toString());
                insert(db, session, "lesson_question", question);
            }
        }
        for (int index = 0; index < tests.size(); index++) {
            var test = tests.get(index);
            var questions = rows(test, "questions");
            long testId = insert(db, session, "test", new Document("courseId", courseId)
                    .append("testName", test.getString("title")).append("testNumber", index + 1)
                    .append("numberOfQuizz", questions.size()));
            for (int q = 0; q < questions.size(); q++) {
                insert(db, session, "quizz", question(questions.get(q), q + 1, true).append("testId", testId));
            }
        }
        return new ImportResult(courseId, true);
    }

    private static Document question(List<?> input, int num, boolean test) {
        var choices = (List<?>) input.get(1);
        int correct = (Integer) input.get(2);
        String prefix = test ? "Answer" : "answer";
        var question = new Document("title", input.get(0)).append("num", num);
        for (int i = 0; i < 4; i++) question.append(prefix + (char) ('A' + i), choices.get(i));
        return test ? question.append("CorrectAnswer", choices.get(correct))
                : question.append("correctAnswer", String.valueOf((char) ('A' + correct)));
    }

    private static long insert(MongoDatabase db, ClientSession session, String collection, Document record) {
        var sequence = db.getCollection("id_sequence").findOneAndUpdate(session, eq("_id", collection), inc("value", 1L),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER));
        long id = number(sequence, "value");
        db.getCollection(collection).insertOne(session, record.append("_id", id));
        return id;
    }

    private static List<? extends List<?>> rows(Document document, String field) {
        return document.getList(field, Object.class).stream().map(item -> (List<?>) item).toList();
    }

    private static void validateQuestions(List<? extends List<?>> items, boolean explained) {
        if (items.isEmpty()) throw new IllegalArgumentException("An exercise or test has no questions.");
        for (var item : items) {
            if (item.size() != (explained ? 4 : 3) || !(item.get(1) instanceof List<?> choices)
                    || choices.size() != 4 || new HashSet<>(choices).size() != 4
                    || !(item.get(2) instanceof Integer correct) || correct < 0 || correct >= 4) {
                throw new IllegalArgumentException("Invalid question: " + item.get(0));
            }
        }
    }

    private static int countQuestions(List<Document> items) {
        return items.stream().mapToInt(item -> rows(item, "questions").size()).sum();
    }

    private static long number(Document document, String field) {
        return ((Number) document.get(field)).longValue();
    }

    private static String env(String name, String fallback) {
        return Optional.ofNullable(System.getenv(name)).filter(value -> !value.isBlank()).orElse(fallback);
    }

    private record ImportResult(long id, boolean created) {}
}
