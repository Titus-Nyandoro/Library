package com.library.model.dto.response;

import com.library.model.enums.Role;
import java.util.Set;

public record AuthResponse(
    String accessToken,
    String tokenType,
    Long expiresIn,
    Long userId,
    String email,
    String fullName,
    Set<Role> roles
) {}
