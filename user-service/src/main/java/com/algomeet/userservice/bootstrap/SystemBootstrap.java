package com.algomeet.userservice.bootstrap;

import com.algomeet.userservice.dto.OrganizationSettings;
import com.algomeet.userservice.model.Role;
import com.algomeet.userservice.model.User;
import com.algomeet.userservice.repository.OrganizationSettingsRepository;
import com.algomeet.userservice.repository.RoleRepository;
import com.algomeet.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class SystemBootstrap implements CommandLineRunner {

    private final BootstrapProperties bootstrap;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    // ✅ NEW
    private final OrganizationSettingsRepository orgRepo;

    @Override
    public void run(String... args) {

       if (!bootstrap.isEnabled()) {
            log.info("Bootstrap disabled.");
            return;
        }

        log.info("Starting Algomeet bootstrap...");

        // ---------------- STEP 1A: ROLES ----------------
        Role superAdminRole = ensureRole("SUPER_ADMIN", "System Super Administrator", true);
        ensureRole("ADMIN", "Organization Administrator", true);
        ensureRole("USER", "Standard User", true);

        // ---------------- STEP 1B: ORG (SINGLE ROW) ----------------
        ensureOrganization();

        // ---------------- STEP 1C: SUPER ADMIN ----------------
        if (userRepository.count() > 0) {
            log.info("Users already exist. Admin bootstrap skipped.");
            return;
        }

        BootstrapProperties.Admin adminCfg = bootstrap.getAdmin();

        User admin = new User();
        admin.setUserKey(UUID.randomUUID());
        admin.setPasswordResetRequired(false);

        admin.setUsername(adminCfg.getUsername());
        admin.setEmail(adminCfg.getEmail());
        admin.setPassword(passwordEncoder.encode(adminCfg.getPassword()));

        admin.setFirstName(adminCfg.getFirstName());
        admin.setLastName(adminCfg.getLastName());
        admin.setDepartmentName(adminCfg.getDepartmentName());
        admin.setLang(adminCfg.getLang());

        admin.setRoleId(superAdminRole.getId());
        admin.setTenantId(bootstrap.getTenantId());
        admin.setAccountStatus("ACTIVE");

        userRepository.save(admin);

        log.info("✔ SUPER_ADMIN user created successfully");
        log.info("Login email: {}", adminCfg.getEmail());
    }

    private Role ensureRole(String name, String description, boolean system) {
        return roleRepository.findByName(name)
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setName(name);
                    role.setDescription(description);
                    role.setSystem(system);
                    role.setStatus("ACTIVE");
                    Role saved = roleRepository.save(role);
                    log.info("✔ Role created: {}", name);
                    return saved;
                });
    }


    private void ensureOrganization() {
        orgRepo.findTopByOrderByIdAsc().ifPresentOrElse(
                org -> log.info("✔ Organization already initialized"),
                () -> {
                    OrganizationSettings org = new OrganizationSettings();
                    org.setBrandName("Algomeet"); // ✅ updated
                    org.setDomain("localhost");
                    org.setSupportEmail("support@algomeet.local");
                    org.setSupportPhone(null);
                    org.setLogoUrl(null);

                    orgRepo.save(org);
                    log.info("✔ Organization initialized");
                }
        );
    }
}