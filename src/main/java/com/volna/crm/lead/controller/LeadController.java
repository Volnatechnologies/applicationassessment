package com.volna.crm.lead.controller;

import com.volna.crm.lead.dto.AssignLeadRequest;
import com.volna.crm.lead.dto.CreateLeadRequest;
import com.volna.crm.lead.dto.LeadResponse;
import com.volna.crm.lead.dto.UpdateLeadRequest;
import com.volna.crm.lead.entity.LeadSource;
import com.volna.crm.lead.entity.LeadStatus;
import com.volna.crm.lead.service.LeadService;
import com.volna.crm.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/leads")
public class LeadController {

    private final LeadService leadService;

    public LeadController(LeadService leadService) {
        this.leadService = leadService;
    }

    @PostMapping
    public ResponseEntity<LeadResponse> createLead(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateLeadRequest request
    ) {
        LeadResponse created = leadService.createLead(currentUser.tenantId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<Page<LeadResponse>> listLeads(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(required = false) LeadStatus status,
            @RequestParam(required = false) LeadSource source,
            @RequestParam(required = false) UUID assignedUserId,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(leadService.listLeads(
                currentUser.tenantId(), status, source, assignedUserId, search, pageable
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LeadResponse> getLead(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(leadService.getLead(currentUser.tenantId(), id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<LeadResponse> updateLead(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateLeadRequest request
    ) {
        return ResponseEntity.ok(leadService.updateLead(currentUser.tenantId(), id, request));
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<LeadResponse> assignLead(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable UUID id,
            @RequestBody AssignLeadRequest request
    ) {
        return ResponseEntity.ok(leadService.assignLead(currentUser.tenantId(), id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> deleteLead(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable UUID id
    ) {
        leadService.deleteLead(currentUser.tenantId(), id);
        return ResponseEntity.noContent().build();
    }
}