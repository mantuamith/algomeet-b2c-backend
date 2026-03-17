package com.algomeet.userservice.bootstrap;

import com.algomeet.userservice.model.Role;
import com.algomeet.userservice.model.User;
import com.algomeet.userservice.repository.RoleRepository;
import com.algomeet.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SystemBootstrap implements CommandLineRunner {

    private final BootstrapProperties bootstrap;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {

        if (!bootstrap.isEnabled()) {
            log.info("Bootstrap disabled.");
            return;
        }

        log.info("Starting Algomeet bootstrap...");

        /*
         * STEP 1
         * Ensure required roles exist
         */
        Role superAdminRole = ensureRole(
                "SUPER_ADMIN",
                "System Super Administrator",
                true
        );

        ensureRole(
                "ADMIN",
                "Organization Administrator",
                true
        );

        ensureRole(
                "USER",
                "Standard User",
                true
        );

        /*
         * STEP 2
         * Create SUPER_ADMIN user if none exists
         */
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

    /**
     * Create role if missing
     */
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
}