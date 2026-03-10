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

        if (userRepository.count() > 0) {
            log.info("Users already exist. Bootstrap skipped.");
            return;
        }

        log.info("Starting Algomeet bootstrap...");

        Role superAdminRole = roleRepository
                .findByName("SUPER_ADMIN")
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setName("SUPER_ADMIN");
                    role.setDescription("System Super Administrator");
                    role.setSystem(true);
                    return roleRepository.save(role);
                });

        BootstrapProperties.Admin adminCfg = bootstrap.getAdmin();

        User admin = new User();

        admin.setUserKey(UUID.randomUUID());

        admin.setUsername(adminCfg.getUsername());
        admin.setEmail(adminCfg.getEmail());
        admin.setPassword(passwordEncoder.encode(adminCfg.getPassword()));

        admin.setFirstName(adminCfg.getFirstName());
        admin.setLastName(adminCfg.getLastName());

        admin.setLang(adminCfg.getLang());

        admin.setRoleId(superAdminRole.getId());

        admin.setTenantId(bootstrap.getTenantId());

        admin.setAccountStatus("ACTIVE");

        userRepository.save(admin);

        log.info("✔ SUPER_ADMIN user created successfully");
        log.info("Login email: {}", adminCfg.getEmail());
    }
}