package com.algomeet.userservice.service;

import com.algomeet.userservice.dto.BulkUploadResult;
import com.algomeet.userservice.license.LicenseSeatService;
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

    public BulkUploadResult process(MultipartFile file) throws Exception {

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
                    throw new RuntimeException("Email already exists: " + email);
                }

                roleRepository.findByName(roleName)
                        .orElseThrow(() -> new RuntimeException("Invalid role: " + roleName));

                departmentRepository.findByNameAndIsDeletedFalse(departmentName)
                        .orElseThrow(() -> new RuntimeException("Invalid department: " + departmentName));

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
                errors.add("Row " + record.getRecordNumber() + " : Seat limit exceeded");
                continue;
            }

            try {
                String username = record.get("username");
                String email = record.get("email");
                String phone = record.get("phone");
                String roleName = record.get("role");
                String departmentName = record.get("department");

                Role role = roleRepository.findByName(roleName)
                        .orElseThrow(() -> new RuntimeException("Invalid role: " + roleName));

                Department department = departmentRepository
                        .findByNameAndIsDeletedFalse(departmentName)
                        .orElseThrow(() -> new RuntimeException("Invalid department: " + departmentName));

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
                errors.add("Row " + record.getRecordNumber() + " : " + ex.getMessage());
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
}