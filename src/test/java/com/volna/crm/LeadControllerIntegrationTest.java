package com.volna.crm;

import com.volna.crm.security.JwtService;
import com.volna.crm.tenant.Tenant;
import com.volna.crm.tenant.TenantRepository;
import com.volna.crm.user.User;
import com.volna.crm.user.UserRepository;
import com.volna.crm.user.UserRole;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class LeadControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;
    private String tenantAAdminToken;
    private String tenantAUserToken;
    private String tenantBAdminToken;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .addFilters(springSecurityFilterChain)
                .build();

        Instant now = Instant.now();
        String hash = passwordEncoder.encode("TestPass@123");

        Tenant tenantA = tenantRepository.save(new Tenant(UUID.randomUUID(), "Test Tenant A", now));
        User adminA = userRepository.save(new User(
                UUID.randomUUID(), tenantA.getId(), "admin-" + UUID.randomUUID() + "@a.com", hash, UserRole.ADMIN, true, now
        ));
        User userA = userRepository.save(new User(
                UUID.randomUUID(), tenantA.getId(), "user-" + UUID.randomUUID() + "@a.com", hash, UserRole.USER, true, now
        ));

        Tenant tenantB = tenantRepository.save(new Tenant(UUID.randomUUID(), "Test Tenant B", now));
        User adminB = userRepository.save(new User(
                UUID.randomUUID(), tenantB.getId(), "admin-" + UUID.randomUUID() + "@b.com", hash, UserRole.ADMIN, true, now
        ));

        tenantAAdminToken = jwtService.generateToken(adminA);
        tenantAUserToken = jwtService.generateToken(userA);
        tenantBAdminToken = jwtService.generateToken(adminB);
    }

    @Test
    void unauthenticatedAccessIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/leads"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void leadsAreStrictlyIsolatedBetweenTenants() throws Exception {
        String payload = """
                {
                  "fullName": "Rohan Verma",
                  "email": "rohan-%s@example.com",
                  "companyName": "Alpha Systems",
                  "source": "WEBSITE"
                }
                """.formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/v1/leads")
                        .header("Authorization", "Bearer " + tenantAAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Rohan Verma"));

        // Tenant A sees 1 lead
        mockMvc.perform(get("/api/v1/leads")
                        .header("Authorization", "Bearer " + tenantAAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        // Tenant B sees 0 leads
        mockMvc.perform(get("/api/v1/leads")
                        .header("Authorization", "Bearer " + tenantBAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void duplicateActiveEmailBlockedWithinSameTenantButAllowedAcrossTenants() throws Exception {
        String sharedEmail = "lead-" + UUID.randomUUID() + "@example.com";
        String payload = """
                {
                  "fullName": "Priya Nair",
                  "email": "%s",
                  "source": "REFERRAL"
                }
                """.formatted(sharedEmail);

        // First creation in Tenant A succeeds
        mockMvc.perform(post("/api/v1/leads")
                        .header("Authorization", "Bearer " + tenantAAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        // Duplicate in Tenant A returns 409 Conflict
        mockMvc.perform(post("/api/v1/leads")
                        .header("Authorization", "Bearer " + tenantAAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict());

        // Same email in Tenant B succeeds
        mockMvc.perform(post("/api/v1/leads")
                        .header("Authorization", "Bearer " + tenantBAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());
    }

    @Test
    void rbacBlocksUserDeleteAndSoftDeleteAllowsEmailReuse() throws Exception {
        String email = "softdel-" + UUID.randomUUID() + "@example.com";
        String payload = """
                {
                  "fullName": "Vikram Rao",
                  "email": "%s",
                  "source": "EVENT"
                }
                """.formatted(email);

        String responseBody = mockMvc.perform(post("/api/v1/leads")
                        .header("Authorization", "Bearer " + tenantAAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String leadId = responseBody.split("\"id\":\"")[1].split("\"")[0];

        // Regular USER cannot delete
        mockMvc.perform(delete("/api/v1/leads/" + leadId)
                        .header("Authorization", "Bearer " + tenantAUserToken))
                .andExpect(status().isForbidden());

        // ADMIN soft-deletes lead
        mockMvc.perform(delete("/api/v1/leads/" + leadId)
                        .header("Authorization", "Bearer " + tenantAAdminToken))
                .andExpect(status().isNoContent());

        // Lead is no longer retrievable
        mockMvc.perform(get("/api/v1/leads/" + leadId)
                        .header("Authorization", "Bearer " + tenantAAdminToken))
                .andExpect(status().isNotFound());

        // Re-creating a lead with the same email succeeds after soft-delete
        mockMvc.perform(post("/api/v1/leads")
                        .header("Authorization", "Bearer " + tenantAAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());
    }
}