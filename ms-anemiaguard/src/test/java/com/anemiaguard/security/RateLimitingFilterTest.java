package com.anemiaguard.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class RateLimitingFilterTest {

    RateLimitingFilter filter;

    @BeforeEach
    void setUp() {
        filter = new RateLimitingFilter();
    }

    private MockHttpServletRequest loginRequest(String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.setRemoteAddr(ip);
        return request;
    }

    @Test
    void nonLoginPath_isNotRateLimited() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/admin/users");
        req.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(req, res, chain);

        verify(chain).doFilter(req, res);
        assertThat(res.getStatus()).isEqualTo(200);
    }

    @Test
    void fiveAttempts_allAllowed() throws Exception {
        String ip = "10.0.0.2";
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 5; i++) {
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(loginRequest(ip), res, chain);
            assertThat(res.getStatus()).isEqualTo(200);
        }
        verify(chain, times(5)).doFilter(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void sixthAttempt_returns429() throws Exception {
        String ip = "10.0.0.3";
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 5; i++) {
            filter.doFilter(loginRequest(ip), new MockHttpServletResponse(), chain);
        }

        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(loginRequest(ip), res, chain);

        assertThat(res.getStatus()).isEqualTo(429);
        assertThat(res.getHeader("Retry-After")).isNotNull();
        assertThat(res.getContentAsString()).contains("rate-limit");
        verify(chain, times(5)).doFilter(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void differentIps_hasSeparateBuckets() throws Exception {
        String ip1 = "192.168.1.1";
        String ip2 = "192.168.1.2";
        FilterChain chain = mock(FilterChain.class);

        // Exhaust ip1
        for (int i = 0; i < 5; i++) {
            filter.doFilter(loginRequest(ip1), new MockHttpServletResponse(), chain);
        }
        MockHttpServletResponse blocked = new MockHttpServletResponse();
        filter.doFilter(loginRequest(ip1), blocked, chain);
        assertThat(blocked.getStatus()).isEqualTo(429);

        // ip2 still has full bucket
        MockHttpServletResponse allowed = new MockHttpServletResponse();
        filter.doFilter(loginRequest(ip2), allowed, chain);
        assertThat(allowed.getStatus()).isNotEqualTo(429);
    }

    @Test
    void xForwardedFor_isUsedAsClientIp() throws Exception {
        String realIp = "203.0.113.5";
        FilterChain chain = mock(FilterChain.class);

        // Exhaust the forwarded IP
        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest req = loginRequest("10.0.0.99");
            req.addHeader("X-Forwarded-For", realIp + ", 10.0.0.99");
            filter.doFilter(req, new MockHttpServletResponse(), chain);
        }

        MockHttpServletRequest req = loginRequest("10.0.0.99");
        req.addHeader("X-Forwarded-For", realIp + ", 10.0.0.99");
        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(req, res, chain);

        assertThat(res.getStatus()).isEqualTo(429);
    }
}
