package com.neuralnexus.briefready;

import com.neuralnexus.briefready.service.LlmClientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BriefControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LlmClientService llmClientService;

    @Test
    void healthAndStaticRoutesReturnOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.maxRequestLength").value(5000));

        mockMvc.perform(get("/index.html")).andExpect(status().isOk());
        mockMvc.perform(get("/workspace")).andExpect(status().isOk());
        mockMvc.perform(get("/how-it-works")).andExpect(status().isOk());
    }

    @Test
    void analyzeValidatesEmptyLongAndMalformedJson() throws Exception {
        // Empty input
        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", not(blankOrNullString())));

        // Over 5000 chars
        String tooLong = "a".repeat(5001);
        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("5000")));

        // Malformed JSON
        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Malformed JSON")));
    }

    @Test
    void analyzeFallsBackGracefullyWhenLlmApiFails() throws Exception {
        when(llmClientService.isEnabled()).thenReturn(true);
        when(llmClientService.getProviderName()).thenReturn("gemini");
        when(llmClientService.analyzeRequest(anyString(), anyString()))
                .thenThrow(new IllegalStateException("Simulated LLM HTTP 503"));

        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Build a modern website quickly.\",\"language\":\"en\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("deterministic"))
                .andExpect(jsonPath("$.fallbackReason", containsString("Simulated LLM HTTP 503")))
                .andExpect(jsonPath("$.stats.confirmedCount", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.stats.unclearCount", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.brief.features").value("To be confirmed"));
    }

    @Test
    void analyzeAndChatSupportTamilWhilePreservingQuotes() throws Exception {
        when(llmClientService.isEnabled()).thenReturn(false);

        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Build a modern website quickly.\",\"language\":\"ta\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.language").value("ta"))
                .andExpect(jsonPath("$.items[?(@.label=='Confirmed')].quote", hasItem("website")))
                .andExpect(jsonPath("$.items[?(@.label=='Unclear')].quote", hasItems("modern", "quickly")))
                .andExpect(jsonPath("$.items[?(@.label=='Unclear')].reason", hasItem(containsString("வேறுபடும்"))));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Translate questions to Tamil\",\"targetLanguage\":\"ta\",\"context\":{\"questions\":[{\"priority\":\"High\",\"question\":\"How many pages or screens do you need?\"}]}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detectedLanguage").value("ta"))
                .andExpect(jsonPath("$.reply", containsString("வணக்கம்")));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Questions in Tanglish\",\"targetLanguage\":\"tanglish\",\"context\":{\"questions\":[{\"priority\":\"High\",\"question\":\"How many pages or screens do you need?\"}]}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detectedLanguage").value("tanglish"))
                .andExpect(jsonPath("$.reply", containsString("Vanakkam")));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"கேள்விகளைத் தமிழில் தருக\",\"targetLanguage\":\"ta\",\"context\":{\"originalText\":\"Build a website\",\"questions\":[{\"priority\":\"High\",\"question\":\"How many pages or screens do you need?\"}]}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detectedLanguage").value("ta"))
                .andExpect(jsonPath("$.reply", containsString("வணக்கம்")));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"hi\",\"targetLanguage\":\"en\",\"context\":{}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply", containsString("Analyse Request")));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", not(blankOrNullString())));
    }

    @Test
    void analyzeFallsBackOnInvalidAiJsonResponse() throws Exception {
        when(llmClientService.isEnabled()).thenReturn(true);
        when(llmClientService.getProviderName()).thenReturn("openai");
        when(llmClientService.analyzeRequest(anyString(), anyString()))
                .thenThrow(new com.fasterxml.jackson.core.JsonParseException(null, "Unexpected character in AI JSON"));

        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Create a portfolio website with 3 pages using React. Include an about section and project gallery.\",\"language\":\"en\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("deterministic"))
                .andExpect(jsonPath("$.fallbackReason", containsString("Unexpected character")))
                .andExpect(jsonPath("$.brief.constraints", containsString("React")))
                .andExpect(jsonPath("$.brief.features", containsString("about section")));
    }
}
