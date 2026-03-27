package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.config.OnboardingProperties;
//import com.algomeet.userservice.license.LicenseSeatService;
import com.algomeet.userservice.dto.ApiResponse;
import com.algomeet.userservice.dto.BulkUploadResult;
import com.algomeet.userservice.license.LicenseSeatService;
import com.algomeet.userservice.model.*;
import com.algomeet.userservice.repository.*;
import com.algomeet.userservice.service.UserBulkUploadService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.hibernate.internal.util.StringHelper.isBlank;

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
    private final UserBulkUploadService userBulkUploadService;

    @PostMapping("/bulk-upload")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<BulkUploadResult>> bulkUploadUsers(
            @RequestParam("file") MultipartFile file) throws Exception {

        if (file.isEmpty()) {
            throw new RuntimeException("CSV file is empty");
        }

        BulkUploadResult result = userBulkUploadService.process(file);

        // ✅ Decide message based on result
        String message;

        if (result.getCreatedUsers() == 0) {
            message = "Bulk upload failed";
        } else if (result.getFailedUsers() > 0) {
            message = "Bulk upload partially successful";
        } else {
            message = "Bulk upload successful";
        }

        ApiResponse<BulkUploadResult> response = ApiResponse.<BulkUploadResult>builder()
                .success(result.getFailedUsers() == 0)
                .message(message)
                .data(result)
                .status(200)
                .timestamp(java.time.Instant.now())
                .build();

        return ResponseEntity.ok(response);
    }
}
