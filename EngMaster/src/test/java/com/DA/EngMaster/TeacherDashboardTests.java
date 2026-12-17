package com.DA.EngMaster;

import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Repository.UserRepository;
import com.DA.EngMaster.Models.ChatRequest;
import com.DA.EngMaster.Models.ChatResponse;
import com.DA.EngMaster.Services.AdminAccounts;
import com.DA.EngMaster.Services.ChatAIService;
import com.DA.EngMaster.Services.LearnerDashboardService;
import com.DA.EngMaster.Services.TeacherDashboardService;
import com.DA.EngMaster.Services.TeacherDashboardService.Activity;
import com.DA.EngMaster.Services.TeacherDashboardService.CourseStatistics;
import com.DA.EngMaster.Services.TeacherDashboardService.Overview;
import com.DA.EngMaster.Services.TeacherDashboardService.Student;
import com.DA.EngMaster.Services.TeacherDashboardService.StudentCourse;
import com.DA.EngMaster.Services.TranslationService;
import jakarta.servlet.http.Cookie;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = {
        "spring.data.mongodb.uri=mongodb://localhost:27017",
        "spring.data.mongodb.auto-index-creation=false"
})
@AutoConfigureMockMvc
class TeacherDashboardTests {
    @Autowired private MockMvc mvc;
    @MockBean private TeacherDashboardService teacherDashboard;
    @MockBean private TranslationService translations;
    @MockBean private ChatAIService chat;
    @MockBean private LearnerDashboardService learnerDashboard;
    @MockBean private UserRepository users;
    @MockBean private AdminAccounts adminAccounts;

    @BeforeEach
    void allowExistingSessions() {
        when(users.findSessionStateById(12L)).thenReturn(Optional.of(new User()));
    }

    @Test
    void rendersTheTutorAndAcceptsAuthenticatedConversationContext() throws Exception {
        User learner = user("learner");
        mvc.perform(get("/MainUI/ChatAI")).andExpect(redirectedUrl("/User/LogIn"));
        mvc.perform(get("/MainUI/ChatAI").sessionAttr("User", learner))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("AI Tutor")))
                .andExpect(content().string(containsString("/CSS/MainUiCSS/ChatAI.css")))
                .andExpect(content().string(containsString("data-account=\"12\"")));

        String input = """
                {"message":"Can you give another example?","history":[{"role":"assistant","text":"Use see to mean notice."}]}
                """;
        when(chat.sendMessage(eq(12L), any(ChatRequest.class)))
                .thenReturn(new ChatResponse("I can see a bird."));
        mvc.perform(post("/api/chat").contentType(APPLICATION_JSON).content(input))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/chat").contentType(APPLICATION_JSON).content(input).sessionAttr("User", learner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reply").value("I can see a bird."));
        mvc.perform(post("/api/chat").contentType(APPLICATION_JSON)
                        .content(input.replace("\"assistant\"", "\"system\"")).sessionAttr("User", learner))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rendersTeachingToolsAndTheLecturersOverview() throws Exception {
        Date now = new Date();
        when(teacherDashboard.load(12L, true)).thenReturn(new Overview(5, 8, 11, 75,
                List.of(new Student("Sample learner", List.of(
                        new StudentCourse(15L, "Business English", 2, 3, 1, 2, 60)))),
                List.of(new Activity("Business English", null, now),
                        new Activity("Business English", "A student", now),
                        new Activity("Everyday Conversation", null, now)),
                List.of(new CourseStatistics(15L, "Business English", 4, 1, 45))));

        mvc.perform(get("/MainUI").param("period", "month").param("lang", "en")
                        .sessionAttr("User", user("lecturer")))
                .andExpect(status().isOk())
                .andExpect(view().name("MainUI/TeacherDashboard"))
                .andExpect(content().string(containsString("Welcome back,")))
                .andExpect(content().string(containsString("75%")))
                .andExpect(content().string(containsString("1 student across your courses")))
                .andExpect(content().string(containsString("2/3 lessons completed")))
                .andExpect(content().string(containsString("1/2 tests submitted")))
                .andExpect(content().string(containsString("Course created · Business English")))
                .andExpect(content().string(containsString("href=\"#analytics\"")))
                .andExpect(content().string(containsString("action=\"/MainUI#analytics\"")))
                .andExpect(content().string(containsString("Average Progress")))
                .andExpect(content().string(containsString("45%")))
                .andExpect(content().string(containsString("/MainUI/CourseStudio/15?tab=results")))
                .andExpect(content().string(containsString("/MainUI/ManageCourse")))
                .andExpect(content().string(containsString("/MainUI/Translate")))
                .andExpect(content().string(containsString("data-translation-url=\"/MainUI/CheckVocab/translation\"")))
                .andExpect(content().string(containsString("/Img/teacher-dashboard-books.webp")));
    }

    @Test
    void aggregatesDistinctEnrollmentsAndAverageProgressPerCourseForTheSelectedPeriod() {
        var mongo = mock(MongoTemplate.class);
        var service = new TeacherDashboardService(mongo);
        var now = Instant.now();
        var today = Date.from(now);
        var older = Date.from(now.minus(90, ChronoUnit.DAYS));
        when(mongo.find(any(Query.class), eq(Document.class), eq("course"))).thenReturn(List.of(
                new Document("_id", 15L).append("courseName", "Business English"),
                new Document("_id", 16L).append("courseName", "Travel English")));
        when(mongo.find(any(Query.class), eq(Document.class), eq("user"))).thenReturn(List.of(
                new Document("_id", 21L).append("userName", "First"),
                new Document("_id", 22L).append("userName", "Second")));
        when(mongo.find(any(Query.class), eq(Document.class), eq("session"))).thenReturn(List.of(
                new Document("_id", 31L).append("courseId", 15L),
                new Document("_id", 32L).append("courseId", 15L)));
        when(mongo.find(any(Query.class), eq(Document.class), eq("progress"))).thenReturn(List.of(
                new Document("courseId", 15L).append("userId", 21L).append("dateStarted", today)
                        .append("completedSessionIds", List.of(31L)),
                new Document("courseId", 15L).append("userId", 21L).append("dateStarted", today)
                        .append("completedSessionIds", List.of(31L, 99L)),
                new Document("courseId", 15L).append("userId", 22L).append("dateStarted", older)
                        .append("dateCompleted", older)));

        var empty = new CourseStatistics(16L, "Travel English", 0, 0, null);
        assertThat(service.load(12L, true).courseStatistics())
                .containsExactly(new CourseStatistics(15L, "Business English", 1, 0, 50), empty);
        assertThat(service.load(12L, false).courseStatistics())
                .containsExactly(new CourseStatistics(15L, "Business English", 2, 1, 75), empty);
    }

    @Test
    void rendersTheLearnerDashboardAndRedirectsSignedOutVisitors() throws Exception {
        when(learnerDashboard.load(12L)).thenReturn(new LearnerDashboardService.Overview(2, 3, 1, 60,
                List.of(new LearnerDashboardService.RecentCourse(15L, "Business English", 60, new Date()))));
        mvc.perform(get("/MainUI").sessionAttr("User", user("learner")))
                .andExpect(status().isOk())
                .andExpect(view().name("MainUI/MainUI"))
                .andExpect(content().string(containsString("data-translation-url=\"/MainUI/CheckVocab/translation\"")))
                .andExpect(content().string(containsString("lang=\"vi\"")))
                .andExpect(content().string(containsString("Chào mừng bạn trở lại, Teacher!")))
                .andExpect(content().string(containsString("Tham gia khóa học")))
                .andExpect(content().string(containsString("/MainUI/ViewEnrolledCourse")))
                .andExpect(content().string(containsString("/MainUI/FormLec")))
                .andExpect(content().string(containsString("Tiến độ tổng thể")))
                .andExpect(content().string(containsString("/MainUI/ViewEnrolledCourseDetails?courseId=15")))
                .andExpect(content().string(containsString("Business English · 60%")));
        mvc.perform(get("/MainUI"))
                .andExpect(redirectedUrl("/User/LogIn"));
        mvc.perform(get("/MainUI").sessionAttr("User", user("admin")))
                .andExpect(redirectedUrl("/MainUI/ManageAccount"));
        verifyNoInteractions(teacherDashboard);
    }

    @Test
    void switchesTheDashboardLanguageAndRemembersItOnTheNextVisit() throws Exception {
        when(learnerDashboard.load(12L)).thenReturn(LearnerDashboardService.Overview.empty());
        User learner = user("learner");
        Cookie english = mvc.perform(get("/MainUI").param("lang", "en").sessionAttr("User", learner))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("lang=\"en\"")))
                .andExpect(content().string(containsString("Object Recognition")))
                .andExpect(content().string(containsString("Join a Course")))
                .andReturn().getResponse().getCookie("engmaster-language");
        mvc.perform(get("/MainUI").cookie(english).sessionAttr("User", learner))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Welcome back, Teacher!")));
        mvc.perform(get("/MainUI").param("lang", "vi").cookie(english).sessionAttr("User", learner))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nhận diện đồ vật")));
    }

    @Test
    void usesTheSameLanguagePreferenceAcrossAllThreeRoles() throws Exception {
        when(adminAccounts.overview()).thenReturn(new AdminAccounts.Overview(List.of(), 0, 0, 0));
        Cookie english = mvc.perform(get("/MainUI/ManageAccount").queryParam("lang", "en")
                        .sessionAttr("User", user("admin")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Account Management")))
                .andExpect(content().string(containsString("href=\"/MainUI/ManageAccount?lang=vi\"")))
                .andReturn().getResponse().getCookie("engmaster-language");
        mvc.perform(get("/MainUI/CourseStudio").queryParam("tab", "overview").cookie(english)
                        .sessionAttr("User", user("lecturer")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Create course")))
                .andExpect(content().string(containsString("href=\"/MainUI/CourseStudio?tab=overview&amp;lang=vi\"")));
        mvc.perform(get("/MainUI/CheckGrammar").cookie(english).sessionAttr("User", user("learner")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Grammar Check")));
        for (var page : Map.of("FormLec", "Apply to Become a Lecturer", "ImageDetection", "Object Recognition",
                "ViewTest", "English Test", "ViewScore", "Test Results", "Translate", "Swap languages").entrySet()) {
            mvc.perform(get("/MainUI/" + page.getKey()).cookie(english).sessionAttr("User", user("learner")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(page.getValue())))
                    .andExpect(content().string(containsString("href=\"/MainUI/" + page.getKey() + "?lang=vi\"")));
        }
        mvc.perform(get("/MainUI/ManageAccount").sessionAttr("User", user("admin")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Quản lý tài khoản")))
                .andExpect(content().string(containsString("Tổng số tài khoản")));
        mvc.perform(get("/MainUI/ChatAI").queryParam("lang", "vi").cookie(english)
                        .sessionAttr("User", user("learner")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("ui-language-switch"))))
                .andExpect(cookie().doesNotExist("engmaster-language"));
    }

    @Test
    void looksUpVietnameseMeaningsAndRecognizesInflections() throws Exception {
        String endpoint = "/MainUI/CheckVocab/translation";
        User learner = user("learner");
        mvc.perform(get(endpoint).param("word", " Hello ").sessionAttr("User", learner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headword").value("hello"))
                .andExpect(jsonPath("$.phonetics[0]").isNotEmpty())
                .andExpect(jsonPath("$.meanings[*].text").value(hasItem(containsString("xin chào"))));
        mvc.perform(get(endpoint).param("word", "bank").sessionAttr("User", learner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meanings[*].text").value(hasItem(containsString("ngân hàng"))));
        mvc.perform(get(endpoint).param("word", "ran").sessionAttr("User", learner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headword").value("run"))
                .andExpect(jsonPath("$.phonetics").isEmpty());
        mvc.perform(get(endpoint).param("word", "zzengmasterunknownzz").sessionAttr("User", learner))
                .andExpect(status().isNotFound());
        mvc.perform(get(endpoint).param("word", " ").sessionAttr("User", learner))
                .andExpect(status().isBadRequest());
        mvc.perform(get(endpoint).param("word", "hello"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/MainUI/CheckVocab"))
                .andExpect(redirectedUrl("/MainUI?lookup=vocab"));
    }

    @Test
    void opensOneTranslatorAndReturnsAResultForSignedInUsers() throws Exception {
        User learner = user("learner");
        mvc.perform(get("/MainUI/VoiceToText")).andExpect(redirectedUrl("/MainUI/Translate"));
        mvc.perform(get("/MainUI/TextToVoice")).andExpect(redirectedUrl("/MainUI/Translate"));
        mvc.perform(get("/MainUI/Translate")).andExpect(redirectedUrl("/User/LogIn"));
        mvc.perform(get("/MainUI/Translate").sessionAttr("User", learner))
                .andExpect(status().isOk())
                .andExpect(view().name("MainUI/Translate"))
                .andExpect(content().string(containsString("data-endpoint=\"/MainUI/Translate/result\"")))
                .andExpect(content().string(containsString("data-speech=\"ja-JP\"")));
        when(translations.translate("Hello!", "en", "vi")).thenReturn("Xin chào!");
        String endpoint = "/MainUI/Translate/result";
        String input = """
                {"text":"Hello!","source":"en","target":"vi"}
                """;
        mvc.perform(post(endpoint).contentType(APPLICATION_JSON).content(input).sessionAttr("User", learner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.translation").value("Xin chào!"));
        mvc.perform(post(endpoint).contentType(APPLICATION_JSON).content(input))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(endpoint).contentType(APPLICATION_JSON)
                        .content(input.replace("\"vi\"", "\"invalid\"")).sessionAttr("User", learner))
                .andExpect(status().isBadRequest());
        when(translations.translate("Hello!", "en", "vi")).thenThrow(new TranslationService.QuotaExceeded());
        mvc.perform(post(endpoint).contentType(APPLICATION_JSON).content(input).sessionAttr("User", learner))
                .andExpect(status().isTooManyRequests());
    }

    private static User user(String role) {
        User user = new User();
        user.setId(12L);
        user.setUserName("Teacher");
        user.setRole(role);
        return user;
    }
}
