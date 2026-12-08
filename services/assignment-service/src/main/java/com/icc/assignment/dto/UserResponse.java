package com.icc.assignment.dto;

import com.icc.common.jwt.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * role is the main role; roles is the full list (D50). roles is not required: an older caller that only knows role keeps working.
 */
public record UserResponse(@NotNull Long id, @NotNull String username, @NotNull String fullName, @NotNull String email,
                           @NotNull Role role,
                           @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) Long teamId,
                           @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<Role> roles) {

    public UserResponse {
        roles = (roles == null || roles.isEmpty()) ? List.of(role) : List.copyOf(roles);
    }

    /** A person with one role. */
    public UserResponse(Long id, String username, String fullName, String email, Role role, Long teamId) {
        this(id, username, fullName, email, role, teamId, null);
    }
}
