package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Repository.UserRepository;
import com.DA.EngMaster.Services.ExploreCourseService;
import com.DA.EngMaster.Services.PersonalVocabService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.data.mongodb.uri=mongodb://localhost:27017",
        "spring.data.mongodb.auto-index-creation=false"
})
@AutoConfigureMockMvc
class SecurityAndAuthFixesTests {

    private static HttpServer aiStub;
    private static final AtomicReference<String> receivedAiKey = new AtomicReference<>();

    @DynamicPropertySource
    static void registerAiProps(DynamicPropertyRegistry registry) throws IOException {
        aiStub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        aiStub.createContext("/api/topics", exchange -> {
            receivedAiKey.set(exchange.getRequestHeaders().getFirst("X-AI-Service-Key"));
            byte[] body = "{\"success\":true,\"topics\":[]}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        aiStub.createContext("/api/detect", exchange -> {
            receivedAiKey.set(exchange.getRequestHeaders().getFirst("X-AI-Service-Key"));
            byte[] body = "{\"success\":true,\"vocabulary\":[],\"detections\":[],\"grouped_by_topic\":[]}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        aiStub.start();
        registry.add("ai.service.url", () -> "http://127.0.0.1:" + aiStub.getAddress().getPort());
        registry.add("ai.service.key", () -> "test-shared-secret");
    }

    @AfterAll
    static void stopAiStub() {
        if (aiStub != null) {
            aiStub.stop(0);
        }
    }

    @Autowired
    private MockMvc mvc;

    @MockBean
    private UserRepository users;

    @MockBean
    private ExploreCourseService exploreCourseService;

    @MockBean
    private PersonalVocabService personalVocabService;

    private User learner;
    private User lecturer;
    private User admin;

    @BeforeEach
    void setUp() {
        learner = user(101L, "learner");
        lecturer = user(102L, "lecturer");
        admin = user(103L, "admin");
        when(users.findSessionStateById(101L)).thenReturn(Optional.of(learner));
        when(users.findSessionStateById(102L)).thenReturn(Optional.of(lecturer));
    }

    @Test
    void signUpRendersRegistrationPanelAndValidatesInputsAndDuplicates() throws Exception {
        mvc.perform(get("/User/SignUp"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("container active")));

        mvc.perform(post("/User/SignUp")
                        .param("userName", "")
                        .param("email", "")
                        .param("passWord", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("container active")))
                .andExpect(content().string(containsString("Vui lòng nhập đầy đủ")));

        mvc.perform(post("/User/SignUp")
                        .param("userName", "valid_user")
                        .param("email", "user@com")
                        .param("passWord", "123456"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Định dạng email không hợp lệ")));

        mvc.perform(post("/User/SignUp")
                        .param("userName", "valid_user")
                        .param("email", "valid@example.com")
                        .param("passWord", "123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mật khẩu phải từ 6 đến 128 ký tự")));

        mvc.perform(post("/User/SignUp")
                        .param("userName", "bad user!")
                        .param("email", "valid@example.com")
                        .param("passWord", "123456"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tên đăng nhập")));

        when(users.existsByUserNameIgnoreCase("dup_user")).thenReturn(true);
        mvc.perform(post("/User/SignUp")
                        .param("userName", "dup_user")
                        .param("email", "dup@example.com")
                        .param("passWord", "123456"))
                .andExpect(redirectedUrl("/User/SignUp"))
                .andExpect(flash().attributeExists("errorMsg"));

        when(users.existsByUserNameIgnoreCase("dup_email")).thenReturn(false);
        when(users.existsByEmailIgnoreCase("used@example.com")).thenReturn(true);
        mvc.perform(post("/User/SignUp")
                        .param("userName", "dup_email")
                        .param("email", "used@example.com")
                        .param("passWord", "123456"))
                .andExpect(redirectedUrl("/User/SignUp"))
                .andExpect(flash().attributeExists("errorMsg"));

        verify(users, never()).save(any(User.class));

        when(users.existsByUserNameIgnoreCase("new_learner")).thenReturn(false);
        when(users.existsByEmailIgnoreCase("new_learner@example.com")).thenReturn(false);
        mvc.perform(post("/User/SignUp")
                        .param("userName", "new_learner")
                        .param("email", "new_learner@example.com")
                        .param("passWord", "123456"))
                .andExpect(redirectedUrl("/User/LogIn"))
                .andExpect(flash().attributeExists("successMsg"));

        verify(users).save(any(User.class));
    }

    @Test
    void legacyCourseCrudEndpointsRequireAuthenticatedLecturer() throws Exception {
        List<MockHttpServletRequestBuilder> requests = List.of(
                get("/LoadCourse"),
                get("/EditCourse/1"),
                put("/UpdateCourse").contentType(APPLICATION_JSON).content("{\"id\":1,\"courseName\":\"X\"}"),
                post("/AddSession").contentType(APPLICATION_JSON).content("{\"sessionName\":\"S1\"}"),
                put("/EditSession").contentType(APPLICATION_JSON).content("{\"id\":1,\"sessionName\":\"S1\"}"),
                get("/OpenEditSessionDetail/1"),
                delete("/Delsession/1"),
                post("/Addvocab").contentType(APPLICATION_JSON).content("{\"vocabulary\":\"hi\"}"),
                post("/Addgrammar").contentType(APPLICATION_JSON).content("{\"grammarname\":\"g\"}"),
                put("/Editvocab").contentType(APPLICATION_JSON).content("{\"id\":1,\"vocabulary\":\"hi\"}"),
                put("/Editgrammar").contentType(APPLICATION_JSON).content("{\"id\":1,\"grammarname\":\"g\"}"),
                delete("/Delvocab/1"),
                delete("/Delgrammar/1"),
                post("/AddTest").contentType(APPLICATION_JSON).content("{\"testName\":\"T1\"}"),
                put("/EditTest").contentType(APPLICATION_JSON).content("{\"id\":1,\"testName\":\"T1\"}"),
                delete("/Deltest/1"),
                get("/OpenEditTestDetail/1"),
                post("/Addquizz").contentType(APPLICATION_JSON).content("{\"title\":\"Q1\"}"),
                put("/Editquizz").contentType(APPLICATION_JSON).content("{\"id\":1,\"title\":\"Q1\"}"),
                delete("/Delquizz/1")
        );

        for (MockHttpServletRequestBuilder req : requests) {
            mvc.perform(req).andExpect(status().isUnauthorized());
        }

        List<MockHttpServletRequestBuilder> learnerAndAdminRequests = List.of(
                get("/LoadCourse"),
                get("/EditCourse/1"),
                put("/UpdateCourse").contentType(APPLICATION_JSON).content("{\"id\":1,\"courseName\":\"X\"}"),
                post("/AddSession").contentType(APPLICATION_JSON).content("{\"sessionName\":\"S1\"}"),
                put("/EditSession").contentType(APPLICATION_JSON).content("{\"id\":1,\"sessionName\":\"S1\"}"),
                get("/OpenEditSessionDetail/1"),
                delete("/Delsession/1"),
                post("/Addvocab").contentType(APPLICATION_JSON).content("{\"vocabulary\":\"hi\"}"),
                post("/Addgrammar").contentType(APPLICATION_JSON).content("{\"grammarname\":\"g\"}"),
                put("/Editvocab").contentType(APPLICATION_JSON).content("{\"id\":1,\"vocabulary\":\"hi\"}"),
                put("/Editgrammar").contentType(APPLICATION_JSON).content("{\"id\":1,\"grammarname\":\"g\"}"),
                delete("/Delvocab/1"),
                delete("/Delgrammar/1"),
                post("/AddTest").contentType(APPLICATION_JSON).content("{\"testName\":\"T1\"}"),
                put("/EditTest").contentType(APPLICATION_JSON).content("{\"id\":1,\"testName\":\"T1\"}"),
                delete("/Deltest/1"),
                get("/OpenEditTestDetail/1"),
                post("/Addquizz").contentType(APPLICATION_JSON).content("{\"title\":\"Q1\"}"),
                put("/Editquizz").contentType(APPLICATION_JSON).content("{\"id\":1,\"title\":\"Q1\"}"),
                delete("/Delquizz/1")
        );
        for (MockHttpServletRequestBuilder req : learnerAndAdminRequests) {
            mvc.perform(req.sessionAttr("User", learner)).andExpect(status().isForbidden());
        }

        List<MockHttpServletRequestBuilder> adminRequests = List.of(
                get("/LoadCourse"),
                get("/EditCourse/1"),
                put("/UpdateCourse").contentType(APPLICATION_JSON).content("{\"id\":1,\"courseName\":\"X\"}"),
                post("/AddSession").contentType(APPLICATION_JSON).content("{\"sessionName\":\"S1\"}"),
                put("/EditSession").contentType(APPLICATION_JSON).content("{\"id\":1,\"sessionName\":\"S1\"}"),
                get("/OpenEditSessionDetail/1"),
                delete("/Delsession/1"),
                post("/Addvocab").contentType(APPLICATION_JSON).content("{\"vocabulary\":\"hi\"}"),
                post("/Addgrammar").contentType(APPLICATION_JSON).content("{\"grammarname\":\"g\"}"),
                put("/Editvocab").contentType(APPLICATION_JSON).content("{\"id\":1,\"vocabulary\":\"hi\"}"),
                put("/Editgrammar").contentType(APPLICATION_JSON).content("{\"id\":1,\"grammarname\":\"g\"}"),
                delete("/Delvocab/1"),
                delete("/Delgrammar/1"),
                post("/AddTest").contentType(APPLICATION_JSON).content("{\"testName\":\"T1\"}"),
                put("/EditTest").contentType(APPLICATION_JSON).content("{\"id\":1,\"testName\":\"T1\"}"),
                delete("/Deltest/1"),
                get("/OpenEditTestDetail/1"),
                post("/Addquizz").contentType(APPLICATION_JSON).content("{\"title\":\"Q1\"}"),
                put("/Editquizz").contentType(APPLICATION_JSON).content("{\"id\":1,\"title\":\"Q1\"}"),
                delete("/Delquizz/1")
        );
        for (MockHttpServletRequestBuilder req : adminRequests) {
            mvc.perform(req.sessionAttr("User", admin)).andExpect(status().isForbidden());
        }
    }

    @Test
    void enforcesRbacAcrossGrammarScoreCoursesAndTests() throws Exception {
        // Guest guards
        mvc.perform(get("/MainUI/CheckGrammar")).andExpect(redirectedUrl("/User/LogIn"));
        mvc.perform(get("/MainUI/ViewScore")).andExpect(redirectedUrl("/User/LogIn"));
        mvc.perform(get("/LoadAllCourse")).andExpect(status().isUnauthorized());
        mvc.perform(get("/LoadSelectedCourse/1")).andExpect(status().isUnauthorized());
        mvc.perform(post("/EnrollInCourse/1")).andExpect(status().isUnauthorized());

        // CheckGrammar is allowed for all signed-in roles
        mvc.perform(get("/MainUI/CheckGrammar").sessionAttr("User", learner)).andExpect(status().isOk());
        mvc.perform(get("/MainUI/CheckGrammar").sessionAttr("User", lecturer)).andExpect(status().isOk());
        mvc.perform(get("/MainUI/CheckGrammar").sessionAttr("User", admin)).andExpect(status().isOk());

        // Admin blocked from course browse & all learner study/assessment routes
        mvc.perform(get("/MainUI/ViewCourse").sessionAttr("User", admin)).andExpect(status().isForbidden());
        mvc.perform(get("/MainUI/ViewCourseDetails").param("courseId", "1").sessionAttr("User", admin))
                .andExpect(status().isForbidden());
        mvc.perform(get("/MainUI/ViewEnrolledCourse").sessionAttr("User", admin)).andExpect(status().isForbidden());
        mvc.perform(get("/MainUI/ViewEnrolledCourseDetails").param("courseId", "1").sessionAttr("User", admin))
                .andExpect(status().isForbidden());
        mvc.perform(get("/MainUI/ViewTest").sessionAttr("User", admin)).andExpect(status().isForbidden());
        mvc.perform(get("/MainUI/ViewScore").sessionAttr("User", admin)).andExpect(status().isForbidden());
        mvc.perform(get("/MainUI/FlashCard").param("courseId", "1").param("lessonId", "1").sessionAttr("User", admin))
                .andExpect(status().isForbidden());
        mvc.perform(get("/LoadAllCourse").sessionAttr("User", admin)).andExpect(status().isForbidden());
        mvc.perform(get("/LoadSelectedCourse/1").sessionAttr("User", admin)).andExpect(status().isForbidden());
        mvc.perform(get("/LoadEnrolledCourse").sessionAttr("User", admin)).andExpect(status().isForbidden());
        mvc.perform(post("/EnrollInCourse/1").sessionAttr("User", admin)).andExpect(status().isForbidden());

        // Lecturer can browse catalog, but is blocked from learner-only enrolled/test/score/enroll routes
        when(exploreCourseService.load(eq(102L), any())).thenReturn(new ExploreCourseService.Catalog(
                List.of(), null, List.of(), List.of("A1"), List.of("easy"), 0, 0, 0));
        mvc.perform(get("/MainUI/ViewCourse").sessionAttr("User", lecturer)).andExpect(status().isOk());
        mvc.perform(get("/MainUI/ViewEnrolledCourse").sessionAttr("User", lecturer)).andExpect(status().isForbidden());
        mvc.perform(get("/MainUI/ViewEnrolledCourseDetails").param("courseId", "1").sessionAttr("User", lecturer))
                .andExpect(status().isForbidden());
        mvc.perform(get("/MainUI/ViewTest").sessionAttr("User", lecturer)).andExpect(status().isForbidden());
        mvc.perform(get("/MainUI/ViewScore").sessionAttr("User", lecturer)).andExpect(status().isForbidden());
        mvc.perform(post("/EnrollInCourse/1").sessionAttr("User", lecturer)).andExpect(status().isForbidden());
        mvc.perform(post("/MainUI/ViewCourseDetails/enroll").param("courseId", "1").sessionAttr("User", lecturer))
                .andExpect(status().isForbidden());
    }

    @Test
    void imageDetectionForwardsSharedServiceKeyToFlask() throws Exception {
        when(personalVocabService.getSavedWordsLowercase(101L)).thenReturn(Set.of());

        receivedAiKey.set(null);
        mvc.perform(get("/MainUI/api/topics").sessionAttr("User", learner))
                .andExpect(status().isOk());
        assertThat(receivedAiKey.get()).isEqualTo("test-shared-secret");

        receivedAiKey.set(null);
        mvc.perform(post("/MainUI/api/detect").sessionAttr("User", learner)
                        .contentType(APPLICATION_JSON)
                        .content("{\"image\":\"data:image/png;base64,iVBORw0KGgo=\"}"))
                .andExpect(status().isOk());
        assertThat(receivedAiKey.get()).isEqualTo("test-shared-secret");
    }

    private static User user(Long id, String role) {
        User u = new User();
        u.setId(id);
        u.setUserName("user-" + role);
        u.setRole(role);
        return u;
    }
}
