package com.volna.crm.auth;

import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String tokenType,
        UUID userId,
        UUID tenantId,
        String role
) {
}