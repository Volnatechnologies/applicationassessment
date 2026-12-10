package com.volna.crm.config;

import com.volna.crm.tenant.Tenant;
import com.volna.crm.tenant.TenantRepository;
import com.volna.crm.user.User;
import com.volna.crm.user.UserRepository;
import com.volna.crm.user.UserRole;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class DataSeeder implements CommandLineRunner {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(TenantRepository tenantRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (tenantRepository.count() > 0) {
            return;
        }

        Instant now = Instant.now();
        String defaultHash = passwordEncoder.encode("Password@123");

        // Tenant A
        Tenant tenantA = tenantRepository.save(new Tenant(UUID.randomUUID(), "Acme Corp", now));
        userRepository.save(new User(UUID.randomUUID(), tenantA.getId(), "admin@acme.com", defaultHash, UserRole.ADMIN, true, now));
        userRepository.save(new User(UUID.randomUUID(), tenantA.getId(), "manager@acme.com", defaultHash, UserRole.MANAGER, true, now));
        userRepository.save(new User(UUID.randomUUID(), tenantA.getId(), "user@acme.com", defaultHash, UserRole.USER, true, now));

        // Tenant B (for testing multi-tenant isolation)
        Tenant tenantB = tenantRepository.save(new Tenant(UUID.randomUUID(), "Globex Inc", now));
        userRepository.save(new User(UUID.randomUUID(), tenantB.getId(), "admin@globex.com", defaultHash, UserRole.ADMIN, true, now));
    }
}