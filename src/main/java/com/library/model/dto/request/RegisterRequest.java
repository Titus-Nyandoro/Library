package com.library.model.dto.request;

import com.library.model.enums.Role;
import jakarta.validation.constraints.*;
import java.util.Set;

public record RegisterRequest(
    @NotBlank(message = "Full name required")
    @Size(max = 100)
    String fullName,

    @NotBlank(message = "Email required")
    @Email(message = "Invalid email format")
    String email,

    @NotBlank(message = "Password required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    String password,

    @NotEmpty(message = "At least one role required")
    Set<Role> roles
) {}
