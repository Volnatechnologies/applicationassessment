package com.volna.crm.lead.dto;

import java.util.UUID;

public record AssignLeadRequest(
        UUID assignedUserId
) {
}