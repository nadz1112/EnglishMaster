package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Repository.UserRepository;
import com.DA.EngMaster.Services.ChatAIService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.data.mongodb.uri=mongodb://localhost:27017",
        "spring.data.mongodb.auto-index-creation=false"
})
@AutoConfigureMockMvc
class ChatAIControllerTests {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private ChatAIService chatAIService;

    @MockBean
    private UserRepository users;

    @Test
    void restrictsChatEndpointsToLearnersAndLecturers() throws Exception {
        User admin = userWithRole(1L, "admin");
        User learner = userWithRole(2L, "learner");
        User lecturer = userWithRole(3L, "lecturer");
        when(users.findSessionStateById(2L)).thenReturn(Optional.of(learner));
        when(users.findSessionStateById(3L)).thenReturn(Optional.of(lecturer));
        when(chatAIService.listRecent(2L, null)).thenReturn(List.of());
        when(chatAIService.listRecent(3L, null)).thenReturn(List.of());

        mvc.perform(get("/api/chat/conversations")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/chat/conversations").sessionAttr("User", admin)).andExpect(status().isForbidden());
        mvc.perform(post("/api/chat").sessionAttr("User", admin).contentType(APPLICATION_JSON)
                .content("{\"message\":\"hello\"}")).andExpect(status().isForbidden());
        mvc.perform(get("/MainUI/ChatAI").sessionAttr("User", admin)).andExpect(redirectedUrl("/MainUI"));

        mvc.perform(get("/api/chat/conversations").sessionAttr("User", learner)).andExpect(status().isOk());
        mvc.perform(get("/api/chat/conversations").sessionAttr("User", lecturer)).andExpect(status().isOk());
        mvc.perform(post("/api/chat").sessionAttr("User", learner).contentType(APPLICATION_JSON)
                .content("{\"message\":\"   \"}")).andExpect(status().isBadRequest());
    }

    private static User userWithRole(Long id, String role) {
        User u = new User();
        u.setId(id);
        u.setUserName("user-" + role);
        u.setRole(role);
        return u;
    }
}
