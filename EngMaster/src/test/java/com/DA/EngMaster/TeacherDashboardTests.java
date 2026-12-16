package com.DA.EngMaster;

import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Repository.UserRepository;
import com.DA.EngMaster.Models.ChatRequest;
import com.DA.EngMaster.Models.ChatResponse;
import com.DA.EngMaster.Services.ChatAIService;
import com.DA.EngMaster.Services.LearnerDashboardService;
import com.DA.EngMaster.Services.TeacherDashboardService;
import com.DA.EngMaster.Services.TeacherDashboardService.Activity;
import com.DA.EngMaster.Services.TeacherDashboardService.Overview;
import com.DA.EngMaster.Services.TeacherDashboardService.Student;
import com.DA.EngMaster.Services.TeacherDashboardService.StudentCourse;
import com.DA.EngMaster.Services.TranslationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
                List.of(new Activity("Course created · Business English", now),
                        new Activity("A student enrolled in Business English", now),
                        new Activity("Course created · Everyday Conversation", now))));

        mvc.perform(get("/MainUI").param("period", "month")
                        .sessionAttr("User", user("lecturer")))
                .andExpect(status().isOk())
                .andExpect(view().name("MainUI/TeacherDashboard"))
                .andExpect(content().string(containsString("Welcome back,")))
                .andExpect(content().string(containsString("75%")))
                .andExpect(content().string(containsString("1 student across your courses")))
                .andExpect(content().string(containsString("2/3 lessons completed")))
                .andExpect(content().string(containsString("1/2 tests submitted")))
                .andExpect(content().string(containsString("Course created · Business English")))
                .andExpect(content().string(containsString("/MainUI/ManageCourse")))
                .andExpect(content().string(containsString("/MainUI/Translate")))
                .andExpect(content().string(containsString("data-translation-url=\"/MainUI/CheckVocab/translation\"")))
                .andExpect(content().string(containsString("/Img/teacher-dashboard-books.webp")));
    }

    @Test
    void rendersTheLearnerDashboardAndRedirectsSignedOutVisitors() throws Exception {
        when(learnerDashboard.load(12L)).thenReturn(new LearnerDashboardService.Overview(2, 3, 1, 60,
                List.of(new LearnerDashboardService.RecentCourse(15L, "Business English", 60, new Date()))));
        mvc.perform(get("/MainUI").sessionAttr("User", user("learner")))
                .andExpect(status().isOk())
                .andExpect(view().name("MainUI/MainUI"))
                .andExpect(content().string(containsString("data-translation-url=\"/MainUI/CheckVocab/translation\"")))
                .andExpect(content().string(containsString("Welcome back,")))
                .andExpect(content().string(containsString("Join a Course")))
                .andExpect(content().string(containsString("/MainUI/ViewEnrolledCourse")))
                .andExpect(content().string(containsString("/MainUI/FormLec")))
                .andExpect(content().string(containsString("Overall Progress")))
                .andExpect(content().string(containsString("/MainUI/ViewEnrolledCourseDetails?courseId=15")))
                .andExpect(content().string(containsString("Business English · 60%")));
        mvc.perform(get("/MainUI"))
                .andExpect(redirectedUrl("/User/LogIn"));
        mvc.perform(get("/MainUI").sessionAttr("User", user("admin")))
                .andExpect(redirectedUrl("/MainUI/ManageAccount"));
        verifyNoInteractions(teacherDashboard);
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
