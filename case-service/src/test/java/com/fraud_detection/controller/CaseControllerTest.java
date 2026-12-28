package com.fraud_detection.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.fraud_detection.dtos.DecisionRequest;
import com.fraud_detection.exception.CaseCannotBeDecided;
import com.fraud_detection.exception.CaseDoesNotExist;
import com.fraud_detection.security.SecurityConfig;
import com.fraud_detection.service.CaseReviewService;
import com.fraud_detection.service.CaseReviewService.Reviewer;

@WebMvcTest(controllers = CaseController.class, properties = "app.ingest.api-key=test-key")
@Import(SecurityConfig.class)
class CaseControllerTest {

    private static final String GOOD = "{\"decision\":\"REJECTED\",\"reason\":\"Customer denies it\",\"version\":0}";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private CaseReviewService review;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    // The most important rule of the project: the agent recommends, a human decides.
    @Test
    void theAgentCannotDecideOrReadCases() throws Exception {
        mvc.perform(decide(GOOD).with(login("AGENT"))).andExpect(status().isForbidden());
        mvc.perform(get("/cases/7").with(login("AGENT"))).andExpect(status().isForbidden());
        verifyNoInteractions(review);
    }

    @Test
    void anAdminCanReadButNotDecide() throws Exception {
        mvc.perform(decide(GOOD).with(login("ADMIN"))).andExpect(status().isForbidden());
        verifyNoInteractions(review);
        mvc.perform(get("/cases").with(login("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void nobodyGetsInWithoutAPass() throws Exception {
        mvc.perform(decide(GOOD)).andExpect(status().isUnauthorized());
        mvc.perform(decide(GOOD).header("X-API-Key", "test-key")).andExpect(status().isForbidden());
        verifyNoInteractions(review);
    }

    @Test
    void theReviewerComesFromTheToken() throws Exception {
        mvc.perform(decide(GOOD).with(login("ANALYST"))).andExpect(status().isNoContent());
        verify(review).decide(eq(7L), any(DecisionRequest.class), eq(new Reviewer("id-1", "asha", false)));

        mvc.perform(decide(GOOD).with(login("SUPERVISOR"))).andExpect(status().isNoContent());
        verify(review).decide(eq(7L), any(DecisionRequest.class), eq(new Reviewer("id-1", "asha", true)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"decision\":\"REJECTED\",\"reason\":\" \",\"version\":0}",
            "{\"decision\":\"REJECTED\",\"version\":0}",
            "{\"decision\":\"REJECTED\",\"reason\":\"x\"}",
            "{\"decision\":\"MAYBE\",\"reason\":\"x\",\"version\":0}" })
    void refusesABadRequest(String body) throws Exception {
        mvc.perform(decide(body).with(login("ANALYST"))).andExpect(status().isBadRequest());
        verifyNoInteractions(review);
    }

    @Test
    void explainsWhyADecisionWasRefused() throws Exception {
        doThrow(new CaseCannotBeDecided("already decided")).when(review).decide(any(), any(), any());
        mvc.perform(decide(GOOD).with(login("ANALYST"))).andExpect(status().isConflict());

        doThrow(new CaseDoesNotExist("no case")).when(review).decide(any(), any(), any());
        mvc.perform(decide(GOOD).with(login("ANALYST"))).andExpect(status().isNotFound());
    }

    private MockHttpServletRequestBuilder decide(String body) {
        return post("/cases/7/decision").contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private RequestPostProcessor login(String role) {
        return jwt().jwt(token -> token.subject("id-1").claim("preferred_username", "asha"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
