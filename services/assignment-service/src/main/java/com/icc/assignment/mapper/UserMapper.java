package com.icc.assignment.mapper;

import com.icc.assignment.dto.UserResponse;
import com.icc.assignment.dto.UserSummaryResponse;
import com.icc.assignment.entity.AppUser;
import com.icc.common.jwt.Role;
import org.springframework.stereotype.Component;
import com.icc.assignment.dto.InternalUserResponse;

import java.util.List;

@Component
public class UserMapper {

    public UserResponse toResponse(AppUser user) {
        return toResponse(user, null);
    }

    /** With the person's full list of roles (D50), which comes from the login or the token, not from the table. */
    public UserResponse toResponse(AppUser user, List<Role> roles) {
        return new UserResponse(user.getId(), user.getUsername(), user.getFullName(),
                user.getEmail(), user.getRole(), user.getTeamId(), roles);
    }

    public InternalUserResponse toInternal(AppUser user) {
        return new InternalUserResponse(user.getId(), user.getExternalId(), user.getFullName(),
                user.getEmail(), user.getRole(), user.getTeamId());
    }

    public UserSummaryResponse toSummary(AppUser user) {
        return new UserSummaryResponse(user.getId(), user.getFullName(), user.getRole(), user.getTeamId());
    }
}
