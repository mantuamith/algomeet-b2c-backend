package com.algomeet.userservice.controller;

import com.algomeet.userservice.dto.PageResponse;
import com.algomeet.userservice.dto.UserDto;
import com.algomeet.userservice.dto.UserLookupResponse;
import com.algomeet.userservice.enums.ResponseCode;
import com.algomeet.userservice.dto.UserRequest;
import com.algomeet.userservice.dto.UserResponse;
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
    private final UserQueryService userQueryService;
    private final PasswordEncoder passwordEncoder;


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

        // -------- Resolve Role (defaults to USER for self-registration) --------
        String roleName = Optional.ofNullable(request.getRole())
                .map(String::trim)
                .filter(r -> !r.isBlank())
                .map(String::toUpperCase)
                .orElse("USER");

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalArgumentException("Invalid role: " + roleName));

        // -------- Create User --------
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());
        user.setPhone(request.getPhone());
        user.setGoogleSub(request.getGoogleSub());
        user.setAppleSub(request.getAppleSub());
        user.setEmailVerified(Boolean.TRUE.equals(request.getIsEmailVerified()));
        user.setPhoneVerified(Boolean.TRUE.equals(request.getIsPhoneVerified()));
        user.setTenantId(request.getTenantId());
        user.setRoleId(role.getId()); // ✅ FK stored here
        user.setLang(request.getLang());
        user.setAccountStatus("ACTIVE");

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

        user.setAccountStatus("ACTIVE");

        userRepository.save(user);

        return ResponseEntity.ok().build();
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

    // ---------------- SOCIAL LOOKUP ----------------
    @GetMapping("/by-google-sub/{sub}")
    public ResponseEntity<UserResponse> getUserByGoogleSub(@PathVariable String sub) {
        return userRepository.findByGoogleSubAndIsDeletedFalse(sub)
                .map(u -> ResponseEntity.ok(new UserResponse(u)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/by-apple-sub/{sub}")
    public ResponseEntity<UserResponse> getUserByAppleSub(@PathVariable String sub) {
        return userRepository.findByAppleSubAndIsDeletedFalse(sub)
                .map(u -> ResponseEntity.ok(new UserResponse(u)))
                .orElse(ResponseEntity.notFound().build());
    }

    // ---------------- SOCIAL LINK ----------------
    @PutMapping("/{id}/link-social")
    public ResponseEntity<UserResponse> linkSocialAccount(
            @PathVariable Long id,
            @RequestParam String provider,
            @RequestParam String sub) {

        User user = userRepository.findById(id)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        switch (provider.toUpperCase(Locale.ROOT)) {
            case "GOOGLE" -> user.setGoogleSub(sub);
            case "APPLE" -> user.setAppleSub(sub);
            default -> throw new IllegalArgumentException("Unsupported provider: " + provider);
        }

        userRepository.save(user);

        return ResponseEntity.ok(new UserResponse(user));
    }

    // ---------------- GET BY ID ----------------
    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(@PathVariable Long id) {
        return userRepository.findById(id)
                .map(u -> ResponseEntity.ok(toDto(u)))
                .orElse(ResponseEntity.notFound().build());
    }

    // ---------------- BATCH LOOKUP ----------------
    @PostMapping("/batch")
    public ResponseEntity<List<UserDto>> getUsersByIds(@RequestBody List<String> emails) {
        List<UserDto> users = userRepository.findAllByEmailIn(emails)
                .stream()
                .map(UserController::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }

    @PostMapping("/batch/keys")
    public ResponseEntity<List<UserDto>> getUsersByKeys(@RequestBody List<UUID> userKeys) {
        if (userKeys == null || userKeys.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }

        List<UUID> distinct = userKeys.stream().filter(Objects::nonNull).distinct().toList();
        List<User> users = userRepository.findByUserKeyIn(distinct);

        Map<UUID, User> byKey = users.stream()
                .collect(Collectors.toMap(User::getUserKey, u -> u));

        List<UserDto> out = new ArrayList<>(distinct.size());
        for (UUID k : distinct) {
            User u = byKey.get(k);
            if (u != null) out.add(toDto(u));
        }
        return ResponseEntity.ok(out);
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

    // ---------------- DEVICE / PUSH TOKEN ----------------
    @PostMapping("/{id}/update-log-in-device")
    public ResponseEntity<Void> updateDeviceTypeAndToken(
            @PathVariable Long id,
            @RequestParam String deviceType,
            @RequestParam String deviceToken) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        user.setDeviceType(deviceType);
        user.setDeviceToken(deviceToken);
        userRepository.save(user);

        return ResponseEntity.ok().build();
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
