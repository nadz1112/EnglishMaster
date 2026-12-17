package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.Grammar;
import com.DA.EngMaster.Models.LessonAudio;
import com.DA.EngMaster.Models.LessonQuestion;
import com.DA.EngMaster.Models.Quizz;
import com.DA.EngMaster.Models.Session;
import com.DA.EngMaster.Models.Test;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Models.Vocab;
import com.DA.EngMaster.Repository.MongoCascadeDelete;
import com.DA.EngMaster.Services.CourseCoverStorage;
import com.DA.EngMaster.Services.CloudinaryLessonVideos;
import com.DA.EngMaster.Services.LessonVideoStorage;
import com.DA.EngMaster.Services.CourseResultsService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Controller
@RequestMapping("/MainUI/CourseStudio")
public class CourseStudioController {
    private static final String ROOT = "/MainUI/CourseStudio";
    private static final List<String> ANSWERS = List.of("answerA", "answerB", "answerC", "answerD");

    private final MongoTemplate mongo;
    private final MongoCascadeDelete cascade;
    private final CourseCoverStorage covers;
    private final CourseResultsService results;
    private final LessonVideoStorage videos;
    private final MessageSource messages;

    public CourseStudioController(MongoTemplate mongo, MongoCascadeDelete cascade, CourseCoverStorage covers,
                                  CourseResultsService results, LessonVideoStorage videos, MessageSource messages) {
        this.mongo = mongo;
        this.cascade = cascade;
        this.covers = covers;
        this.results = results;
        this.videos = videos;
        this.messages = messages;
    }

    @GetMapping({"", "/{courseId}"})
    public String show(@PathVariable(required = false) Long courseId,
                       @RequestParam(defaultValue = "overview") String tab,
                       @RequestParam(required = false) Long lessonId,
                       @RequestParam(required = false) Long testId,
                       @RequestParam(required = false) Long editId,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(required = false) String assessment,
                       HttpSession session, Model model) {
        User user = lecturer(session);
        if (user == null) {
            return "redirect:/User/LogIn";
        }
        model.addAttribute("assessment", assessment);
        return render(courseId, tab, lessonId, testId, editId, Math.max(0, page), user, model);
    }

    @PostMapping(value = {"", "/{courseId}"}, params = "tab!=video")
    @Transactional(rollbackFor = IOException.class)
    public String save(@PathVariable(required = false) Long courseId,
                       @RequestParam(defaultValue = "overview") String tab,
                       @RequestParam(required = false) Long lessonId,
                       @RequestParam(required = false) Long testId,
                       @RequestParam(required = false) Long editId,
                       @RequestParam(defaultValue = "save") String action,
                       @RequestParam Map<String, String> form,
                       @RequestParam(required = false) MultipartFile courseImage,
                       @RequestParam(required = false) MultipartFile audioFile,
                       HttpSession session, Model model, RedirectAttributes redirect) throws IOException {
        User user = lecturer(session);
        if (user == null) {
            return "redirect:/User/LogIn";
        }

        Section section = Section.from(tab);
        Course course = ownedCourse(courseId, user);
        Session lesson = section.forLesson() ? owned(Session.class, "courseId", courseId, lessonId) : null;
        Test test = section == Section.QUESTIONS ? owned(Test.class, "courseId", courseId, testId) : null;
        if (section == Section.COURSES || section == Section.RESULTS || section == Section.VIDEO
                || (course == null && section != Section.OVERVIEW)) {
            throw notFound();
        }

        if ("delete".equals(action)) {
            delete(section, course, lesson, test, editId);
            redirect.addFlashAttribute("notice", message("ui.studio.deleted"));
            if (section == Section.OVERVIEW) {
                redirect.addAttribute("tab", "courses");
                return "redirect:" + ROOT;
            }
        } else if ("save".equals(action)) {
            try {
                Map<String, Object> values = validated(section, editId, form);
                if (section == Section.OVERVIEW) {
                    boolean newCourse = course == null;
                    courseId = saveCourse(course, user, values, courseImage);
                    if (newCourse) {
                        section = Section.LESSONS;
                    }
                } else if (section == Section.LISTENING || section == Section.READING) {
                    Update update = new Update();
                    values.forEach(update::set);
                    if (section == Section.LISTENING) {
                        updateLessonAudio(lessonId, audioFile, "true".equals(form.get("removeAudio")), update);
                    }
                    mongo.updateFirst(scoped("courseId", courseId, lessonId), update, Session.class);
                } else {
                    saveItem(section, course, lesson, test, editId, values);
                }
                redirect.addFlashAttribute("notice", message("ui.studio.saved"));
            } catch (InvalidForm | CourseCoverStorage.UploadFailure error) {
                model.addAttribute("formError", error.getMessage());
                model.addAttribute("submitted", form);
                return render(courseId, tab, lessonId, testId, editId, 0, user, model);
            }
        } else {
            throw notFound();
        }

        redirect.addAttribute("tab", section.key());
        if (lessonId != null) {
            redirect.addAttribute("lessonId", lessonId);
        }
        if (testId != null) {
            redirect.addAttribute("testId", testId);
        }
        return "redirect:" + ROOT + "/" + courseId;
    }

    @PostMapping(value = "/{courseId}", params = "tab=video")
    public String saveVideo(@PathVariable Long courseId, @RequestParam Long lessonId,
                            @RequestParam(defaultValue = "save") String action,
                            @RequestParam(defaultValue = "false") boolean removeVideo,
                            @RequestParam(required = false) MultipartFile videoFile,
                            HttpSession session, Model model, RedirectAttributes redirect) {
        User user = lecturer(session);
        if (user == null) return "redirect:/User/LogIn";
        ownedCourse(courseId, user);
        owned(Session.class, "courseId", courseId, lessonId);
        if (!"save".equals(action)) throw notFound();
        try {
            videos.update(courseId, lessonId, videoFile, removeVideo);
        } catch (IllegalArgumentException | CloudinaryLessonVideos.UploadFailure ex) {
            model.addAttribute("formError", ex.getMessage());
            return render(courseId, "video", lessonId, null, null, 0, user, model);
        } catch (IOException ex) {
            model.addAttribute("formError", message("ui.studio.video.read.error"));
            return render(courseId, "video", lessonId, null, null, 0, user, model);
        }
        redirect.addFlashAttribute("notice", message(removeVideo && (videoFile == null || videoFile.isEmpty())
                ? "ui.studio.video.deleted" : "ui.studio.video.saved"));
        redirect.addAttribute("tab", "video");
        redirect.addAttribute("lessonId", lessonId);
        return "redirect:" + ROOT + "/" + courseId;
    }

    private String render(Long courseId, String tab, Long lessonId, Long testId, Long editId,
                          int page, User user, Model model) {
        Section section = Section.from(tab);
        Course course = ownedCourse(courseId, user);
        List<Session> lessons = course == null ? List.of() : list(Session.class, "courseId", courseId, "ordinalNumbers");
        List<Test> tests = course == null ? List.of() : list(Test.class, "courseId", courseId, "testNumber");
        Session lesson = section.forLesson() ? selected(lessons, lessonId, Session::getId) : null;
        Test test = section == Section.QUESTIONS ? selected(tests, testId, Test::getId) : null;
        if (course == null && section != Section.COURSES) {
            section = Section.OVERVIEW;
        }

        List<?> items = switch (section) {
            case LESSONS -> lessons;
            case TESTS -> tests;
            case VOCABULARY, FLASHCARDS -> lesson == null ? List.of() : list(Vocab.class, "sessionId", lesson.getId(), "_id");
            case GRAMMAR -> lesson == null ? List.of() : list(Grammar.class, "sessionId", lesson.getId(), "_id");
            case QUESTIONS -> test == null ? List.of() : list(Quizz.class, "testId", test.getId(), "num");
            case LISTENING_QUESTIONS, READING_QUESTIONS -> lesson == null ? List.of()
                    : mongo.find(Query.query(where("lessonId").is(lesson.getId()).and("skill").is(section.skill()))
                            .with(Sort.by("num", "_id")), LessonQuestion.class);
            default -> List.of();
        };
        Object editor = switch (section) {
            case OVERVIEW -> course;
            case LISTENING, READING -> lesson;
            default -> editId == null ? null : selected(items, editId, CourseStudioController::id);
        };
        Map<String, Object> values = new LinkedHashMap<>();
        for (Field field : section.fields) {
            Object value = editor == null ? field.defaultValue() : property(editor, field.name());
            values.put(field.name(), value == null ? "" : value);
        }
        if (editor instanceof Quizz question) {
            values.put("correctAnswer", ANSWERS.stream()
                    .filter(answer -> Objects.equals(property(question, answer), question.getCorrectAnswer()))
                    .findFirst().map(answer -> answer.substring("answer".length())).orElse(""));
        }

        if (section == Section.COURSES) {
            int size = 12;
            Query query = Query.query(where("creatorId").is(user.getId()))
                    .with(Sort.by(Sort.Direction.DESC, "_id")).skip((long) page * size).limit(size + 1);
            query.fields().include("courseName", "description", "level", "coverUrl");
            List<Course> results = mongo.find(query, Course.class);
            List<Course> courses = results.subList(0, Math.min(size, results.size()));
            model.addAttribute("courses", courses);
            model.addAttribute("enrollmentCounts", this.results.enrollmentCounts(courses.stream().map(Course::getId).toList()));
            model.addAttribute("nextPage", results.size() > size);
            model.addAttribute("page", page);
        }
        if (section == Section.RESULTS) {
            model.addAttribute("results", results.load(courseId, lessons, tests, (String) model.getAttribute("assessment")));
        }
        model.addAttribute("section", section);
        model.addAttribute("sections", List.of(Section.OVERVIEW, Section.LESSONS, Section.VIDEO, Section.LISTENING,
                Section.READING, Section.VOCABULARY, Section.FLASHCARDS,
                Section.GRAMMAR, Section.TESTS, Section.RESULTS));
        model.addAttribute("course", course);
        model.addAttribute("coursePath", course == null ? ROOT : ROOT + "/" + courseId);
        model.addAttribute("lessons", lessons);
        model.addAttribute("tests", tests);
        model.addAttribute("lesson", lesson);
        if (section == Section.LISTENING) {
            model.addAttribute("maxAudioBytes", LessonAudio.MAX_BYTES);
        }
        model.addAttribute("test", test);
        model.addAttribute("editId", editId);
        boolean flashcards = section == Section.FLASHCARDS;
        model.addAttribute("rows", items.stream().map(item -> row(item, flashcards)).toList());
        model.addAttribute("values", model.containsAttribute("submitted") ? model.getAttribute("submitted") : values);
        return "MainUI/CourseStudio";
    }

    private Long saveCourse(Course course, User user, Map<String, Object> values,
                            MultipartFile image) {
        boolean hasImage = image != null && !image.isEmpty();
        CourseCoverStorage.Cover cover = hasImage ? covers.upload(image) : null;
        if (cover != null) {
            covers.deleteOnRollback(cover);
        }
        if (course != null) {
            Update update = new Update();
            values.forEach(update::set);
            if (cover != null) {
                update.set("coverUrl", cover.url()).set("coverPublicId", cover.publicId());
                update.unset("imageAvatar").unset("imageAvatarGridFsId");
                covers.deleteAfterCommit(course.getCoverPublicId());
            }
            mongo.updateFirst(scoped("creatorId", user.getId(), course.getId()), update, Course.class);
            return course.getId();
        }
        course = new Course();
        course.setCreator(user);
        course.setAuthor(user.getUserName());
        course.setDateCreated(new Date());
        apply(course, values);
        if (cover != null) {
            course.setCoverUrl(cover.url());
            course.setCoverPublicId(cover.publicId());
        }
        return mongo.save(course).getId();
    }

    private void updateLessonAudio(Long lessonId, MultipartFile file, boolean remove, Update update) throws IOException {
        if (file != null && !file.isEmpty()) {
            if (file.getSize() > LessonAudio.MAX_BYTES) {
                throw new InvalidForm(message("ui.studio.audio.size"));
            }
            byte[] content = file.getBytes();
            String contentType = audioContentType(content);
            mongo.save(new LessonAudio(lessonId, contentType, content));
            update.set("audioUploaded", true);
        } else if (remove) {
            mongo.remove(Query.query(where("_id").is(lessonId)), LessonAudio.class);
            update.set("audioUploaded", false);
        }
    }

    private String audioContentType(byte[] content) {
        if (content.length >= 12) {
            String header = new String(content, 0, 12, StandardCharsets.ISO_8859_1);
            if (header.startsWith("RIFF") && header.endsWith("WAVE")) {
                return "audio/wav";
            }
            if (header.substring(4, 8).equals("ftyp")) {
                return "audio/mp4";
            }
            if (header.startsWith("OggS")) {
                return "audio/ogg";
            }
            if (header.startsWith("\u001aE\u00df\u00a3")) {
                return "audio/webm";
            }
            if (header.startsWith("ID3") || (content[0] == (byte) 0xff
                    && (content[1] & 0xe0) == 0xe0)) {
                return "audio/mpeg";
            }
        }
        throw new InvalidForm(message("ui.studio.audio.format"));
    }

    private void saveItem(Section section, Course course, Session lesson, Test test, Long editId,
                          Map<String, Object> values) {
        switch (section) {
            case LESSONS -> {
                if (editId == null) {
                    Session item = new Session();
                    item.setCourse(course);
                    apply(item, values);
                    mongo.save(item);
                } else {
                    owned(Session.class, "courseId", course.getId(), editId);
                    Update update = new Update();
                    values.forEach(update::set);
                    mongo.updateFirst(scoped("courseId", course.getId(), editId), update, Session.class);
                }
            }
            case TESTS -> {
                Test item = editId == null ? new Test() : owned(Test.class, "courseId", course.getId(), editId);
                item.setCourse(course);
                apply(item, values);
                mongo.save(item);
            }
            case VOCABULARY, FLASHCARDS -> {
                if (editId == null) {
                    var item = new Vocab();
                    item.setSession(lesson);
                    apply(item, values);
                    if (section == Section.FLASHCARDS) {
                        item.setVocabulary(item.getFlashcardFront());
                        item.setMeaning(item.getFlashcardBack());
                    }
                    mongo.save(item);
                } else {
                    updateVocab(lesson, editId, values);
                }
            }
            case GRAMMAR -> {
                Grammar item = editId == null ? new Grammar() : owned(Grammar.class, "sessionId", lesson.getId(), editId);
                item.setSession(lesson);
                apply(item, values);
                mongo.save(item);
            }
            case QUESTIONS -> {
                Quizz item = editId == null ? new Quizz() : owned(Quizz.class, "testId", test.getId(), editId);
                item.setTest(test);
                apply(item, values);
                mongo.save(item);
            }
            case LISTENING_QUESTIONS, READING_QUESTIONS -> {
                if (editId != null && !mongo.exists(questionScope(lesson, section, editId), LessonQuestion.class)) {
                    throw notFound();
                }
                mongo.save(new LessonQuestion(editId, lesson.getId(), section.skill(),
                        (String) values.get("title"), (Integer) values.get("num"),
                        (String) values.get("answerA"), (String) values.get("answerB"),
                        (String) values.get("answerC"), (String) values.get("answerD"),
                        (String) values.get("correctAnswer"), (String) values.get("explanation"),
                        UUID.randomUUID().toString()));
            }
            default -> throw notFound();
        }
    }

    private void updateVocab(Session lesson, Long editId, Map<String, Object> values) {
        var update = new Update();
        values.forEach(update::set);
        if (mongo.updateFirst(scoped("sessionId", lesson.getId(), editId), update, Vocab.class).getMatchedCount() == 0) {
            throw notFound();
        }
    }

    private void delete(Section section, Course course, Session lesson, Test test, Long editId) {
        if (course == null) {
            throw notFound();
        }
        switch (section) {
            case OVERVIEW -> cascade.course(course.getId());
            case LESSONS -> cascade.session(owned(Session.class, "courseId", course.getId(), editId).getId());
            case TESTS -> cascade.test(owned(Test.class, "courseId", course.getId(), editId).getId());
            case VOCABULARY -> mongo.remove(scoped("sessionId", lesson.getId(), editId), Vocab.class);
            case GRAMMAR -> mongo.remove(scoped("sessionId", lesson.getId(), editId), Grammar.class);
            case QUESTIONS -> mongo.remove(scoped("testId", test.getId(), editId), Quizz.class);
            case LISTENING_QUESTIONS, READING_QUESTIONS ->
                    mongo.remove(questionScope(lesson, section, editId), LessonQuestion.class);
            default -> throw notFound();
        }
    }

    private Map<String, Object> validated(Section section, Long editId, Map<String, String> form) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Field field : section.fields) {
            String value = form.getOrDefault(field.name(), "").strip();
            String label = messages.getMessage("ui.field." + field.name(), null, field.label(),
                    LocaleContextHolder.getLocale());
            if (section.requires(field, editId) && value.isEmpty()) {
                throw new InvalidForm(message("ui.studio.field.required", label));
            }
            if (value.length() > field.maxLength()) {
                throw new InvalidForm(message("ui.studio.field.length", label, field.maxLength()));
            }
            if (!field.options().isEmpty() && !field.options().contains(value)) {
                throw new InvalidForm(message("ui.studio.field.option", label));
            }
            values.put(field.name(), field.kind().equals("number") ? positiveNumber(value) : value);
        }
        if (section == Section.QUESTIONS || section.skill() != null) {
            List<Object> choices = ANSWERS.stream().map(values::get).toList();
            if (choices.stream().distinct().count() != ANSWERS.size()) {
                throw new InvalidForm(message("ui.studio.answers.unique"));
            }
            if (section == Section.QUESTIONS) {
                values.put("correctAnswer", values.get("answer" + values.get("correctAnswer")));
            }
        }
        if (section == Section.LISTENING && !values.get("audioUrl").equals("")) {
            try {
                URI url = URI.create(values.get("audioUrl").toString());
                if (!"https".equalsIgnoreCase(url.getScheme()) || url.getHost() == null || url.getUserInfo() != null) {
                    throw new IllegalArgumentException();
                }
            } catch (IllegalArgumentException ex) {
                throw new InvalidForm(message("ui.studio.audio.url"));
            }
        }
        return values;
    }

    private int positiveNumber(String value) {
        try {
            int number = Integer.parseInt(value);
            if (number >= 1) {
                return number;
            }
        } catch (NumberFormatException ignored) {
            // Show the same validation message for missing and invalid numbers.
        }
        throw new InvalidForm(message("ui.studio.order.positive"));
    }

    private String message(String key, Object... args) {
        return messages.getMessage(key, args, LocaleContextHolder.getLocale());
    }

    private static User lecturer(HttpSession session) {
        if (!(session.getAttribute("User") instanceof User user)) {
            return null;
        }
        if (user.getId() == null || !"lecturer".equals(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return user;
    }

    private <T> T owned(Class<T> type, String parent, Long parentId, Long id) {
        T entity = mongo.findOne(scoped(parent, parentId, id), type);
        if (entity == null) {
            throw notFound();
        }
        return entity;
    }

    private Course ownedCourse(Long courseId, User user) {
        if (courseId == null) {
            return null;
        }
        Query query = scoped("creatorId", user.getId(), courseId);
        query.fields().exclude("imageAvatar", "imageAvatarGridFsId");
        Course course = mongo.findOne(query, Course.class);
        if (course == null) {
            throw notFound();
        }
        return course;
    }

    private static Query scoped(String parent, Long parentId, Long id) {
        if (parentId == null || id == null) {
            throw notFound();
        }
        return Query.query(where(parent).is(parentId).and("_id").is(id));
    }

    private static Query questionScope(Session lesson, Section section, Long id) {
        return scoped("lessonId", lesson.getId(), id).addCriteria(where("skill").is(section.skill()));
    }

    private <T> List<T> list(Class<T> type, String parent, Long parentId, String order) {
        Sort sort = "_id".equals(order) ? Sort.by("_id") : Sort.by(order, "_id");
        return mongo.find(Query.query(where(parent).is(parentId)).with(sort), type);
    }

    private static <T> T selected(List<T> items, Long id, java.util.function.Function<T, Long> identifier) {
        if (id == null) {
            return items.isEmpty() ? null : items.getFirst();
        }
        return items.stream().filter(item -> id.equals(identifier.apply(item))).findFirst()
                .orElseThrow(CourseStudioController::notFound);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    private static void apply(Object bean, Map<String, Object> values) {
        var wrapper = new BeanWrapperImpl(bean);
        values.forEach(wrapper::setPropertyValue);
    }

    private static Object property(Object bean, String name) {
        return new BeanWrapperImpl(bean).getPropertyValue(name);
    }

    private static Long id(Object bean) {
        return (Long) property(bean, "id");
    }

    private static Row row(Object item, boolean flashcards) {
        return switch (item) {
            case Session lesson -> new Row(lesson.getId(), lesson.getSessionName(), lesson.getOrdinalNumbers(), lesson.getDescription());
            case Test test -> new Row(test.getId(), test.getTestName(), test.getTestNumber(), null);
            case Vocab vocab -> flashcards
                    ? new Row(vocab.getId(), vocab.cardFront(), null, vocab.cardBack())
                    : new Row(vocab.getId(), vocab.getVocabulary(), null, vocab.getMeaning());
            case Grammar grammar -> new Row(grammar.getId(), grammar.getGrammarname(), null, grammar.getFormula());
            case Quizz question -> new Row(question.getId(), question.getTitle(), question.getNum(),
                    "Đáp án đúng · " + question.getCorrectAnswer());
            case LessonQuestion question -> new Row(question.id(), question.title(), question.num(),
                    "Đáp án đúng · " + question.correctAnswer());
            default -> throw new IllegalArgumentException("Unsupported studio item");
        };
    }

    public record Row(Long id, String title, Integer number, String detail) {}

    private static final class InvalidForm extends RuntimeException {
        InvalidForm(String message) {
            super(message);
        }
    }

    public record Field(String name, String label, String kind, boolean required, int maxLength,
                        List<String> options) {
        static Field text(String name, String label, boolean required) {
            return new Field(name, label, "text", required, 250, List.of());
        }

        static Field textarea(String name, String label, boolean required, int maxLength) {
            return new Field(name, label, "textarea", required, maxLength, List.of());
        }

        static Field number(String name) {
            return new Field(name, "Số thứ tự", "number", true, 10, List.of());
        }

        static Field select(String name, String label, String... options) {
            return new Field(name, label, "select", true, 40, List.of(options));
        }

        String defaultValue() {
            return options.isEmpty() || "correctAnswer".equals(name) ? "" : options.getFirst();
        }
    }

    public enum Section {
        OVERVIEW("Thông tin khóa học", "fa-graduation-cap", "blue",
                Field.text("courseName", "Tên khóa học", true),
                Field.select("difficulty", "Độ khó", "easy", "medium", "hard"),
                Field.select("level", "Trình độ", "A1", "A2", "B1", "B2", "C1", "C2"),
                Field.textarea("description", "Mô tả khóa học", true, 4000)),
        LESSONS("Bài học", "fa-layer-group", "blue",
                Field.text("sessionName", "Tên bài học", true), Field.number("ordinalNumbers"),
                Field.textarea("description", "Mô tả bài học", true, 4000)),
        VIDEO("Video bài giảng", "fa-circle-play", "green"),
        LISTENING("Nghe", "fa-headphones", "cyan",
                new Field("audioUrl", "Liên kết audio HTTPS", "url", false, 2048, List.of()),
                Field.textarea("transcript", "Bản chép lời", false, 12000)),
        READING("Đọc", "fa-file-lines", "green",
                Field.textarea("passage", "Đoạn văn", false, 16000),
                Field.textarea("readingTranslation", "Bản dịch tiếng Việt", false, 16000),
                Field.textarea("readingPrompt", "Yêu cầu hoặc câu hỏi", false, 4000)),
        VOCABULARY("Từ vựng", "fa-book", "pink",
                Field.text("vocabulary", "Từ vựng", true), Field.text("meaning", "Nghĩa", true),
                Field.text("phonetic", "Phiên âm", false)),
        FLASHCARDS("Flashcards", "fa-clone", "pink",
                Field.text("flashcardFront", "Mặt trước", false),
                Field.textarea("flashcardBack", "Mặt sau", false, 4000),
                Field.textarea("flashcardExample", "Ví dụ", false, 4000)),
        GRAMMAR("Ngữ pháp", "fa-book-open", "purple",
                Field.text("grammarname", "Chủ điểm ngữ pháp", true),
                Field.textarea("formula", "Công thức", true, 4000),
                Field.textarea("example", "Ví dụ", false, 4000),
                Field.textarea("usage", "Cách dùng", false, 4000)),
        TESTS("Bài kiểm tra", "fa-clipboard-check", "amber",
                Field.text("testName", "Tên bài kiểm tra", true), Field.number("testNumber")),
        QUESTIONS("Câu hỏi", "fa-list-check", "amber", questionFields(false)),
        LISTENING_QUESTIONS("Câu hỏi phần nghe", "fa-list-check", "cyan", questionFields(true)),
        READING_QUESTIONS("Câu hỏi phần đọc", "fa-list-check", "green", questionFields(true)),
        COURSES("Khóa học của tôi", "fa-table-cells-large", "blue"),
        RESULTS("Học viên & kết quả", "fa-users", "blue");

        private final String label;
        private final String icon;
        private final String color;
        private final List<Field> fields;

        Section(String label, String icon, String color, Field... fields) {
            this.label = label;
            this.icon = icon;
            this.color = color;
            this.fields = List.of(fields);
        }

        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public String label() { return label; }
        public String icon() { return icon; }
        public String color() { return color; }
        public List<Field> fields() { return fields; }

        public boolean requires(Field field, Long editId) {
            return field.required() || (this == FLASHCARDS && editId == null
                    && ("flashcardFront".equals(field.name()) || "flashcardBack".equals(field.name())));
        }

        public String skill() {
            return switch (this) {
                case LISTENING_QUESTIONS -> "listening";
                case READING_QUESTIONS -> "reading";
                default -> null;
            };
        }

        public boolean forLesson() {
            return this == VIDEO || this == LISTENING || this == READING || this == VOCABULARY || this == FLASHCARDS
                    || this == GRAMMAR || skill() != null;
        }

        public boolean hasList() {
            return this == LESSONS || this == TESTS || this == VOCABULARY || this == GRAMMAR
                    || this == QUESTIONS || this == FLASHCARDS || skill() != null;
        }

        private static Field[] questionFields(boolean includeExplanation) {
            var fields = new java.util.ArrayList<>(List.of(
                    Field.textarea("title", "Nội dung câu hỏi", true, 4000), Field.number("num"),
                    Field.text("answerA", "Đáp án A", true), Field.text("answerB", "Đáp án B", true),
                    Field.text("answerC", "Đáp án C", true), Field.text("answerD", "Đáp án D", true),
                    Field.select("correctAnswer", "Đáp án đúng", "A", "B", "C", "D")
            ));
            if (includeExplanation) {
                fields.add(Field.textarea("explanation", "Giải thích chi tiết đáp án", false, 6000));
            }
            return fields.toArray(Field[]::new);
        }

        static Section from(String key) {
            try {
                return valueOf(key.toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw notFound();
            }
        }
    }
}
