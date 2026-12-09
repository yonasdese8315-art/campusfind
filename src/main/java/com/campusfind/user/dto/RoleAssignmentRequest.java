package com.campusfind.user.dto;

import com.campusfind.user.entity.RoleName;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record RoleAssignmentRequest(
        @NotEmpty Set<RoleName> roles
) {
}
