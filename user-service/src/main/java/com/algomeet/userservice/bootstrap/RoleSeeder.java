package com.algomeet.userservice.bootstrap;

import com.algomeet.userservice.model.Role;
import com.algomeet.userservice.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Ensures the baseline roles exist. User.roleId is a required FK, so at
 * least one role row must exist before any account (self-registered or
 * social) can be created. This does not create any user accounts.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RoleSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;

    @Override
    public void run(String... args) {
        ensureRole("USER", "Standard User");
        ensureRole("ADMIN", "Administrator");
    }

    private void ensureRole(String name, String description) {
        roleRepository.findByName(name).orElseGet(() -> {
            Role role = new Role();
            role.setName(name);
            role.setDescription(description);
            role.setSystem(true);
            role.setStatus("ACTIVE");
            Role saved = roleRepository.save(role);
            log.info("✔ Role created: {}", name);
            return saved;
        });
    }
}
