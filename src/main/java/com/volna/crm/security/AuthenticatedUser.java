package com.volna.crm.security;

import com.volna.crm.user.UserRole;
import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        UUID tenantId,
        String email,
        UserRole role
) {
}