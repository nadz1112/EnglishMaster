package com.DA.EngMaster;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.CurrentTestDetails;
import com.DA.EngMaster.Models.LessonAudio;
import com.DA.EngMaster.Models.LessonQuestion;
import com.DA.EngMaster.Models.LessonScore;
import com.DA.EngMaster.Models.LessonVideo;
import com.DA.EngMaster.Models.Quizz;
import com.DA.EngMaster.Models.Progress;
import com.DA.EngMaster.Models.Session;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Repository.CourseRepository;
import com.DA.EngMaster.Repository.MongoCascadeDelete;
import com.DA.EngMaster.Repository.ProgressRepository;
import com.DA.EngMaster.Repository.SessionRepository;
import com.DA.EngMaster.Repository.UserRepository;
import com.DA.EngMaster.Services.TeacherDashboardService;
import com.DA.EngMaster.Services.CloudinaryLessonVideos;
import com.DA.EngMaster.Services.CourseCoverStorage;
import com.DA.EngMaster.Services.CourseResultsService;
import com.DA.EngMaster.Services.LearnerDashboardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.bson.Document;
import com.mongodb.client.gridfs.GridFSBuckets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Date;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayInputStream;
import java.io.OutputStream;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.TEXT_HTML;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "ENGMASTER_MONGO_TEST_URI", matches = ".+")
class MongoPersistenceTests {
    private static final String DATABASE = "engmaster_t_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    private static HttpServer aiStub;

    @DynamicPropertySource
    static void mongoProperties(DynamicPropertyRegistry registry) throws IOException {
        registry.add("spring.data.mongodb.uri", () -> System.getenv("ENGMASTER_MONGO_TEST_URI"));
        registry.add("spring.data.mongodb.database", () -> DATABASE);
        aiStub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        aiStub.createContext("/api/detect", exchange -> {
            String request = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            boolean valid = exchange.getRequestMethod().equals("POST") && request.contains("image");
            String body = valid
                    ? """
                      {"success":true,"vocabulary":[{"word":"Chair","meaning_vi":"ghế"}],
                       "detections":[{"word":"Chair"}],"grouped_by_topic":[{"items":[{"word":"Chair"}]}]}
                      """
                    : "{\"success\":false}";
            byte[] response = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(valid ? 200 : 400, response.length);
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        aiStub.start();
        registry.add("ai.service.url", () -> "http://127.0.0.1:" + aiStub.getAddress().getPort());
    }

    @AfterAll
    static void stopAiStub() {
        if (aiStub != null) aiStub.stop(0);
    }

    @Autowired private MongoTemplate mongo;
    @Autowired private UserRepository users;
    @Autowired private CourseRepository courses;
    @Autowired private SessionRepository sessions;
    @Autowired private ProgressRepository progressRepository;
    @Autowired private MongoCascadeDelete cascadeDelete;
    @Autowired private TeacherDashboardService dashboard;
    @Autowired private LearnerDashboardService learners;
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @MockBean private CourseCoverStorage covers;
    @MockBean private CloudinaryLessonVideos cloudinaryVideos;

    @Test
    void learnerCanDetectAnObjectAndReviewItInTheirOwnNotebook() throws Exception {
        try {
            var learner = new User();
            learner.setUserName("object-learner");
            learner.setRole("learner");
            users.save(learner);
            var other = new User();
            other.setUserName("other-learner");
            other.setRole("learner");
            users.save(other);

            mvc.perform(get("/MainUI").sessionAttr("User", learner)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("/MainUI/ImageDetection")))
                    .andExpect(content().string(containsString("/MainUI/Notebook")));
            mvc.perform(get("/MainUI/ImageDetection").sessionAttr("User", learner)).andExpect(status().isOk());
            mvc.perform(get("/MainUI/Notebook").sessionAttr("User", learner)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("/MainUI/Notebook/Flashcards")));
            String detect = "/MainUI/api/detect";
            String notebook = "/MainUI/api/notebook";
            String photo = "{\"image\":\"fixture-image\",\"mode\":\"world\"}";
            mvc.perform(post(detect).sessionAttr("User", learner).contentType(APPLICATION_JSON).content(photo))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.vocabulary[0].saved").value(false));
            var saved = mvc.perform(post(notebook).sessionAttr("User", learner).contentType(APPLICATION_JSON)
                            .content("{\"word\":\"CHAIR\",\"meaning_vi\":\"ghế\",\"topic\":\"classroom\"}"))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
            long id = json.readTree(saved).path("item").path("id").asLong();
            assertThat(id).isPositive();
            mvc.perform(post(detect).sessionAttr("User", learner).contentType(APPLICATION_JSON).content(photo))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.notebookCount").value(1))
                    .andExpect(jsonPath("$.detections[0].saved").value(true))
                    .andExpect(jsonPath("$.grouped_by_topic[0].items[0].saved").value(true));
            mvc.perform(patch(notebook + "/" + id + "/toggle").sessionAttr("User", other)).andExpect(status().isNotFound());
            mvc.perform(patch(notebook + "/" + id + "/toggle").sessionAttr("User", learner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.item.mastered").value(true));
            for (boolean mastered : List.of(false, false, true, true)) {
                mvc.perform(patch(notebook + "/" + id + "/toggle").sessionAttr("User", learner)
                                .contentType(APPLICATION_JSON).content("{\"mastered\":" + mastered + "}"))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.item.mastered").value(mastered));
            }
            mvc.perform(post(notebook).sessionAttr("User", learner).contentType(APPLICATION_JSON)
                            .content("{\"word\":\"chair\",\"meaning_vi\":\"ghế\",\"topic\":\"classroom\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.item.mastered").value(true));
            mvc.perform(get("/MainUI/Notebook/Flashcards").param("status", "mastered").sessionAttr("User", learner))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("chair")))
                    .andExpect(content().string(containsString("data-card-edit")));

            String flashcards = notebook + "/flashcards";
            String edit = """
                    {"word":"armchair","meaningVi":"ghế bành","ipa":"/ˈɑːmtʃeər/","exampleEn":"Sit in the armchair."}
                    """;
            mvc.perform(put(flashcards + "/" + id).sessionAttr("User", other)
                            .contentType(APPLICATION_JSON).content(edit))
                    .andExpect(status().isNotFound());
            mvc.perform(put(flashcards + "/" + id).sessionAttr("User", learner)
                            .contentType(APPLICATION_JSON).content(edit))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(Long.toString(id)));
            mvc.perform(get(notebook).sessionAttr("User", learner))
                    .andExpect(jsonPath("$.items[0].word").value("armchair"))
                    .andExpect(jsonPath("$.items[0].topic").value("classroom"))
                    .andExpect(jsonPath("$.items[0].mastered").value(true));

            String newCard = "{\"word\":\" Desk \",\"meaningVi\":\"bàn làm việc\"}";
            mvc.perform(post(flashcards).contentType(APPLICATION_JSON).content(newCard))
                    .andExpect(status().isUnauthorized());
            var created = mvc.perform(post(flashcards).sessionAttr("User", learner)
                            .contentType(APPLICATION_JSON).content(newCard))
                    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsByteArray();
            var createdId = json.readTree(created).path("id").asText();
            assertThat(createdId).isNotEqualTo(Long.toString(id)).isNotBlank();
            mvc.perform(delete(notebook + "/" + createdId).sessionAttr("User", learner)).andExpect(status().isOk());
            mvc.perform(delete(notebook + "/" + id).sessionAttr("User", other)).andExpect(status().isNotFound());
            mvc.perform(delete(notebook + "/" + id).sessionAttr("User", learner)).andExpect(status().isOk());
            mvc.perform(get(notebook).sessionAttr("User", learner)).andExpect(jsonPath("$.total").value(0));
        } finally {
            mongo.getDb().drop();
        }
    }

    @Test
    void notebookBatchReportsPartialWritesAndCanRetryFailedWords() throws Exception {
        try {
            var learner = new User();
            learner.setUserName("batch-learner");
            learner.setRole("learner");
            users.save(learner);
            String notebook = "/MainUI/api/notebook";

            mvc.perform(post(notebook).sessionAttr("User", learner).contentType(APPLICATION_JSON)
                            .content("{\"word\":\"book\"}"))
                    .andExpect(status().isOk());
            mongo.getDb().runCommand(new Document("collMod", "personal_vocab")
                    .append("validator", new Document("word", new Document("$ne", "chair"))));

            mvc.perform(post(notebook).sessionAttr("User", learner).contentType(APPLICATION_JSON)
                            .content("""
                                    {"items":[{"word":"desk"},{"word":"chair"},{"word":"pen"}]}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.savedCount").value(2))
                    .andExpect(jsonPath("$.failedCount").value(1))
                    .andExpect(jsonPath("$.items[0].word").value("desk"))
                    .andExpect(jsonPath("$.items[1].word").value("pen"));
            mvc.perform(get(notebook).sessionAttr("User", learner)).andExpect(jsonPath("$.total").value(3));

            mongo.getDb().runCommand(new Document("collMod", "personal_vocab").append("validator", new Document()));
            mvc.perform(post(notebook).sessionAttr("User", learner).contentType(APPLICATION_JSON)
                            .content("{\"items\":[{\"word\":\"chair\"}]}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.failedCount").value(0))
                    .andExpect(jsonPath("$.items[0].word").value("chair"));
            mvc.perform(get(notebook).sessionAttr("User", learner)).andExpect(jsonPath("$.total").value(4));
        } finally {
            mongo.getDb().drop();
        }
    }

    @Test
    void locksLearnersAndLecturersAndRevokesTheirExistingSessions() throws Exception {
        try {
            var admin = new User();
            admin.setUserName("account-admin");
            admin.setRole("admin");
            users.save(admin);

            for (String role : List.of("learner", "lecturer")) {
                String name = "lock-test-" + role;
                String email = role + "@lock-test.example";
                mvc.perform(post("/GetAccounts").sessionAttr("User", admin).contentType(APPLICATION_JSON)
                                .content("""
                                        {"userName":"%s","email":"%s","role":"%s","password":"test-password"}
                                        """.formatted(name, email, role)))
                        .andExpect(status().isNoContent());
                var account = users.findByUserName(name);
                String details = "/GetAccounts/" + account.getId();
                String lock = details + "/lock";
                String credentials = """
                        {"userName":"%s","passWord":"test-password"}
                        """.formatted(name);
                var first = (MockHttpSession) mvc.perform(post("/User/LogInUser").contentType(APPLICATION_JSON)
                                .content(credentials)).andExpect(status().isOk()).andReturn().getRequest().getSession(false);
                var second = (MockHttpSession) mvc.perform(post("/User/LogInUser").contentType(APPLICATION_JSON)
                                .content(credentials)).andExpect(status().isOk()).andReturn().getRequest().getSession(false);

                mvc.perform(get(details).session(first)).andExpect(status().isForbidden());
                mvc.perform(put(lock).session(first).contentType(APPLICATION_JSON).content("{\"locked\":true}"))
                        .andExpect(status().isForbidden());
                mvc.perform(put(lock).sessionAttr("User", admin).contentType(APPLICATION_JSON).content("{}"))
                        .andExpect(status().isBadRequest());
                mvc.perform(put(lock).sessionAttr("User", admin).contentType(APPLICATION_JSON).content("{\"locked\":true}"))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("locked"));
                mvc.perform(get(details).sessionAttr("User", admin))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.role").value(role))
                        .andExpect(jsonPath("$.email").value(email)).andExpect(jsonPath("$.status").value("locked"))
                        .andExpect(jsonPath("$.passWord").doesNotExist()).andExpect(jsonPath("$.accessRevision").doesNotExist());
                mvc.perform(get("/MainUI/ManageAccount").sessionAttr("User", admin))
                        .andExpect(status().isOk()).andExpect(content().string(containsString("Mở khóa tài khoản")));
                mvc.perform(get("/MainUI").accept(TEXT_HTML).session(first))
                        .andExpect(redirectedUrl("/User/LogIn"));
                assertThat(first.isInvalid()).isTrue();
                mvc.perform(post("/User/LogInUser").contentType(APPLICATION_JSON).content(credentials))
                        .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value("error"));

                mvc.perform(put(lock).sessionAttr("User", admin).contentType(APPLICATION_JSON).content("{\"locked\":false}"))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("active"));
                mvc.perform(get("/GetAccounts").session(second)).andExpect(status().isUnauthorized());
                assertThat(second.isInvalid()).isTrue();
                mvc.perform(post("/User/LogInUser").contentType(APPLICATION_JSON).content(credentials))
                        .andExpect(status().isOk());
            }

            mvc.perform(put("/GetAccounts/" + admin.getId() + "/lock").sessionAttr("User", admin)
                            .contentType(APPLICATION_JSON).content("{\"locked\":true}"))
                    .andExpect(status().isNotFound());
        } finally {
            mongo.getDb().drop();
        }
    }

    @Test
    void adminPagesUseRealAccountsAndProtectAccountActions() throws Exception {
        try {
            var admin = new User();
            admin.setUserName("platform-admin");
            admin.setRole("admin");
            users.save(admin);
            var learner = new User();
            learner.setUserName("pending-user");
            learner.setEmail("pending@example.test");
            learner.setRole("learner");
            users.save(learner);
            mongo.getCollection("become_lec_request").insertOne(new Document("userId", learner.getId()));

            mvc.perform(get("/MainUI/ManageAccount")).andExpect(redirectedUrl("/User/LogIn"));
            mvc.perform(get("/GetAccounts").sessionAttr("User", learner)).andExpect(status().isForbidden());
            mvc.perform(delete("/DeleteUser/" + learner.getId())).andExpect(status().isUnauthorized());
            mvc.perform(get("/MainUI/ManageAccount").sessionAttr("User", admin))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Quản lý tài khoản")))
                    .andExpect(content().string(containsString("pending@example.test")))
                    .andExpect(content().string(containsString("data-status=\"pending\"")))
                    .andExpect(content().string(not(containsString("Quản lý khóa học"))))
                    .andExpect(content().string(not(containsString("Thống kê"))))
                    .andExpect(content().string(not(containsString("Cài đặt"))));
            mvc.perform(get("/MainUI/AdminDashboard").sessionAttr("User", admin)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Tác vụ quản trị")));
            mvc.perform(get("/MainUI/AdminPage").sessionAttr("User", admin)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Hồ sơ giảng viên")));

            String account = """
                    {"userName":"new-lecturer","email":"new@example.test","role":"lecturer","password":"test-password"}
                    """;
            mvc.perform(post("/GetAccounts").sessionAttr("User", admin).contentType(APPLICATION_JSON).content(account))
                    .andExpect(status().isNoContent());
            mvc.perform(post("/GetAccounts").sessionAttr("User", admin).contentType(APPLICATION_JSON).content(account))
                    .andExpect(status().isConflict());
            var created = users.findByUserName("new-lecturer");
            assertThat(created.getJoinedAt()).isNotNull();
            assertThat(created.getPassWord()).isNotEqualTo("test-password");
            mvc.perform(post("/User/LogInUser").contentType(APPLICATION_JSON)
                            .content("{\"userName\":\"new-lecturer\",\"passWord\":\"test-password\"}"))
                    .andExpect(status().isOk());
            mvc.perform(get("/GetAccounts").sessionAttr("User", admin)).andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("passWord"))));
            mvc.perform(put("/GetAccounts/" + created.getId()).sessionAttr("User", admin).contentType(APPLICATION_JSON)
                            .content("{\"userName\":\"edited-account\",\"email\":\"edited@example.test\",\"role\":\"learner\"}"))
                    .andExpect(status().isNoContent());
            assertThat(users.findById(created.getId()).orElseThrow().getUserName()).isEqualTo("edited-account");
            mvc.perform(delete("/DeleteUser/" + created.getId()).sessionAttr("User", admin))
                    .andExpect(status().isNoContent());
            assertThat(users.existsById(created.getId())).isFalse();
        } finally {
            mongo.getDb().drop();
        }
    }

    @Test
    void lectureVideoAndSkillProgressAreAvailableToEnrolledLearners() throws Exception {
        try {
            var lecturer = new User();
            lecturer.setUserName("video-lecturer");
            lecturer.setRole("lecturer");
            users.save(lecturer);
            var learner = new User();
            learner.setUserName("video-learner");
            learner.setRole("learner");
            users.save(learner);
            var course = new Course();
            course.setCourseName("Video course");
            course.setCreator(lecturer);
            courses.save(course);
            var unit = new Session();
            unit.setSessionName("Introductions");
            unit.setOrdinalNumbers(1);
            unit.setDescription("Introduce yourself.");
            unit.setCourse(course);
            sessions.save(unit);
            mongo.getCollection("session").updateOne(new Document("_id", unit.getId()),
                    new Document("$set", new Document("speakingPrompt", "Say your name.")
                            .append("writingPrompt", "Write your name.")));
            var enrollment = new Progress();
            enrollment.setCourse(course);
            enrollment.setUser(learner);
            progressRepository.save(enrollment);

            String studio = "/MainUI/CourseStudio/" + course.getId();
            String lessonId = unit.getId().toString();
            String assets = "/MainUI/courses/" + course.getId() + "/lessons/" + lessonId;
            byte[] clip = HexFormat.of().parseHex("000000186674797069736f6d0000000169736f6d6d703431");
            var legacyId = GridFSBuckets.create(mongo.getDb(), "lessonVideo")
                    .uploadFromStream("old-lesson.mp4", new ByteArrayInputStream(clip));
            mongo.getCollection("session").updateOne(new Document("_id", unit.getId()),
                    new Document("$set", new Document("lectureVideo", new Document("fileId", legacyId)
                            .append("contentType", "video/mp4").append("length", 24L))));
            var legacyRange = mvc.perform(get(assets + "/video").header("Range", "bytes=4-7").sessionAttr("User", learner))
                    .andReturn();
            mvc.perform(asyncDispatch(legacyRange)).andExpect(status().isPartialContent())
                    .andExpect(content().bytes(new byte[]{'f', 't', 'y', 'p'}));

            var stored = new LessonVideo(null, "video/mp4", 24L, "engmaster/lesson-videos/sample", 123L);
            when(cloudinaryVideos.upload(eq(unit.getId()), any(), eq("video/mp4"))).thenAnswer(call -> {
                assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
                return stored;
            });
            doAnswer(call -> {
                OutputStream output = call.getArgument(3);
                output.write(clip, 4, 4);
                return null;
            }).when(cloudinaryVideos).stream(eq(stored), eq(4L), eq(4L), any());
            mvc.perform(multipart(studio).file(new MockMultipartFile("videoFile", "clip.mp4", "video/mp4", clip))
                            .param("tab", "video").param("lessonId", lessonId).sessionAttr("User", lecturer))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(flash().attribute("notice", "Đã tải video bài giảng lên Cloudinary."));
            assertThat(sessions.findById(unit.getId()).orElseThrow().getLectureVideo()).isEqualTo(stored);
            assertThat(mongo.getCollection("lessonVideo.files").countDocuments()).isZero();
            mvc.perform(get(studio).param("tab", "video").param("lessonId", lessonId).sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Video đã lưu")))
                    .andExpect(content().string(containsString("id=\"studio-video-upload\" method=\"post\" enctype=\"multipart/form-data\"")))
                    .andExpect(content().string(containsString("name=\"videoFile\" required")))
                    .andExpect(content().string(containsString("id=\"studio-video-delete\"")))
                    .andExpect(content().string(not(containsString("tab=speaking"))))
                    .andExpect(content().string(not(containsString("tab=writing"))));
            mvc.perform(multipart(studio).file(new MockMultipartFile("videoFile", "empty.mp4", "video/mp4", new byte[0]))
                            .param("tab", "video").param("lessonId", lessonId).sessionAttr("User", lecturer))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Tệp video đang trống.")));
            assertThat(sessions.findById(unit.getId()).orElseThrow().getLectureVideo()).isEqualTo(stored);
            saveStudio(studio, "listening", lecturer, Map.of("lessonId", lessonId, "transcript", "Hello, Maya."));
            saveStudio(studio, "reading", lecturer, Map.of("lessonId", lessonId, "passage", "My name is Maya."));
            saveStudio(studio, "vocabulary", lecturer, Map.of("lessonId", lessonId, "vocabulary", "neighbor",
                    "meaning", "hàng xóm", "phonetic", "/ˈneɪbər/"));
            saveStudio(studio, "grammar", lecturer, Map.of("lessonId", lessonId, "grammarname", "Be (am/is/are)",
                    "formula", "S + am/is/are", "usage", "Giới thiệu bản thân", "example", "I am Maya."));
            mvc.perform(get("/MainUI/ViewEnrolledCourseDetails").param("courseId", course.getId().toString())
                            .sessionAttr("User", learner))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("skill=video")))
                    .andExpect(content().string(containsString("skill=vocabulary")))
                    .andExpect(content().string(containsString("skill=grammar")))
                    .andExpect(content().string(not(containsString("data-skill=\"speaking\""))))
                    .andExpect(content().string(not(containsString("data-skill=\"writing\""))));

            String detail = "/MainUI/ViewSessionDetail";
            String resumeLink = detail + "?courseId=" + course.getId() + "&amp;lessonId=" + lessonId;
            mvc.perform(get("/MainUI/ViewEnrolledCourse").sessionAttr("User", learner))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Tiếp tục học")))
                    .andExpect(content().string(containsString(resumeLink + "\"")));
            mvc.perform(get("/MainUI/ViewEnrolledCourseDetails").param("courseId", course.getId().toString())
                            .sessionAttr("User", learner))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Tiếp tục học")))
                    .andExpect(content().string(containsString(resumeLink + "\"")));
            var resumeLesson = get(detail).param("courseId", course.getId().toString()).param("lessonId", lessonId)
                    .sessionAttr("User", learner);
            mvc.perform(resumeLesson).andExpect(status().isOk())
                    .andExpect(content().string(containsString("lesson-detail\" data-skill=\"video\"")));
            for (var entry : Map.of("video", assets + "/video",
                    "listening", "Hello, Maya.", "reading", "My name is Maya.",
                    "vocabulary", "hàng xóm", "grammar", "S + am/is/are").entrySet()) {
                mvc.perform(get(detail).param("courseId", course.getId().toString()).param("lessonId", lessonId)
                                .param("skill", entry.getKey()).sessionAttr("User", learner))
                        .andExpect(status().isOk()).andExpect(content().string(containsString(entry.getValue())))
                        .andExpect(content().string(containsString("Tiến độ bài 1")))
                        .andExpect(content().string(containsString("0 / 5 nội dung")))
                        .andExpect(content().string(containsString("data-lesson-nav=\"flashcards\"")))
                        .andExpect(content().string(not(containsString("skill=speaking"))))
                        .andExpect(content().string(not(containsString("skill=writing"))));
            }
            mvc.perform(get(assets + "/video")).andExpect(status().isUnauthorized());
            var partial = mvc.perform(get(assets + "/video").header("Range", "bytes=4-7").sessionAttr("User", learner))
                    .andReturn();
            mvc.perform(asyncDispatch(partial)).andExpect(status().isPartialContent())
                    .andExpect(header().string("Content-Range", "bytes 4-7/24"))
                    .andExpect(content().bytes(new byte[]{'f', 't', 'y', 'p'}));
            mvc.perform(post(assets + "/skills/video/complete").sessionAttr("User", learner))
                    .andExpect(status().is3xxRedirection());
            mvc.perform(resumeLesson).andExpect(status().isOk())
                    .andExpect(content().string(containsString("lesson-detail\" data-skill=\"listening\"")));
            for (var skill : List.of("video", "video", "listening", "reading", "vocabulary", "grammar")) {
                mvc.perform(post(assets + "/skills/" + skill + "/complete").sessionAttr("User", learner))
                        .andExpect(status().is3xxRedirection());
            }
            var progress = progressRepository.findByUserIdAndCourseId(learner.getId(), course.getId()).orElseThrow();
            assertThat(progress.completedSkills(unit.getId())).containsExactlyInAnyOrder("video", "listening", "reading", "vocabulary", "grammar");
            assertThat(progress.getCompletedSessionIds()).containsExactly(unit.getId());

            saveStudio(studio, "video", lecturer, Map.of("lessonId", lessonId, "removeVideo", "true"));
            mvc.perform(get(assets + "/video").sessionAttr("User", learner)).andExpect(status().isNotFound());
            verify(cloudinaryVideos).delete(stored.cloudinaryPublicId());
        } finally {
            mongo.getDb().drop();
        }
    }

    @Test
    void learnerCanSubmitLecturerApplicationAndAdminCanReviewIt() throws Exception {
        try {
            var learner = new User();
            learner.setUserName("application-learner");
            learner.setRole("learner");
            learner.setEmail("learner@example.test");
            users.save(learner);
            var admin = new User();
            admin.setUserName("application-admin");
            admin.setRole("admin");
            users.save(admin);

            mvc.perform(get("/MainUI/FormLec")).andExpect(redirectedUrl("/User/LogIn"));
            mvc.perform(get("/MainUI/FormLec").sessionAttr("User", learner)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("/Img/lecturer-application.png")))
                    .andExpect(content().string(containsString("learner@example.test")));
            var invalid = new MockMultipartFile("cv", "resume.pdf", "application/pdf", new byte[]{1});
            mvc.perform(lecturerForm(invalid, learner)).andExpect(status().isBadRequest());
            var pdf = new MockMultipartFile("cv", "resume.pdf", "application/pdf", "%PDF-1.4\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            mvc.perform(lecturerForm(pdf, learner)).andExpect(status().isOk());
            mvc.perform(get("/GetRequest").sessionAttr("User", learner)).andExpect(status().isForbidden());
            mvc.perform(get("/GetRequest").sessionAttr("User", admin)).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].specialization").value("IELTS"))
                    .andExpect(jsonPath("$[0].certifications").value("TESOL"))
                    .andExpect(jsonPath("$[0].cvFile").isNotEmpty());
        } finally {
            mongo.getDb().drop();
        }
    }

    private MockHttpServletRequestBuilder lecturerForm(MockMultipartFile cv, User learner) {
        return multipart("/BecomeLec").file(cv).sessionAttr("User", learner)
                .param("fullName", "Linh Nguyen").param("email", "learner@example.test").param("phone", "0901234567")
                .param("degree", "bachelor").param("experience", "2").param("coverLetter", "I teach English.")
                .param("specialization", "IELTS").param("certifications", "TESOL").param("confirmed", "true");
    }

    @Test
    void lecturerCanBuildAndEditAnOwnedCourseThroughTheStudio() throws Exception {
        String studio = "/MainUI/CourseStudio";
        try {
            User lecturer = new User();
            lecturer.setUserName("studio-owner");
            lecturer.setRole("lecturer");
            users.save(lecturer);
            User visitor = new User();
            visitor.setUserName("studio-visitor");
            visitor.setRole("lecturer");
            users.save(visitor);

            mvc.perform(get("/MainUI/MakeCourse").sessionAttr("User", lecturer)).andExpect(redirectedUrl(studio));
            mvc.perform(get("/MainUI/ManageCourse").sessionAttr("User", lecturer))
                    .andExpect(redirectedUrl(studio + "?tab=courses"));
            mvc.perform(get(studio)).andExpect(redirectedUrl("/User/LogIn"));
            mvc.perform(get(studio).sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Tạo khóa học")));
            mvc.perform(get(studio).param("tab", "courses").sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Bạn chưa có khóa học nào.")));

            byte[] cover = {1, 2, 3};
            var uploadedCover = new CourseCoverStorage.Cover(
                    "https://res.cloudinary.com/demo/image/upload/first.jpg", "first");
            when(covers.upload(any())).thenReturn(uploadedCover);
            mvc.perform(multipart(studio)
                            .file(new org.springframework.mock.web.MockMultipartFile("courseImage", "cover.jpg", "image/jpeg", cover))
                            .sessionAttr("User", lecturer)
                            .param("courseName", "Business English").param("difficulty", "easy")
                            .param("level", "A1").param("description", "Essential phrases for work"))
                    .andExpect(status().is3xxRedirection());
            Course course = courses.findByCreatorId(lecturer.getId(), PageRequest.of(0, 1)).getContent().getFirst();
            assertThat(course.getImageAvatar()).isNull();
            assertThat(course.getCoverUrl()).isEqualTo(uploadedCover.url());
            String path = studio + "/" + course.getId();
            mvc.perform(get(path).sessionAttr("User", visitor)).andExpect(status().isNotFound());
            mvc.perform(post(path).param("action", "delete").sessionAttr("User", visitor)).andExpect(status().isNotFound());
            mvc.perform(get(path).param("tab", "listening").sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Tạo một bài học")));

            saveStudio(path, "lessons", lecturer, Map.of(
                    "sessionName", "At the office", "ordinalNumbers", "1", "description", "Meeting a colleague"));
            Session lesson = courses.findById(course.getId()).orElseThrow().getSession().getFirst();
            String lessonId = lesson.getId().toString();
            saveStudio(path, "listening", lecturer, Map.of("lessonId", lessonId,
                    "audioUrl", "https://example.org/lesson.mp3", "transcript", "Hello, how are you?"));
            saveStudio(path, "reading", lecturer, Map.of("lessonId", lessonId,
                    "passage", "This is our new office.", "readingPrompt", "Where are they?",
                    "readingTranslation", "Đây là văn phòng mới của chúng tôi."));
            saveStudio(path, "vocabulary", lecturer, Map.of("lessonId", lessonId,
                    "vocabulary", "office", "meaning", "văn phòng", "phonetic", "/ˈɑːfɪs/"));
            saveStudio(path, "grammar", lecturer, Map.of("lessonId", lessonId,
                    "grammarname", "Present simple", "formula", "Subject + verb", "example", "I work here."));
            saveStudio(path, "lessons", lecturer, Map.of("editId", lessonId,
                    "sessionName", "Around the office", "ordinalNumbers", "1", "description", "Meeting a colleague"));
            lesson = sessions.findById(lesson.getId()).orElseThrow();
            assertThat(lesson.getAudioUrl()).isEqualTo("https://example.org/lesson.mp3");
            assertThat(lesson.getPassage()).isEqualTo("This is our new office.");
            assertThat(lesson.getReadingTranslation()).isEqualTo("Đây là văn phòng mới của chúng tôi.");
            assertThat(lesson.getVocab().getFirst().getMeaning()).isEqualTo("văn phòng");
            assertThat(lesson.getGrammar().getFirst().getGrammarname()).isEqualTo("Present simple");
            mvc.perform(get(path).param("tab", "vocabulary").param("lessonId", lessonId).sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("văn phòng")));
            mvc.perform(post(path).param("tab", "listening").param("lessonId", lessonId)
                            .param("audioUrl", "http://example.org/audio.mp3").sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("HTTPS hợp lệ")));
            mvc.perform(post(path).param("tab", "reading").param("lessonId", "999999")
                            .param("passage", "Other lesson").sessionAttr("User", lecturer))
                    .andExpect(status().isNotFound());

            byte[] wav = HexFormat.of().parseHex(
                    "524946462800000057415645666d74201000000001000100401f0000803e000002001000646174610400000000000000");
            MockMultipartFile audio = new MockMultipartFile("audioFile", "lesson.wav", "audio/wav", wav);
            String audioPath = "/MainUI/courses/" + course.getId() + "/lessons/" + lessonId + "/audio";
            mvc.perform(multipart(path).file(audio).param("tab", "listening").param("lessonId", lessonId)
                            .param("transcript", "Listen and repeat.").sessionAttr("User", lecturer))
                    .andExpect(status().is3xxRedirection());
            assertThat(sessions.findById(lesson.getId()).orElseThrow().isAudioUploaded()).isTrue();
            mvc.perform(get(path).param("tab", "listening").param("lessonId", lessonId).sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Âm thanh đã lưu")));
            mvc.perform(get(audioPath).sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().contentType("audio/wav"))
                    .andExpect(content().bytes(wav));
            mvc.perform(get(audioPath).header("Range", "bytes=0-3").sessionAttr("User", lecturer))
                    .andExpect(status().isPartialContent()).andExpect(header().string("Content-Range", "bytes 0-3/48"));
            mvc.perform(get(audioPath)).andExpect(status().isUnauthorized());
            mvc.perform(get(audioPath).sessionAttr("User", visitor)).andExpect(status().isNotFound());
            User enrolledLearner = new User();
            enrolledLearner.setUserName("enrolled-learner");
            enrolledLearner.setRole("learner");
            users.save(enrolledLearner);
            Progress enrollment = new Progress();
            enrollment.setCourse(course);
            enrollment.setUser(enrolledLearner);
            progressRepository.save(enrollment);
            mvc.perform(get(audioPath).sessionAttr("User", enrolledLearner)).andExpect(status().isOk());
            mvc.perform(get("/LoadEnrolledCourseData/" + course.getId()).sessionAttr("User", enrolledLearner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.course.session[0].readingTranslation")
                            .value("Đây là văn phòng mới của chúng tôi."));

            String explanation = "Câu mở đầu cho biết họ đang ở văn phòng.";
            Map<String, String> questionForm = Map.of("lessonId", lessonId, "title", "Where are they?", "num", "1",
                    "answerA", "Office", "answerB", "Station", "answerC", "Hotel", "answerD", "School",
                    "correctAnswer", "A", "explanation", explanation);
            saveStudio(path, "listening_questions", lecturer, questionForm);
            saveStudio(path, "reading_questions", lecturer, questionForm);
            String exercises = "/MainUI/courses/" + course.getId() + "/lessons/" + lessonId + "/exercises/";
            mvc.perform(get(exercises + "listening")).andExpect(status().isUnauthorized());
            mvc.perform(get(exercises + "listening").sessionAttr("User", enrolledLearner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.questions.length()").value(1))
                    .andExpect(jsonPath("$.questions[0].correctAnswer").doesNotExist())
                    .andExpect(jsonPath("$.questions[0].explanation").doesNotExist())
                    .andExpect(jsonPath("$.questions[0].options[0]").value("Office"));
            long questionId = gradeExercise(exercises + "listening", enrolledLearner, 0, 1, explanation);
            gradeExercise(exercises + "reading", enrolledLearner, 1, 0, explanation);
            mvc.perform(get(path).param("tab", "listening_questions").param("lessonId", lessonId)
                            .param("editId", Long.toString(questionId)).sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString(explanation)));
            var updated = new java.util.HashMap<>(questionForm);
            updated.put("editId", Long.toString(questionId));
            updated.put("correctAnswer", "B");
            saveStudio(path, "listening_questions", lecturer, updated);
            mvc.perform(get(exercises + "listening").sessionAttr("User", enrolledLearner))
                    .andExpect(jsonPath("$.latestScore").doesNotExist());
            mvc.perform(multipart(path).file(new MockMultipartFile("audioFile", "invalid.wav", "audio/wav", new byte[]{1}))
                            .param("tab", "listening").param("lessonId", lessonId).sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("OGG hoặc WebM hợp lệ")));
            mvc.perform(get(audioPath).sessionAttr("User", lecturer)).andExpect(content().bytes(wav));
            saveStudio(path, "listening", lecturer, Map.of("lessonId", lessonId, "removeAudio", "true"));
            mvc.perform(get(audioPath).sessionAttr("User", lecturer)).andExpect(status().isNotFound());
            assertThat(sessions.findById(lesson.getId()).orElseThrow().isAudioUploaded()).isFalse();
            mvc.perform(multipart(path).file(audio).param("tab", "listening").param("lessonId", lessonId)
                            .sessionAttr("User", lecturer)).andExpect(status().is3xxRedirection());

            saveStudio(path, "tests", lecturer, Map.of("testName", "Office quiz", "testNumber", "1"));
            var quiz = courses.findById(course.getId()).orElseThrow().getTests().getFirst();
            saveStudio(path, "questions", lecturer, Map.of("testId", quiz.getId().toString(), "title", "Which word fits?",
                    "num", "1", "answerA", "Office", "answerB", "Airport",
                    "answerC", "Apartment", "answerD", "School", "correctAnswer", "A"));
            mvc.perform(get(path).param("tab", "questions").param("testId", quiz.getId().toString())
                            .sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Đáp án đúng · Office")));
            User secondLearner = new User();
            secondLearner.setUserName("learner-two");
            secondLearner.setRole("learner");
            users.save(secondLearner);
            String study = "/MainUI/ViewEnrolledCourseDetails";
            String testPage = "/MainUI/ViewTest";
            String studyCourseId = course.getId().toString();
            String testId = quiz.getId().toString();
            mvc.perform(get(study).param("courseId", studyCourseId).sessionAttr("User", secondLearner))
                    .andExpect(redirectedUrl("/MainUI/ViewCourseDetails?courseId=" + studyCourseId));
            mvc.perform(get(testPage).param("courseId", studyCourseId).param("testId", testId)
                            .sessionAttr("User", secondLearner))
                    .andExpect(status().isNotFound());
            mvc.perform(get(testPage).param("courseId", studyCourseId).param("testId", testId)
                            .sessionAttr("User", enrolledLearner))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Which word fits?")))
                    .andExpect(content().string(containsString("\"choices\":[\"Office\",\"Airport\",\"Apartment\",\"School\"]")))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("correctAnswer"))));
            String enrolledPage = "/LoadSelectedCourse/" + course.getId();
            mvc.perform(get(enrolledPage).sessionAttr("User", secondLearner))
                    .andExpect(header().string("X-Course-Enrolled", "false"))
                    .andExpect(jsonPath("$.progress").doesNotExist())
                    .andExpect(jsonPath("$.tests[0].quizz[0].correctAnswer").doesNotExist());
            for (int repeat = 0; repeat < 2; repeat++) {
                mvc.perform(post("/EnrollInCourse/" + course.getId()).sessionAttr("User", secondLearner))
                        .andExpect(jsonPath("$.Response").value("True"));
            }
            mvc.perform(get(enrolledPage).sessionAttr("User", secondLearner))
                    .andExpect(header().string("X-Course-Enrolled", "true"));
            submitCourseTest(course.getId(), quiz.getId(), quiz.getQuizz().getFirst(), enrolledLearner, 0, 1);
            saveStudio(path, "tests", lecturer, Map.of("testName", "Second quiz", "testNumber", "2"));
            var quizTwo = courses.findById(course.getId()).orElseThrow().getTests().getLast();
            saveStudio(path, "questions", lecturer, Map.of("testId", quizTwo.getId().toString(), "title", "Which word fits?",
                    "num", "1", "answerA", "Office", "answerB", "Airport",
                    "answerC", "Apartment", "answerD", "School", "correctAnswer", "A"));
            quizTwo = courses.findById(course.getId()).orElseThrow().getTests().getLast();
            submitCourseTest(course.getId(), quizTwo.getId(), quizTwo.getQuizz().getFirst(), enrolledLearner, 1, 0);
            var legacyProgress = progressRepository.findByUserIdAndCourseId(secondLearner.getId(), course.getId()).orElseThrow();
            CurrentTestDetails legacy = new CurrentTestDetails();
            legacy.setTestId(quiz.getId());
            legacy.setCurrentScore(1);
            legacyProgress.setCurrentTest(legacy);
            legacyProgress.setCompletedTestIds(List.of(quiz.getId()));
            progressRepository.save(legacyProgress);
            submitCourseTest(course.getId(), quizTwo.getId(), quizTwo.getQuizz().getFirst(), secondLearner, 1, 0);
            mvc.perform(put("/UpdateCourseSessionProgress/" + course.getId() + "/" + lessonId).sessionAttr("User", enrolledLearner))
                    .andExpect(status().isOk());
            mvc.perform(get(study).param("courseId", studyCourseId).sessionAttr("User", enrolledLearner))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("100%")))
                    .andExpect(content().string(containsString("Unit 1: Around the office")))
                    .andExpect(content().string(containsString("skill=listening")))
                    .andExpect(content().string(containsString("Office quiz")))
                    .andExpect(content().string(containsString("Đã hoàn thành khóa học")));
            mvc.perform(get(study).param("courseId", studyCourseId).sessionAttr("User", secondLearner))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("66%")))
                    .andExpect(content().string(containsString("Tiếp tục học")));
            var report = mvc.perform(get(path).param("tab", "results").param("assessment", "test-" + quiz.getId())
                            .sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("2 học viên đăng ký")))
                    .andExpect(content().string(containsString("100%")))
                    .andExpect(content().string(containsString("learner-two")))
                    .andExpect(content().string(containsString("Bài kiểm tra 2 · Second quiz")))
                    .andExpect(content().string(containsString("Unit 1 · Around the office · Đọc")))
                    .andReturn().getModelAndView();
            var results = (CourseResultsService.Overview) report.getModel().get("results");
            assertThat(results.ranking()).extracting(CourseResultsService.Rank::place).containsExactly(1, 1);
            assertThat(results.ranking()).extracting(CourseResultsService.Rank::percent).containsExactly(100.0, 100.0);
            assertThat(results.students()).extracting(CourseResultsService.Student::percent).containsExactly(66, 100);
            mvc.perform(get(path).param("tab", "results").param("assessment", "reading-" + lessonId)
                            .sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("0.0%")));
            mvc.perform(get(path).param("tab", "results").sessionAttr("User", secondLearner))
                    .andExpect(status().isForbidden());
            assertThat(progressRepository.findByUserIdAndCourseId(enrolledLearner.getId(), course.getId())
                    .orElseThrow().getTestResults()).containsKeys(quiz.getId().toString(), quizTwo.getId().toString());
            mvc.perform(get(studio).param("tab", "courses").sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("2 học viên")));
            mvc.perform(get(studio).param("tab", "courses").sessionAttr("User", visitor))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Bạn chưa có khóa học nào.")));

            var replacementCover = new CourseCoverStorage.Cover(
                    "https://res.cloudinary.com/demo/image/upload/replacement.jpg", "replacement");
            when(covers.upload(any())).thenReturn(replacementCover);
            mvc.perform(multipart(path).file(new MockMultipartFile("courseImage", "cover.jpg", "image/jpeg", cover))
                            .sessionAttr("User", lecturer).param("courseName", "Business English")
                            .param("difficulty", "easy").param("level", "A1").param("description", "Test description"))
                    .andExpect(status().is3xxRedirection());
            assertThat(courses.findById(course.getId()).orElseThrow().getCoverUrl()).isEqualTo(replacementCover.url());
            verify(covers).deleteAfterCommit(uploadedCover.publicId());

            long vocabId = lesson.getVocab().getFirst().getId();
            String deck = "/MainUI/FlashCard";
            String courseId = course.getId().toString();
            mvc.perform(get(deck).param("courseId", courseId).param("lessonId", lessonId))
                    .andExpect(redirectedUrl("/User/LogIn"));
            mvc.perform(get(deck).param("courseId", courseId).param("lessonId", lessonId).sessionAttr("User", enrolledLearner))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("văn phòng")))
                    .andExpect(content().string(containsString("id=\"deck-progress\"")))
                    .andExpect(content().string(not(containsString("data-card-add"))));
            mvc.perform(get(path).param("tab", "flashcards").param("lessonId", lessonId).sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("office")))
                    .andExpect(content().string(containsString("Thêm flashcard")))
                    .andExpect(content().string(containsString("Mở bài")))
                    .andExpect(content().string(containsString("id=\"lesson-select\" name=\"lessonId\"")));
            mvc.perform(get(path).param("tab", "flashcards").param("lessonId", lessonId)
                            .param("editId", Long.toString(vocabId)).sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Mặt sau")));
            saveStudio(path, "flashcards", lecturer, Map.of("lessonId", lessonId, "editId", Long.toString(vocabId),
                    "flashcardFront", "at the office", "flashcardBack", "tại văn phòng",
                    "flashcardExample", "We meet at the office."));
            mvc.perform(get(deck).param("courseId", courseId).param("lessonId", lessonId).sessionAttr("User", enrolledLearner))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("tại văn phòng")))
                    .andExpect(content().string(containsString("We meet at the office.")));
            mvc.perform(get("/MainUI/ViewSessionDetail").param("courseId", courseId).param("lessonId", lessonId)
                            .sessionAttr("User", enrolledLearner))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("lesson-detail")))
                    .andExpect(content().string(containsString("Around the office")));
            saveStudio(path, "lessons", lecturer, Map.of(
                    "sessionName", "At the station", "ordinalNumbers", "2", "description", "Buy a ticket"));
            Long secondLesson = courses.findById(course.getId()).orElseThrow().getSession().getLast().getId();
            String secondLessonId = secondLesson.toString();
            mvc.perform(get("/MainUI/ViewSessionDetail").param("courseId", courseId).param("lessonId", secondLessonId)
                            .sessionAttr("User", enrolledLearner))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("lesson-detail")))
                    .andExpect(content().string(containsString("Giảng viên chưa thêm nội dung cho Unit này.")));
            saveStudio(path, "vocabulary", lecturer, Map.of("lessonId", secondLessonId, "vocabulary", "station",
                    "meaning", "nhà ga"));
            mvc.perform(get(deck).param("courseId", courseId).param("lessonId", secondLessonId).sessionAttr("User", enrolledLearner))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("nhà ga")))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("tại văn phòng"))));
            mvc.perform(post(path).param("tab", "flashcards").param("lessonId", secondLessonId)
                            .param("editId", Long.toString(vocabId)).param("flashcardBack", "wrong unit")
                            .sessionAttr("User", lecturer)).andExpect(status().isNotFound());
            mvc.perform(post(path).param("tab", "flashcards").param("lessonId", secondLessonId)
                            .param("flashcardFront", "platform").sessionAttr("User", lecturer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Vui lòng nhập Mặt sau")));
            mvc.perform(post(path).param("tab", "flashcards").param("lessonId", secondLessonId)
                            .param("flashcardFront", "platform").param("flashcardBack", "sân ga")
                            .sessionAttr("User", enrolledLearner)).andExpect(status().isForbidden());
            saveStudio(path, "flashcards", lecturer, Map.of("lessonId", secondLessonId,
                    "flashcardFront", "platform", "flashcardBack", "sân ga", "flashcardExample", "Wait on the platform."));
            mvc.perform(get(deck).param("courseId", courseId).param("lessonId", secondLessonId).sessionAttr("User", enrolledLearner))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Wait on the platform.")))
                    .andExpect(content().string(containsString("sân ga")));
            assertThat(sessions.findById(secondLesson).orElseThrow().getVocab())
                    .anyMatch(word -> "platform".equals(word.getVocabulary()) && "sân ga".equals(word.getMeaning()));
            assertThat(sessions.findById(lesson.getId()).orElseThrow().getVocab().getFirst().getMeaning())
                    .isEqualTo("văn phòng");

            mvc.perform(post(path).param("action", "delete").sessionAttr("User", lecturer))
                    .andExpect(redirectedUrl(studio + "?tab=courses"));
            assertThat(courses.existsById(course.getId())).isFalse();
            assertThat(sessions.existsById(lesson.getId())).isFalse();
            assertThat(mongo.findById(lesson.getId(), LessonAudio.class)).isNull();
            assertThat(mongo.findAll(LessonQuestion.class)).isEmpty();
            assertThat(mongo.findAll(LessonScore.class)).isEmpty();
            verify(covers).deleteAfterCommit(replacementCover.publicId());
        } finally {
            mongo.getDb().drop();
        }
    }

    private void saveStudio(String path, String tab, User lecturer, Map<String, String> form) throws Exception {
        MockHttpServletRequestBuilder request = post(path).param("tab", tab).sessionAttr("User", lecturer);
        form.forEach(request::param);
        mvc.perform(request).andExpect(status().is3xxRedirection());
    }

    private long gradeExercise(String path, User user, int option, int expected, String explanation) throws Exception {
        var response = mvc.perform(get(path).sessionAttr("User", user)).andReturn().getResponse();
        var exercise = json.readTree(response.getContentAsByteArray());
        long id = exercise.path("questions").get(0).path("id").asLong();
        String version = exercise.path("revision").asText();
        String body = json.writeValueAsString(Map.of("revision", version, "answers", Map.of(id, option)));
        mvc.perform(post(path).contentType(APPLICATION_JSON).content(body).sessionAttr("User", user))
                .andExpect(status().isOk()).andExpect(jsonPath("$.score.correct").value(expected))
                .andExpect(jsonPath("$.score.total").value(1))
                .andExpect(jsonPath("$.solutions['" + id + "'].option").value("A"))
                .andExpect(jsonPath("$.solutions['" + id + "'].explanation").value(explanation));
        mvc.perform(get(path).sessionAttr("User", user))
                .andExpect(jsonPath("$.latestScore.correct").value(expected));
        return id;
    }

    private void submitCourseTest(Long courseId, Long testId, Quizz question, User learner,
                                  int option, int expected) throws Exception {
        String body = json.writeValueAsString(Map.of(question.getId(), option));
        mvc.perform(post("/MainUI/courses/" + courseId + "/tests/" + testId + "/submit")
                        .contentType(APPLICATION_JSON).content(body).sessionAttr("User", learner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.correct").value(expected));
    }

    @Test
    void rendersExploreCoursesWithRealFiltersAndAccountScopedBookmarks() throws Exception {
        try {
            var viewer = new User();
            viewer.setUserName("catalog-learner");
            viewer.setRole("learner");
            users.save(viewer);
            var other = new User();
            other.setUserName("another-learner");
            other.setRole("learner");
            users.save(other);
            var intro = new Course();
            intro.setCourseName("Everyday English");
            intro.setLevel("A1");
            intro.setDifficulty("easy");
            intro.setAuthor("Alice");
            intro.setDescription("Practice English in a café.");
            intro.setImageAvatar(HexFormat.of().parseHex("89504e470d0a1a0a0000000d49484452"));
            courses.save(intro);
            var travel = new Course();
            travel.setCourseName("Travel English");
            travel.setLevel("B1");
            travel.setDifficulty("medium");
            travel.setAuthor("Ben");
            travel.setDescription("Directions and travel topics.");
            courses.save(travel);
            var lesson = new Session();
            lesson.setCourse(intro);
            lesson.setSessionName("First introductions");
            lesson.setOrdinalNumbers(1);
            sessions.save(lesson);
            mongo.getCollection("session").updateOne(new org.bson.Document("_id", lesson.getId()),
                    new org.bson.Document("$set", new org.bson.Document("transcript", "PRIVATE TRANSCRIPT")
                            .append("passage", "PRIVATE PASSAGE")));
            for (int repeat = 0; repeat < 2; repeat++) {
                var enrollment = new Progress();
                enrollment.setUser(viewer);
                enrollment.setCourse(intro);
                progressRepository.save(enrollment);
            }

            String page = "/MainUI/ViewCourse";
            mvc.perform(get(page)).andExpect(redirectedUrl("/User/LogIn"));
            mvc.perform(get(page).sessionAttr("User", viewer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Featured Course")))
                    .andExpect(content().string(containsString("1 Enrolled")))
                    .andExpect(content().string(containsString("1 Lesson")))
                    .andExpect(content().string(containsString("/MainUI/ViewCourseDetails?courseId=" + intro.getId())));
            mvc.perform(get(page).param("level", "B1").param("q", "ben").param("difficulty", "medium")
                            .sessionAttr("User", viewer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Travel English")))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Everyday English"))));
            mvc.perform(get(page + "/" + intro.getId() + "/cover").sessionAttr("User", viewer))
                    .andExpect(status().isOk()).andExpect(content().contentType("image/png"));
            mvc.perform(post(page + "/saved").param("courseId", intro.getId().toString()).param("save", "true")
                            .sessionAttr("User", viewer))
                    .andExpect(status().is3xxRedirection());
            mvc.perform(get(page).param("saved", "true").sessionAttr("User", viewer))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Everyday English")))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Travel English"))));
            mvc.perform(get(page).param("saved", "true").sessionAttr("User", other))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Bookmark a course")));
            mvc.perform(post(page + "/saved").param("courseId", intro.getId().toString()).param("save", "false")
                            .param("saved", "true").sessionAttr("User", viewer))
                    .andExpect(status().is3xxRedirection());
            mvc.perform(get(page).param("saved", "true").sessionAttr("User", viewer))
                    .andExpect(content().string(containsString("Bookmark a course")));

            String preview = "/MainUI/ViewCourseDetails";
            String introId = intro.getId().toString();
            mvc.perform(get(preview).param("courseId", introId)).andExpect(redirectedUrl("/User/LogIn"));
            mvc.perform(get(preview).param("courseId", introId).sessionAttr("User", other))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Unit 1: First introductions")))
                    .andExpect(content().string(containsString("Tham gia khóa học")))
                    .andExpect(content().string(containsString("listening reading")))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("PRIVATE PASSAGE"))));
            mvc.perform(post(preview + "/save").param("courseId", introId).param("save", "true").sessionAttr("User", other))
                    .andExpect(redirectedUrl(preview + "?courseId=" + introId));
            mvc.perform(get(preview).param("courseId", introId).sessionAttr("User", other))
                    .andExpect(content().string(containsString("Đã lưu khóa học")));
            mvc.perform(post(preview + "/enroll").param("courseId", introId).sessionAttr("User", other))
                    .andExpect(redirectedUrl("/MainUI/ViewEnrolledCourseDetails?courseId=" + introId));
            mvc.perform(get(preview).param("courseId", introId).sessionAttr("User", other))
                    .andExpect(content().string(containsString("Tiếp tục học")));
        } finally {
            mongo.getDb().drop();
        }
    }

    @Test
    void enrollmentStatusIsIndependentForLearners() throws Exception {
        try {
            var resolver = new org.springframework.data.mongodb.core.index.MongoPersistentEntityIndexResolver(
                    mongo.getConverter().getMappingContext());
            resolver.resolveIndexFor(Progress.class).forEach(mongo.indexOps(Progress.class)::ensureIndex);
            User first = new User();
            first.setUserName("first-learner");
            first.setRole("learner");
            users.save(first);
            User second = new User();
            second.setUserName("second-learner");
            second.setRole("learner");
            users.save(second);
            Course course = new Course();
            course.setCourseName("Shared course");
            course.setStatus(true);
            courses.save(course);
            String courseId = course.getId().toString();
            String preview = "/MainUI/ViewCourseDetails";
            String statusPath = "/LoadSelectedCourse/" + courseId;
            String studyPath = "/LoadEnrolledCourseData/" + courseId;
            mvc.perform(get(statusPath).sessionAttr("User", second))
                    .andExpect(header().string("X-Course-Enrolled", "false"))
                    .andExpect(jsonPath("$.status").value(false));
            mvc.perform(get(studyPath).sessionAttr("User", second)).andExpect(status().isNotFound());
            mvc.perform(get("/LoadEnrolledCourse").sessionAttr("User", second))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
            mvc.perform(post(preview + "/enroll").param("courseId", courseId).sessionAttr("User", first))
                    .andExpect(redirectedUrl("/MainUI/ViewEnrolledCourseDetails?courseId=" + courseId));
            mvc.perform(get(preview).param("courseId", courseId).sessionAttr("User", second))
                    .andExpect(content().string(containsString("Tham gia khóa học")));
            try (var pool = java.util.concurrent.Executors.newFixedThreadPool(6)) {
                var attempts = java.util.stream.IntStream.range(0, 6)
                        .mapToObj(index -> pool.submit(() -> mvc.perform(post("/EnrollInCourse/" + courseId)
                                        .sessionAttr("User", second))
                                .andExpect(jsonPath("$.Response").value("True")).andReturn()))
                        .toList();
                for (var attempt : attempts) attempt.get();
            }
            assertThat(mongo.getCollection("progress").countDocuments(new org.bson.Document("courseId", course.getId())))
                    .isEqualTo(2);
            mvc.perform(get(statusPath).sessionAttr("User", second)).andExpect(jsonPath("$.status").value(true));
            mvc.perform(get("/LoadEnrolledCourse").sessionAttr("User", first))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
            mvc.perform(get(statusPath).sessionAttr("User", first)).andExpect(jsonPath("$.status").value(true));
            mvc.perform(get(studyPath).sessionAttr("User", second)).andExpect(status().isOk());
            assertThat(courses.findById(course.getId())).isPresent();
        } finally {
            mongo.getDb().drop();
        }
    }

    @Test
    void dashboardShowsAllOwnedEnrollmentsAndProgressPerCourse() throws Exception {
        try {
            var now = new Date();
            var older = Date.from(now.toInstant().minus(90, java.time.temporal.ChronoUnit.DAYS));
            mongo.getCollection("course").insertMany(List.of(
                    new org.bson.Document("_id", 101L).append("creatorId", 1L).append("courseName", "English Basics").append("level", "A1"),
                    new org.bson.Document("_id", 102L).append("creatorId", 1L).append("courseName", "Travel English").append("level", "B1"),
                    new org.bson.Document("_id", 103L).append("creatorId", 2L).append("courseName", "Other lecturer")));
            mongo.getCollection("user").insertMany(List.of(
                    new org.bson.Document("_id", 11L).append("userName", "Linh").append("role", "learner"),
                    new org.bson.Document("_id", 12L).append("userName", "Minh").append("role", "learner")));
            mongo.getCollection("session").insertMany(List.of(
                    new org.bson.Document("_id", 201L).append("courseId", 101L),
                    new org.bson.Document("_id", 202L).append("courseId", 102L).append("sessionName", "Asking directions")));
            mongo.getCollection("test").insertOne(new org.bson.Document("_id", 301L).append("courseId", 102L).append("testName", "Travel quiz"));
            mongo.getCollection("progress").insertMany(List.of(
                    new org.bson.Document("userId", 11L).append("courseId", 101L).append("dateStarted", older),
                    new org.bson.Document("userId", 11L).append("courseId", 101L).append("dateStarted", older)
                            .append("completedSessionIds", List.of(201L)),
                    new org.bson.Document("userId", 11L).append("courseId", 102L).append("dateStarted", now)
                            .append("completedSessionIds", List.of(201L, 202L, 202L)),
                    new org.bson.Document("userId", 12L).append("courseId", 102L).append("dateStarted", older),
                    new org.bson.Document("userId", 11L).append("courseId", 103L).append("dateStarted", now)));

            var overview = dashboard.load(1L, true);
            assertThat(overview.studentCount()).isEqualTo(1);
            assertThat(overview.students()).extracting(TeacherDashboardService.Student::name).containsExactly("Linh", "Minh");
            var linh = overview.students().getFirst();
            assertThat(linh.courses()).extracting(TeacherDashboardService.StudentCourse::name)
                    .containsExactly("English Basics", "Travel English");
            assertThat(linh.courses()).extracting(TeacherDashboardService.StudentCourse::percent).containsExactly(100, 50);
            assertThat(overview.students().getLast().courses().getFirst().percent()).isZero();

            var learner = learners.load(11L);
            assertThat(learner.courseCount()).isEqualTo(3);
            assertThat(learner.completedLessons()).isEqualTo(2);
            assertThat(learner.completedTests()).isZero();
            assertThat(learner.completionRate()).isEqualTo(66);
            assertThat(learner.recent()).extracting(LearnerDashboardService.RecentCourse::name)
                    .containsExactly("Travel English", "Other lecturer", "English Basics");
            assertThat(learners.load(12L).completedLessons()).isZero();

            var first = users.findById(11L).orElseThrow();
            var second = users.findById(12L).orElseThrow();
            String page = "/MainUI/ViewEnrolledCourse";
            mvc.perform(get(page)).andExpect(redirectedUrl("/User/LogIn"));
            mvc.perform(get(page).sessionAttr("User", first)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Khóa học đã đăng ký")))
                    .andExpect(content().string(containsString("50%")))
                    .andExpect(content().string(containsString("Ôn lại khóa học")))
                    .andExpect(content().string(containsString("Travel quiz")))
                    .andExpect(content().string(containsString("courseId=102#study-tests")));
            mvc.perform(get(page).param("q", "english").param("level", "B1").param("status", "in-progress")
                            .sessionAttr("User", first))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("<h2>Travel English</h2>")))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("<h2>English Basics</h2>"))));
            mvc.perform(get(page).sessionAttr("User", second)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Asking directions")))
                    .andExpect(content().string(containsString("lessonId=202")))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("English Basics"))));
            mvc.perform(post(page + "/saved").param("courseId", "101").param("save", "true").sessionAttr("User", second))
                    .andExpect(status().isNotFound());
            mvc.perform(post(page + "/saved").param("courseId", "102").param("save", "true").sessionAttr("User", second))
                    .andExpect(status().is3xxRedirection());
            mvc.perform(get(page).sessionAttr("User", second)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("aria-pressed=\"true\"")));
        } finally {
            mongo.getDb().drop();
        }
    }

    @Test
    void retainsNumericIdsReferencesAndLargeUploads() {
        try {
            User user = new User();
            user.setUserName("mongo-test");
            users.save(user);

            Course course = new Course();
            course.setCourseName("MongoDB");
            course.setDateCreated(new Date());
            course.setCreator(user);
            byte[] image = new byte[17 * 1024 * 1024];
            image[image.length - 1] = 42;
            course.setImageAvatar(image);
            courses.save(course);

            Session session = new Session();
            session.setCourse(course);
            sessions.save(session);

            Progress progress = new Progress();
            progress.setCourse(course);
            progress.setUser(user);
            progress.setDateStarted(new Date());
            progress.setCompletedSessionIds(List.of(session.getId()));
            progressRepository.save(progress);

            assertThat(user.getId()).isPositive();
            assertThat(courses.findByCreatorId(user.getId(), PageRequest.of(0, 10))).hasSize(1);
            Course loaded = courses.findById(course.getId()).orElseThrow();
            assertThat(loaded.getCreator().getId()).isEqualTo(user.getId());
            assertThat(loaded.getSession()).extracting(Session::getId).containsExactly(session.getId());
            assertThat(loaded.getImageAvatar()).containsExactly(image);
            assertThat(progressRepository.findByUserIdAndCourseId(user.getId(), course.getId()))
                    .isPresent();
            var overview = dashboard.load(user.getId(), true);
            assertThat(overview.courseCount()).isEqualTo(1);
            assertThat(overview.studentCount()).isEqualTo(1);
            assertThat(overview.lessonCount()).isEqualTo(1);
            assertThat(overview.completionRate()).isEqualTo(100);
            assertThat(overview.activity()).hasSize(2);
            assertThat(dashboard.load(user.getId() + 1, false).courseCount()).isZero();

            cascadeDelete.course(course.getId());
            assertThat(courses.existsById(course.getId())).isFalse();
            assertThat(sessions.existsById(session.getId())).isFalse();
            assertThat(progressRepository.existsById(progress.getId())).isFalse();
            assertThat(mongo.getCollection("fs.files").countDocuments()).isZero();
        } finally {
            mongo.getDb().drop();
        }
    }
}
