package com.volna.crm.lead.service;

import com.volna.crm.lead.dto.AssignLeadRequest;
import com.volna.crm.lead.dto.CreateLeadRequest;
import com.volna.crm.lead.dto.LeadResponse;
import com.volna.crm.lead.dto.UpdateLeadRequest;
import com.volna.crm.lead.entity.Lead;
import com.volna.crm.lead.entity.LeadSource;
import com.volna.crm.lead.entity.LeadStatus;
import com.volna.crm.lead.repository.LeadRepository;
import com.volna.crm.lead.repository.LeadSpecification;
import com.volna.crm.user.User;
import com.volna.crm.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
public class LeadService {

    private final LeadRepository leadRepository;
    private final UserRepository userRepository;

    public LeadService(LeadRepository leadRepository, UserRepository userRepository) {
        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public LeadResponse createLead(UUID tenantId, CreateLeadRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();

        if (leadRepository.existsByTenantIdAndEmailIgnoreCaseAndDeletedAtIsNull(tenantId, normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An active lead with this email already exists");
        }

        if (req.assignedUserId() != null) {
            validateSameTenantUser(tenantId, req.assignedUserId());
        }

        Instant now = Instant.now();
        Lead lead = new Lead(
                UUID.randomUUID(),
                tenantId,
                req.fullName().trim(),
                normalizedEmail,
                req.phone() != null ? req.phone().trim() : null,
                req.companyName() != null ? req.companyName().trim() : null,
                req.source(),
                req.status() != null ? req.status() : LeadStatus.NEW,
                req.notes(),
                now,
                now
        );
        lead.setAssignedUserId(req.assignedUserId());

        return LeadResponse.from(leadRepository.save(lead));
    }

    @Transactional(readOnly = true)
    public Page<LeadResponse> listLeads(
            UUID tenantId,
            LeadStatus status,
            LeadSource source,
            UUID assignedUserId,
            String search,
            Pageable pageable
    ) {
        var spec = LeadSpecification.filterBy(tenantId, status, source, assignedUserId, search);
        return leadRepository.findAll(spec, pageable).map(LeadResponse::from);
    }

    @Transactional(readOnly = true)
    public LeadResponse getLead(UUID tenantId, UUID leadId) {
        Lead lead = findActiveLead(tenantId, leadId);
        return LeadResponse.from(lead);
    }

    @Transactional
    public LeadResponse updateLead(UUID tenantId, UUID leadId, UpdateLeadRequest req) {
        Lead lead = findActiveLead(tenantId, leadId);

        if (req.email() != null && !req.email().isBlank()) {
            String normalizedEmail = req.email().trim().toLowerCase();
            if (leadRepository.existsByTenantIdAndEmailIgnoreCaseAndDeletedAtIsNullAndIdNot(tenantId, normalizedEmail, leadId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Another active lead with this email already exists");
            }
            lead.setEmail(normalizedEmail);
        }

        if (req.fullName() != null && !req.fullName().isBlank()) {
            lead.setFullName(req.fullName().trim());
        }
        if (req.phone() != null) {
            lead.setPhone(req.phone().trim());
        }
        if (req.companyName() != null) {
            lead.setCompanyName(req.companyName().trim());
        }
        if (req.source() != null) {
            lead.setSource(req.source());
        }
        if (req.status() != null) {
            lead.setStatus(req.status());
        }
        if (req.notes() != null) {
            lead.setNotes(req.notes());
        }

        lead.setUpdatedAt(Instant.now());
        return LeadResponse.from(leadRepository.save(lead));
    }

    @Transactional
    public LeadResponse assignLead(UUID tenantId, UUID leadId, AssignLeadRequest req) {
        Lead lead = findActiveLead(tenantId, leadId);

        if (req.assignedUserId() != null) {
            validateSameTenantUser(tenantId, req.assignedUserId());
        }

        lead.setAssignedUserId(req.assignedUserId());
        lead.setUpdatedAt(Instant.now());
        return LeadResponse.from(leadRepository.save(lead));
    }

    @Transactional
    public void deleteLead(UUID tenantId, UUID leadId) {
        Lead lead = findActiveLead(tenantId, leadId);
        Instant now = Instant.now();
        lead.setDeletedAt(now);
        lead.setUpdatedAt(now);
        leadRepository.save(lead);
    }

    private Lead findActiveLead(UUID tenantId, UUID leadId) {
        return leadRepository.findByIdAndTenantIdAndDeletedAtIsNull(leadId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lead not found"));
    }

    private void validateSameTenantUser(UUID tenantId, UUID userId) {
        User user = userRepository.findByTenantIdAndId(tenantId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assigned user does not belong to this tenant"));
        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assigned user is inactive");
        }
    }
}