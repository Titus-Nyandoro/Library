package com.library.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.library.model.dto.response.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 403 = We know who you are — you just don't have permission.
 * Role mismatch or resource ownership violation.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class Http403AccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {
        log.warn("Access denied: user={} uri={}",
            request.getRemoteUser(), request.getRequestURI());

        response.setContentType("application/json");
        response.setStatus(403);
        response.getWriter().write(objectMapper.writeValueAsString(
            ApiError.of(403, "FORBIDDEN",
                "You don't have permission to perform this action",
                request.getRequestURI())));
    }
}
