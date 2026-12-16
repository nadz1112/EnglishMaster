package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Repository.UserRepository;
import com.DA.EngMaster.Services.PersonalVocabService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.data.mongodb.uri=mongodb://localhost:27017",
        "spring.data.mongodb.auto-index-creation=false"
})
@AutoConfigureMockMvc
class ImageDetectionControllerTests {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private PersonalVocabService personalVocabService;

    @MockBean
    private UserRepository users;

    @Test
    void restrictsDetectionEndpointsToLearnersAndRejectsEmptyImage() throws Exception {
        User learner = user(10L, "learner");
        User lecturer = user(11L, "lecturer");
        User admin = user(12L, "admin");
        when(users.findSessionStateById(10L)).thenReturn(Optional.of(learner));
        when(users.findSessionStateById(11L)).thenReturn(Optional.of(lecturer));

        mvc.perform(get("/MainUI/ImageDetection")).andExpect(redirectedUrl("/User/LogIn"));
        mvc.perform(get("/MainUI/ImageDetection").sessionAttr("User", lecturer)).andExpect(redirectedUrl("/MainUI"));
        mvc.perform(get("/MainUI/ImageDetection").sessionAttr("User", admin)).andExpect(redirectedUrl("/MainUI"));
        mvc.perform(get("/MainUI/ImageDetection").sessionAttr("User", learner))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-mode=\"custom\"")))
                .andExpect(content().string(containsString("YOLOv8 Custom")));

        mvc.perform(get("/MainUI/api/model-info")).andExpect(status().isUnauthorized());
        mvc.perform(get("/MainUI/api/model-info").sessionAttr("User", lecturer)).andExpect(status().isForbidden());
        mvc.perform(get("/MainUI/api/model-info").sessionAttr("User", admin)).andExpect(status().isForbidden());

        mvc.perform(post("/MainUI/api/detect").contentType(APPLICATION_JSON).content("{\"image\":\"x\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/MainUI/api/detect").sessionAttr("User", lecturer).contentType(APPLICATION_JSON).content("{\"image\":\"x\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/MainUI/api/detect").sessionAttr("User", learner).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    private static User user(Long id, String role) {
        User u = new User();
        u.setId(id);
        u.setUserName("user-" + role);
        u.setRole(role);
        return u;
    }
}
