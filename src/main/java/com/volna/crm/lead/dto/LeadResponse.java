package com.volna.crm.lead.dto;

import com.volna.crm.lead.entity.Lead;
import com.volna.crm.lead.entity.LeadSource;
import com.volna.crm.lead.entity.LeadStatus;

import java.time.Instant;
import java.util.UUID;

public record LeadResponse(
        UUID id,
        UUID tenantId,
        String fullName,
        String email,
        String phone,
        String companyName,
        LeadSource source,
        LeadStatus status,
        UUID assignedUserId,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
    public static LeadResponse from(Lead lead) {
        return new LeadResponse(
                lead.getId(),
                lead.getTenantId(),
                lead.getFullName(),
                lead.getEmail(),
                lead.getPhone(),
                lead.getCompanyName(),
                lead.getSource(),
                lead.getStatus(),
                lead.getAssignedUserId(),
                lead.getNotes(),
                lead.getCreatedAt(),
                lead.getUpdatedAt()
        );
    }
}