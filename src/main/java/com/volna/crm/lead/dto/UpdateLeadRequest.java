package com.volna.crm.lead.dto;

import com.volna.crm.lead.entity.LeadSource;
import com.volna.crm.lead.entity.LeadStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateLeadRequest(
        @Size(min = 1, max = 160) String fullName,
        @Email @Size(max = 254) String email,
        @Size(max = 32) String phone,
        @Size(max = 160) String companyName,
        LeadSource source,
        LeadStatus status,
        String notes
) {
}