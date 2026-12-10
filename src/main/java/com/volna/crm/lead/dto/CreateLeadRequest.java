package com.volna.crm.lead.dto;

import com.volna.crm.lead.entity.LeadSource;
import com.volna.crm.lead.entity.LeadStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateLeadRequest(
        @NotBlank @Size(max = 160) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(max = 32) String phone,
        @Size(max = 160) String companyName,
        @NotNull LeadSource source,
        LeadStatus status,
        UUID assignedUserId,
        String notes
) {
}