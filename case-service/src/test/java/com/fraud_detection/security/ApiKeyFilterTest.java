package com.fraud_detection.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

class ApiKeyFilterTest {

    private final ApiKeyFilter filter = new ApiKeyFilter("test-key");

    @AfterEach
    void clearLogin() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void logsInWithTheRightKey() throws Exception {
        assertThat(loginFor("test-key")).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getName())
                .isEqualTo("ingest-client");
    }

    @Test
    void doesNotLogInWithAWrongKey() throws Exception {
        assertThat(loginFor("wrong-key")).isNull();
    }

    @Test
    void doesNotLogInWithoutAKey() throws Exception {
        assertThat(loginFor(null)).isNull();
    }

    private Authentication loginFor(String key) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (key != null) {
            request.addHeader("X-API-Key", key);
        }
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        // the filter must always pass the request on; Spring Security decides about 401 later
        assertThat(chain.getRequest()).isNotNull();
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
