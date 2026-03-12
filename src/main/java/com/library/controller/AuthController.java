package com.library.controller;

import com.library.model.dto.request.LoginRequest;
import com.library.model.dto.request.RegisterRequest;
import com.library.model.dto.response.AuthResponse;
import com.library.model.dto.response.UserResponse;
import com.library.security.service.UserPrincipal;
import com.library.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Auth endpoints have tighter rate limiting (5/min) applied by RateLimitFilter.
 * This prevents brute force even without a dedicated WAF.
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register, login, and profile")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Register a new user",
               description = "Rate limited to 5 requests/minute per IP. Returns JWT on success.")
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody @Valid RegisterRequest request) {
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(authService.register(request));
    }

    @Operation(summary = "Login",
               description = "Returns JWT access token. Rate limited to 5/min to prevent brute force.")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody @Valid LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @Operation(summary = "Get current user profile")
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(authService.getCurrentUser(principal.getId()));
    }
}
