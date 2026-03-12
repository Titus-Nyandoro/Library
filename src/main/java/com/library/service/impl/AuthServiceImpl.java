package com.library.service.impl;

import com.library.exception.DuplicateResourceException;
import com.library.exception.UserNotFoundException;
import com.library.model.dto.request.LoginRequest;
import com.library.model.dto.request.RegisterRequest;
import com.library.model.dto.response.AuthResponse;
import com.library.model.dto.response.UserResponse;
import com.library.model.entity.User;
import com.library.repository.UserRepository;
import com.library.security.service.JwtService;
import com.library.security.service.UserPrincipal;
import com.library.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException(
                "Email already registered: " + request.email());
        }

        User user = User.builder()
            .fullName(request.fullName())
            .email(request.email())
            .passwordHash(passwordEncoder.encode(request.password()))
            .roles(request.roles())
            .enabled(true)
            .build();

        User saved = userRepository.save(user);
        log.info("User registered: email={} roles={}", saved.getEmail(), saved.getRoles());

        UserPrincipal principal = new UserPrincipal(saved);
        String token = jwtService.generateToken(principal,
            Map.of("roles", saved.getRoles(), "userId", saved.getId()));

        return buildAuthResponse(token, saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // AuthenticationManager handles credential validation and throws on failure
        Authentication auth = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email(), request.password()));

        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        User user = userRepository.findById(principal.getId())
            .orElseThrow(() -> new UserNotFoundException(principal.getId()));

        String token = jwtService.generateToken(principal,
            Map.of("roles", user.getRoles(), "userId", user.getId()));

        log.info("User logged in: email={}", user.getEmail());
        return buildAuthResponse(token, user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new UserNotFoundException(userId));
        return toUserResponse(user);
    }

    private AuthResponse buildAuthResponse(String token, User user) {
        return new AuthResponse(
            token, "Bearer", 86400L,
            user.getId(), user.getEmail(), user.getFullName(), user.getRoles());
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(
            user.getId(), user.getEmail(), user.getFullName(),
            user.getRoles(), user.isEnabled(), user.getCreatedAt());
    }
}
