package com.metro.metro_planner.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.CannotCreateTransactionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private MockHttpServletRequest reqWithToken() {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/auth/me");
        req.addHeader("Authorization", "Bearer fake.token.value");
        return req;
    }

    @Test
    void returns503_onDataAccessFailure() throws Exception {
        JwtService jwt = mock(JwtService.class);
        UserDetailsServiceImpl uds = mock(UserDetailsServiceImpl.class);
        when(jwt.extractUsername(anyString())).thenReturn("user@example.com");
        when(uds.loadUserByUsername(anyString()))
                .thenThrow(new DataAccessResourceFailureException("db down"));

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt, uds);
        MockHttpServletRequest req = reqWithToken();
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(req, res, chain);

        assertEquals(503, res.getStatus());
        verifyNoInteractions(chain);
    }

    @Test
    void returns503_onCannotCreateTransaction() throws Exception {
        JwtService jwt = mock(JwtService.class);
        UserDetailsServiceImpl uds = mock(UserDetailsServiceImpl.class);
        when(jwt.extractUsername(anyString())).thenReturn("user@example.com");
        when(uds.loadUserByUsername(anyString()))
                .thenThrow(new CannotCreateTransactionException("no tx"));

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt, uds);
        MockHttpServletRequest req = reqWithToken();
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(req, res, chain);

        assertEquals(503, res.getStatus());
        verifyNoInteractions(chain);
    }
}