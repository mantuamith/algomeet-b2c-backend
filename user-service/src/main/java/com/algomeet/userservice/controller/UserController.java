package com.algomeet.userservice.controller;

import com.algomeet.userservice.dto.PageResponse;
import com.algomeet.userservice.dto.UserDto;
import com.algomeet.userservice.dto.UserLookupResponse;
import com.algomeet.userservice.enums.ResponseCode;
import com.algomeet.userservice.dto.UserRequest;
import com.algomeet.userservice.dto.UserResponse;
import com.algomeet.userservice.config.OnboardingProperties;
import com.algomeet.userservice.model.*;
import com.algomeet.userservice.repository.*;

import com.algomeet.userservice.exception.ResourceNotFoundException;
import com.algomeet.userservice.service.UserQueryService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final RoleRepository roleRepository;
    private final UserDepartmentRepository userDepartmentRepository;
    private final DepartmentRepository departmentRepository;
    private final UserQueryService userQueryService;
    private final PasswordEncoder passwordEncoder;
    private final OnboardingProperties onboardingProperties;


    // ---------------- CREATE USER ----------------
    @PostMapping
    public ResponseEntity<?> createUser(@RequestBody UserRequest request) {

        boolean emailTaken    = userRepository.existsByEmailIgnoreCaseAndIsDeletedFalse(request.getEmail());
        boolean usernameTaken = userRepository.existsByUsernameIgnoreCase(request.getUsername());

        if (emailTaken && usernameTaken) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    Map.of("code", ResponseCode.AUTH_DUPLICATE_BOTH.getCode(),
                            "message", ResponseCode.AUTH_DUPLICATE_BOTH.getMessage(),
                            "fields", List.of("email", "username")));
        }
        if (emailTaken) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    Map.of("code", ResponseCode.AUTH_DUPLICATE_EMAIL.getCode(),
                            "message", ResponseCode.AUTH_DUPLICATE_EMAIL.getMessage(),
                            "fields", List.of("email")));
        }
        if (usernameTaken) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    Map.of("code", ResponseCode.AUTH_DUPLICATE_USERNAME.getCode(),
                            "message", ResponseCode.AUTH_DUPLICATE_USERNAME.getMessage(),
                            "fields", List.of("username")));
        }

        // -------- Resolve Role --------
        String roleName = Optional.ofNullable(request.getRole())
                .map(String::trim)
                .map(String::toUpperCase)
                .orElseThrow(() -> new IllegalArgumentException("Role is required"));

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalArgumentException("Invalid role: " + roleName));

        // -------- Create User --------
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());
        user.setPhone(request.getPhone());
        user.setEmailVerified(Boolean.TRUE.equals(request.getIsEmailVerified()));
        user.setPhoneVerified(Boolean.TRUE.equals(request.getIsPhoneVerified()));
        user.setTenantId(request.getTenantId());
        user.setRoleId(role.getId()); // ✅ FK stored here
        user.setLang(request.getLang());

        if (request.getLoginTypePolicy() != null)
            user.setLoginTypePolicy(request.getLoginTypePolicy().shortValue());

        UUID userKey = UUID.randomUUID();
        user.setUserKey(userKey);

        try {
            userRepository.save(user);

            // -------- Create Profile --------
            UserProfile profile = new UserProfile();
            profile.setId(userKey);
            profile.setCountry(request.getCountry());
            profile.setCity(request.getCity());
            profile.setRegion(request.getState());

            userProfileRepository.save(profile);
            if (request.getDepartmentId() != null) {

                Department dept = departmentRepository.findById(request.getDepartmentId())
                        .orElseThrow(() -> new IllegalArgumentException("Invalid department"));

                UserDepartment mapping = new UserDepartment();
                mapping.setUserId(user.getId());
                mapping.setDepartmentId(dept.getId());

                userDepartmentRepository.save(mapping);
            }


            return ResponseEntity.ok(Map.of(
                    "code", ResponseCode.AUTH_REGISTER_SUCCESS.getCode(),
                    "message", ResponseCode.AUTH_REGISTER_SUCCESS.getMessage(),
                    "user", new UserResponse(user)
            ));

        } catch (DataIntegrityViolationException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("code", ResponseCode.AUTH_DUPLICATE_BOTH.getCode(),
                            "message", "Email or username already exists"));
        }
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<Void> updatePassword(
            @PathVariable Long id,
            @RequestParam("passwordHash") String passwordHash) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        user.setPassword(passwordHash); // already BCrypted by auth-service
        userRepository.save(user);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/password/reset-default")
    public ResponseEntity<UserResponse> resetPasswordToDefault(@PathVariable Long id) {

        User user = userRepository.findById(id)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setPassword(passwordEncoder.encode(onboardingProperties.getDefaultPassword()));
        user.setPasswordResetRequired(true);
        user.setActiveDeviceId(null);
        user.setActiveSessionId(null);

        userRepository.save(user);

        return ResponseEntity.ok(new UserResponse(user));
    }

    @GetMapping("/lookup/exact")
    public UserLookupResponse exact(@RequestParam("q") String qRaw) {
        final String q = qRaw == null ? "" : qRaw.trim();
        if (q.isEmpty()) return null;

        Optional<User> result = Optional.empty();

        // Try most likely first, then fall through
        // 1) email?
        if (q.indexOf('@') > 0) {
            var byEmail = userRepository.findByEmailIgnoreCaseAndIsDeletedFalse(q);
            if (byEmail.isPresent()) {
                result = byEmail;
            }
        }

        // 2) username (your “userId” string)
        if (result.isEmpty()) {
            var byUsername = userRepository.findByUsernameIgnoreCaseAndIsDeletedFalse(q);
            if (byUsername.isPresent()) {
                result = byUsername;
            }
        }

        // 3) last chance: if not email but they typed an email-looking value missing case
        if (result.isEmpty() && q.indexOf('@') > 0) {
            result = userRepository.findByEmailIgnoreCaseAndIsDeletedFalse(q);
        }

        // 4) UUID (user_key column)?
        if (result.isEmpty()) {
            try {
                UUID key = UUID.fromString(q);
                var byKey = userRepository.findByUserKey(key);
                if (byKey.isPresent()) {
                    result = byKey;
                }
            } catch (IllegalArgumentException ignore) {
                // not a valid UUID
            }
        }

        return result.map(UserLookupResponse::from).orElse(null);
    }

    @PutMapping("/{id}/activate-after-reset")
    public ResponseEntity<Void> activateAfterPasswordReset(@PathVariable Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setPasswordResetRequired(false);
        user.setAccountStatus("ACTIVE");

        userRepository.save(user);

        return ResponseEntity.ok().build();
    }

    @GetMapping("/by-department/{departmentId}")
    public List<UserDto> getUsersByDepartment(@PathVariable Long departmentId) {

        List<UserDepartment> mappings = userDepartmentRepository.findByDepartmentId(departmentId);

        List<Long> userIds = mappings.stream()
                .map(UserDepartment::getUserId)
                .toList();

        List<User> users = userRepository.findAllById(userIds);

        return users.stream()
                .map(UserController::toDto)
                .toList();
    }

    @PutMapping("/{userId}/department/{departmentId}")
    public ResponseEntity<?> assignDepartment(@PathVariable Long userId,
                                              @PathVariable Long departmentId) {

        // validate user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // validate department
        Department dept = departmentRepository.findById(departmentId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new RuntimeException("Department not found"));

        // remove old mapping (1 department per user for now)
        userDepartmentRepository.deleteAll(
                userDepartmentRepository.findByUserId(userId)
        );

        // create new mapping
        UserDepartment mapping = new UserDepartment();
        mapping.setUserId(userId);
        mapping.setDepartmentId(departmentId);

        userDepartmentRepository.save(mapping);

        return ResponseEntity.ok(Map.of(
                "message", "Department assigned successfully",
                "userId", userId,
                "department", dept.getName()
        ));
    }


    @GetMapping("/{userId}/departments")
    public ResponseEntity<List<Department>> getUserDepartments(@PathVariable Long userId) {

        List<UserDepartment> mappings = userDepartmentRepository.findByUserId(userId);

        List<Long> deptIds = mappings.stream()
                .map(UserDepartment::getDepartmentId)
                .toList();

        List<Department> departments = departmentRepository.findAllById(deptIds)
                .stream()
                .filter(d -> !d.isDeleted())
                .toList();

        return ResponseEntity.ok(departments);
    }
    /**
     * Fetch current active sid by email (used by JWT filter to invalidate old tokens instantly).
     */
    @GetMapping("/active-sid")
    public ResponseEntity<Map<String, String>> getActiveSid(@RequestParam("email") String email) {
        return userRepository.findByEmailIgnoreCaseAndIsDeletedFalse(email)
                .map(u -> ResponseEntity.ok(Map.of("sid", u.getActiveSessionId())))
                .orElse(ResponseEntity.notFound().build());
    }

    // ---------------- LOOKUP ----------------
    @GetMapping("/lookup")
    public ResponseEntity<UserResponse> getUserByLogin(@RequestParam("login") String login) {
        String key = login.trim().toLowerCase(Locale.ROOT);
        Optional<User> user = userRepository.findByEmailIgnoreCaseAndIsDeletedFalse(key)
                .or(() -> userRepository.findByUsernameIgnoreCaseAndIsDeletedFalse(key));
        return user.map(u -> ResponseEntity.ok(new UserResponse(u)))
                .orElse(ResponseEntity.notFound().build());
    }

    // ---------------- GET BY ID ----------------
    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(@PathVariable Long id) {
        return userRepository.findById(id)
                .map(u -> ResponseEntity.ok(toDto(u)))
                .orElse(ResponseEntity.notFound().build());
    }

    // ---------------- DELETE ----------------
    @DeleteMapping("/email/{email}")
    @Transactional
    public ResponseEntity<?> deleteUserByEmail(@PathVariable String email) {
        if (!userRepository.existsByEmailIgnoreCaseAndIsDeletedFalse(email))
            return ResponseEntity.status(404).body(Map.of("error", "User not found"));

        userRepository.deleteByEmail(email);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }

    // ---------------- SESSION ----------------
    @PostMapping("/{id}/session")
    public ResponseEntity<Map<String, String>> startSession(
            @PathVariable Long id,
            @RequestParam String deviceId,
            @RequestParam(required = false) String sid) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        String newSid = (sid == null || sid.isBlank())
                ? UUID.randomUUID().toString()
                : sid;

        user.setActiveDeviceId(deviceId);
        user.setActiveSessionId(newSid);
        userRepository.save(user);

        return ResponseEntity.ok(Map.of("sid", newSid));
    }

    // ---------------- DTO Mapper ----------------
    private static UserDto toDto(User u) {
        UserDto dto = new UserDto();
        dto.setId(u.getId());
        dto.setUsername(u.getUsername());
        dto.setEmail(u.getEmail());
        dto.setUserKey(u.getUserKey());
        dto.setTenantId(u.getTenantId());

        // expose role name, NOT entity
        dto.setRole(u.getRole() != null ? u.getRole().getName() : null);

        return dto;
    }

    @GetMapping()
    public ResponseEntity<PageResponse<UserResponse>> searchUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {

        return ResponseEntity.ok(
                userQueryService.searchUsers(page, size)
        );
    }
}
