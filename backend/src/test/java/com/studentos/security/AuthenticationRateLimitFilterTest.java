package com.studentos.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class AuthenticationRateLimitFilterTest {

    @Test
    void passwordResetEndpointIsRateLimited() throws Exception {
        ObjectMapper mapper = mock(ObjectMapper.class);
        AuthenticationRateLimitFilter filter = new AuthenticationRateLimitFilter(
                mapper, 60, 10, 5, 10, 2);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        StringWriter body = new StringWriter();
        when(request.getMethod()).thenReturn("POST");
        when(request.getRequestURI()).thenReturn("/api/auth/forgot-password");
        when(request.getRemoteAddr()).thenReturn("192.0.2.10");
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        filter.doFilter(request, response, chain);
        filter.doFilter(request, response, chain);
        filter.doFilter(request, response, chain);

        verify(chain, times(2)).doFilter(request, response);
        verify(response).setStatus(429);
        verify(mapper).writeValue(any(java.io.Writer.class), any());
        verify(response).setHeader("Retry-After", "60");
        verify(mapper).writeValue(any(java.io.Writer.class), any());
    }

    @Test
    void otpVerificationEndpointsAreRateLimited() throws Exception {
        ObjectMapper mapper = mock(ObjectMapper.class);
        AuthenticationRateLimitFilter filter = new AuthenticationRateLimitFilter(
                mapper, 60, 10, 5, 1, 5);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getMethod()).thenReturn("POST");
        when(request.getRequestURI()).thenReturn("/api/auth/email/verify-otp");
        when(request.getRemoteAddr()).thenReturn("192.0.2.11");
        when(response.getWriter()).thenReturn(new PrintWriter(new StringWriter()));

        filter.doFilter(request, response, chain);
        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response).setStatus(429);
    }
}
