package com.library.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.library.model.dto.response.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 401 = You didn't prove who you are.
 * Token missing, expired, or invalid.
 */
@Component
@RequiredArgsConstructor
public class Http401EntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        response.setContentType("application/json");
        response.setStatus(401);
        response.getWriter().write(objectMapper.writeValueAsString(
            ApiError.of(401, "UNAUTHORIZED",
                "Authentication required — provide a valid Bearer token",
                request.getRequestURI())));
    }
}
