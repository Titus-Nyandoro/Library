package com.library.model.dto.response;

import com.library.model.enums.Role;
import java.time.LocalDateTime;
import java.util.Set;

public record UserResponse(
    Long id,
    String email,
    String fullName,
    Set<Role> roles,
    boolean enabled,
    LocalDateTime createdAt
) {}
