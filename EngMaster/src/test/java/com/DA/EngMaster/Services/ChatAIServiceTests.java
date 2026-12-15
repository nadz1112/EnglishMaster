package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.ChatConversation;
import com.DA.EngMaster.Models.ChatRequest;
import com.DA.EngMaster.Models.ChatResponse;
import com.DA.EngMaster.Repository.ChatConversationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ChatAIServiceTests {

    @Test
    void geminiServiceSendsSystemInstructionSummaryAndMultiTurnContents() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(requestTo("https://gemini.test/generate"))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.system_instruction.parts[0].text").value(org.hamcrest.Matchers.containsString("Past Simple summary")))
                .andExpect(jsonPath("$.contents.length()").value(3))
                .andExpect(jsonPath("$.contents[0].role").value("user"))
                .andExpect(jsonPath("$.contents[1].role").value("model"))
                .andExpect(jsonPath("$.contents[2].role").value("user"))
                .andExpect(jsonPath("$.contents[2].parts[0].text").value("Give 2 more examples"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"Here are 2 more examples."}]}}]}
                        """, MediaType.APPLICATION_JSON));

        GeminiService service = new GeminiService(restTemplate, "test-key", "https://gemini.test/generate");
        String reply = service.generateAnswer(List.of(
                new GeminiService.Turn("user", "Explain past simple"),
                new GeminiService.Turn("model", "Past simple describes finished actions."),
                new GeminiService.Turn("user", "Give 2 more examples")
        ), "Past Simple summary");

        assertThat(reply).isEqualTo("Here are 2 more examples.");
        server.verify();
    }

    @Test
    void continuesExistingSessionAndPersistsMessages() {
        GeminiService gemini = mock(GeminiService.class);
        ChatConversationRepository repo = mock(ChatConversationRepository.class);
        MongoTemplate mongo = mock(MongoTemplate.class);
        ChatAIService service = new ChatAIService(gemini, repo, mongo);

        when(gemini.generateAnswer(eq(List.of(new GeminiService.Turn("user", "What is a phrasal verb?"))), isNull()))
                .thenReturn("A phrasal verb combines a verb with a particle.");
        when(repo.save(any(ChatConversation.class))).thenAnswer(invocation -> {
            ChatConversation conv = invocation.getArgument(0);
            if (conv.getId() == null) conv.setId(55L);
            return conv;
        });

        ChatRequest firstReq = new ChatRequest();
        firstReq.setMessage("What is a phrasal verb?");
        ChatResponse firstRes = service.sendMessage(7L, firstReq);

        assertThat(firstRes.getConversationId()).isEqualTo(55L);
        assertThat(firstRes.getContextTurnsUsed()).isEqualTo(1);
        assertThat(firstRes.getUserMessage().getId()).isNotBlank();
        assertThat(firstRes.getAssistantMessage().getText()).contains("phrasal verb");

        ChatConversation existing = new ChatConversation();
        existing.setId(55L);
        existing.setUserId(7L);
        existing.setTitle("What is a phrasal verb?");
        existing.getMessages().add(firstRes.getUserMessage());
        existing.getMessages().add(firstRes.getAssistantMessage());
        when(repo.findByIdAndUserId(55L, 7L)).thenReturn(Optional.of(existing));
        when(gemini.generateAnswer(anyList(), isNull())).thenReturn("Examples: look up, give up.");

        ChatRequest followUp = new ChatRequest();
        followUp.setConversationId(55L);
        followUp.setMessage("Give me 2 examples");
        ChatResponse followRes = service.sendMessage(7L, followUp);

        assertThat(followRes.getConversationId()).isEqualTo(55L);
        assertThat(followRes.getContextTurnsUsed()).isEqualTo(3);
        assertThat(existing.getMessages()).hasSize(4);
        verify(gemini).generateAnswer(List.of(
                new GeminiService.Turn("user", "What is a phrasal verb?"),
                new GeminiService.Turn("model", "A phrasal verb combines a verb with a particle."),
                new GeminiService.Turn("user", "Give me 2 examples")
        ), null);
    }

    @Test
    void enforcesOwnershipAndUpdatesMetadata() {
        GeminiService gemini = mock(GeminiService.class);
        ChatConversationRepository repo = mock(ChatConversationRepository.class);
        MongoTemplate mongo = mock(MongoTemplate.class);
        ChatAIService service = new ChatAIService(gemini, repo, mongo);

        when(repo.findByIdAndUserId(99L, 8L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getConversation(8L, 99L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");

        ChatConversation owned = new ChatConversation();
        owned.setId(99L);
        owned.setUserId(7L);
        owned.setTitle("Old title");
        ChatConversation.Message msg = new ChatConversation.Message("m-1", "assistant", "Answer", null, "Answer", 1000L);
        owned.getMessages().add(msg);
        when(repo.findByIdAndUserId(99L, 7L)).thenReturn(Optional.of(owned));
        when(repo.save(any(ChatConversation.class))).thenAnswer(i -> i.getArgument(0));

        var renamed = service.renameConversation(7L, 99L, "  Grammar   Session  ");
        assertThat(renamed.title()).isEqualTo("Grammar Session");

        var updatedMsg = service.updateMessageMeta(7L, 99L, "m-1", true, "like");
        assertThat(updatedMsg.isSaved()).isTrue();
        assertThat(updatedMsg.getVote()).isEqualTo("like");

        when(repo.deleteByIdAndUserId(99L, 7L)).thenReturn(1L);
        service.deleteConversation(7L, 99L);
        verify(repo).deleteByIdAndUserId(99L, 7L);
    }
}
