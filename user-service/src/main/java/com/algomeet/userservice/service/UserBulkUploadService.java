package com.algomeet.userservice.service;

import com.algomeet.userservice.dto.BulkUploadResult;
import com.algomeet.userservice.exception.BulkUploadException;
import com.algomeet.userservice.license.LicenseSeatService;
import com.algomeet.userservice.license.licensegaurd.LicenseGuard;
import com.algomeet.userservice.model.Department;
import com.algomeet.userservice.model.Role;
import com.algomeet.userservice.model.User;
import com.algomeet.userservice.model.UserDepartment;
import com.algomeet.userservice.repository.DepartmentRepository;
import com.algomeet.userservice.repository.RoleRepository;
import com.algomeet.userservice.repository.UserDepartmentRepository;
import com.algomeet.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserBulkUploadService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final LicenseSeatService licenseSeatService;
    private final UserDepartmentRepository userDepartmentRepository;
    private final LicenseGuard licenseGuard;

    public BulkUploadResult process(MultipartFile file) throws Exception {
        licenseGuard.assertLicenseActive();
        int created = 0;
        int failed = 0;

        List<String> errors = new ArrayList<>();
        List<CSVRecord> validRecords = new ArrayList<>();

        BufferedReader reader =
                new BufferedReader(new InputStreamReader(file.getInputStream()));

        CSVParser csvParser = new CSVParser(
                reader,
                CSVFormat.DEFAULT
                        .withFirstRecordAsHeader()
                        .withIgnoreHeaderCase()
                        .withTrim()
        );

        List<CSVRecord> records = csvParser.getRecords();
        int totalRows = records.size();

        // ===============================
        // STEP 1: PRE-VALIDATION
        // ===============================
        for (CSVRecord record : records) {
            try {
                String email = record.get("email");
                String roleName = record.get("role");
                String departmentName = record.get("department");

                if (userRepository.existsByEmailIgnoreCaseAndIsDeletedFalse(email)) {
                    throw new BulkUploadException("Email already exists: " + email);
                }

                roleRepository.findByName(roleName)
                        .orElseThrow(() -> new BulkUploadException("Invalid role: " + roleName));

                departmentRepository.findByNameAndIsDeletedFalse(departmentName)
                        .orElseThrow(() -> new BulkUploadException("Invalid department: " + departmentName));

                validRecords.add(record);

            } catch (Exception ex) {
                failed++;
                errors.add("Row " + record.getRecordNumber() + " : " + ex.getMessage());
            }
        }

        // ===============================
        // STEP 2: SEAT CALCULATION (PARTIAL MODE)
        // ===============================
        long usedSeats = userRepository.countByIsDeletedFalse();
        int licensedSeats = Math.toIntExact(licenseSeatService.getUsage().getLicensedSeats());

        long availableSeats = licensedSeats - usedSeats;

        int allowedToCreate = (int) Math.min(availableSeats, validRecords.size());

        if (allowedToCreate <= 0) {
            return BulkUploadResult.builder()
                    .totalRows(totalRows)
                    .createdUsers(0)
                    .failedUsers(totalRows)
                    .errors(List.of("Seat limit reached. No available seats"))
                    .build();
        }

        // ===============================
        // STEP 3: SAVE USERS (PARTIAL)
        // ===============================
        for (int i = 0; i < validRecords.size(); i++) {

            CSVRecord record = validRecords.get(i);

            if (i >= allowedToCreate) {
                failed++;
                errors.add("Row " + record.getRecordNumber() + " : " + buildErrorMessage(new Exception("Seat limit reached")));
                continue;
            }

            try {
                String username = record.get("username");
                String email = record.get("email");
                String phone = record.get("phone");
                String roleName = record.get("role");
                String departmentName = record.get("department");

                Role role = roleRepository.findByName(roleName)
                        .orElseThrow(() -> new BulkUploadException("Invalid role: " + roleName));

                Department department = departmentRepository
                        .findByNameAndIsDeletedFalse(departmentName)
                        .orElseThrow(() -> new BulkUploadException("Invalid department: " + departmentName));

                User user = new User();

                user.setUserKey(UUID.randomUUID());
                user.setUsername(username);
                user.setEmail(email);
                user.setPhone(phone);
                user.setPassword(passwordEncoder.encode("Temp@123"));

                user.setRoleId(role.getId());   // ✅ correct mapping
                user.setTenantId(1);
                user.setLang("en");
                user.setDepartmentName(departmentName);

                // ✅ Save user FIRST (important)
                user = userRepository.save(user);

                // ✅ Then mapping
                UserDepartment mapping = new UserDepartment();
                mapping.setUserId(user.getId());
                mapping.setDepartmentId(department.getId());

                userDepartmentRepository.save(mapping);

                created++;

            } catch (Exception ex) {
                failed++;
                errors.add("Row " + record.getRecordNumber() + " : " + buildErrorMessage(ex));
            }
        }

        // ===============================
        // FINAL RESPONSE
        // ===============================
        return BulkUploadResult.builder()
                .totalRows(totalRows)
                .createdUsers(created)
                .failedUsers(failed)
                .errors(errors)
                .build();
    }

    private String buildErrorMessage(Exception ex) {

        Throwable root = getRootCause(ex);

        // 🔹 Duplicate Email (DB constraint)
        if (root instanceof org.hibernate.exception.ConstraintViolationException
                || root instanceof org.springframework.dao.DataIntegrityViolationException) {

            String msg = root.getMessage();

            if (msg != null && msg.toLowerCase().contains("email")) {
                return "Email already exists";
            }

            return "Duplicate or invalid data (constraint violation)";
        }

        // 🔹 Invalid enum / bad value
        if (root instanceof IllegalArgumentException) {
            return "Invalid value provided";
        }

        // 🔹 Custom runtime errors (your validations)
        if (ex instanceof BulkUploadException) {
            return ex.getMessage(); // already meaningful
        }

        return "Unexpected error occurred";
    }

    private Throwable getRootCause(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }
}