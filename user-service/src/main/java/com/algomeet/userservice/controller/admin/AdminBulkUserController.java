package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.config.OnboardingProperties;
import com.algomeet.userservice.license.LicenseSeatService;
import com.algomeet.userservice.model.*;
import com.algomeet.userservice.repository.*;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminBulkUserController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final UserDepartmentRepository userDepartmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final OnboardingProperties onboardingProperties;

    // ✅ NEW — License seat enforcement
    private final LicenseSeatService licenseSeatService;

    @PostMapping("/bulk-upload")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<?> bulkUpload(@RequestParam("file") MultipartFile file) throws Exception {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("CSV file is empty");
        }

        CSVParser parser = CSVFormat.DEFAULT
                .withFirstRecordAsHeader()
                .withTrim()
                .parse(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
        List<CSVRecord> records = parser.getRecords();

        List<Map<String, String>> failedRows = new ArrayList<>();
        int created = 0;

        for (CSVRecord record : parser) {

            try {
                // 🔐 STEP 1 — Check license seat BEFORE creating user
                licenseSeatService.assertSeatsAvailableForBulk(records.size());

                String username = record.get("username");
                String email = record.get("email");
                String phone = record.get("phone");
                String roleName = record.get("role");
                String deptName = record.get("department");

                // Basic validation
                if (username.isBlank() || email.isBlank() || roleName.isBlank()) {
                    throw new RuntimeException("Mandatory fields missing");
                }

                if (userRepository.existsByEmailIgnoreCase(email)) {
                    throw new RuntimeException("Duplicate email");
                }

                Role role = roleRepository.findByName(roleName.trim().toUpperCase())
                        .orElseThrow(() -> new RuntimeException("Invalid role"));

                Department dept = departmentRepository
                        .findByNameAndIsDeletedFalse(deptName)
                        .orElseThrow(() -> new RuntimeException("Invalid department"));

                // STEP 2 — Create user with default onboarding password
                User user = new User();
                user.setUserKey(UUID.randomUUID());
                user.setUsername(username);
                user.setEmail(email);
                user.setPhone(phone);

                String defaultPassword = onboardingProperties.getDefaultPassword();
                user.setPassword(passwordEncoder.encode(defaultPassword));

                user.setPasswordResetRequired(true);
                user.setAccountStatus("PROVISIONED");
                user.setRole(role);

                userRepository.save(user);

                // STEP 3 — Assign department
                UserDepartment mapping = new UserDepartment();
                mapping.setUserId(user.getId());
                mapping.setDepartmentId(dept.getId());

                userDepartmentRepository.save(mapping);

                created++;

            } catch (Exception ex) {

                Map<String, String> failure = new LinkedHashMap<>();
                failure.put("row", record.toString());
                failure.put("error", ex.getMessage());

                failedRows.add(failure);
            }
        }

        // 🔎 If failures exist → return downloadable CSV report
        if (!failedRows.isEmpty()) {

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PrintWriter writer = new PrintWriter(out, true, StandardCharsets.UTF_8);

            writer.println("row,error");

            for (Map<String, String> failure : failedRows) {
                writer.println(
                        "\"" + failure.get("row") + "\"," +
                                "\"" + failure.get("error") + "\""
                );
            }

            writer.flush();

            return ResponseEntity.badRequest()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=bulk-import-errors.csv")
                    .header(HttpHeaders.CONTENT_TYPE, "text/csv")
                    .body(out.toByteArray());
        }

        Map<String, Object> response = new HashMap<>();
        response.put("createdUsers", created);
        response.put("failedUsers", 0);
        response.put("message", "Bulk upload completed successfully");

        return ResponseEntity.ok(response);
    }
}
