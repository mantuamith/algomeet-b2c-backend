package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.dto.ApiResponse;
import com.algomeet.userservice.dto.UserRequest;
import com.algomeet.userservice.dto.UserResponse;
import com.algomeet.userservice.exception.BadRequestException;
import com.algomeet.userservice.exception.ResourceNotFoundException;
import com.algomeet.userservice.license.LicenseManagementService;
import com.algomeet.userservice.license.LicenseSeatService;
import com.algomeet.userservice.license.licensegaurd.LicenseGuard;
import com.algomeet.userservice.model.*;
import com.algomeet.userservice.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final UserDepartmentRepository userDepartmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final LicenseGuard licenseGuard;
    private final LicenseSeatService licenseSeatService;
    private final LicenseManagementService licenseService;


    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping("/license/upload")
    public ResponseEntity<ApiResponse<String>> uploadLicense(
            @RequestParam MultipartFile file) throws Exception {

        String result = licenseService.uploadAndValidate(file);

        return ResponseEntity.ok(
                ApiResponse.<String>builder()
                        .success(true)
                        .message("License uploaded successfully")
                        .data(result)
                        .status(200)
                        .timestamp(Instant.now())
                        .build()
        );
    }

    // ---------------- CREATE USER ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> createUser(@RequestBody UserRequest request) {

        licenseGuard.assertLicenseActive();
        licenseSeatService.assertSeatAvailable();

        // Soft-delete aware check
        if (userRepository.existsByEmailIgnoreCaseAndIsDeletedFalse(request.getEmail())) {
            throw new BadRequestException("Email already exists");
        }

        Role role = roleRepository.findByName(request.getRole())
                .orElseThrow(() -> new ResourceNotFoundException("Invalid role"));

        if(role.getId() == 1){
            return ResponseEntity.ok(
                    ApiResponse.<UserResponse>builder()
                            .success(false)
                            .message("Super Admin Can't be Created. Do not try again")
                            .data(null)
                            .status(200)
                            .timestamp(Instant.now())
                            .build());
        }

        User user = new User();
        user.setUserKey(UUID.randomUUID());
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRoleId(role.getId()); // ✅ only this needed
        user.setTenantId(request.getTenantId());
        user.setLang(request.getLang());

        user.setDob(request.getDob());
        user.setGender(request.getGender());

        // ✅ Save FIRST
        user = userRepository.save(user);

        String department = "";

        if (request.getDepartmentId() != null) {

            Department dept = departmentRepository.findById(request.getDepartmentId())
                    .filter(d -> !d.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

            UserDepartment mapping = new UserDepartment();
            mapping.setUserId(user.getId());
            mapping.setDepartmentId(dept.getId());

            userDepartmentRepository.save(mapping);

            department = dept.getName();
        }

        user.setDepartmentName(department);
        userRepository.save(user);

        UserResponse response = new UserResponse(user);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<UserResponse>builder()
                        .success(true)
                        .message("User created successfully")
                        .data(response)
                        .status(201)
                        .timestamp(Instant.now())
                        .build());
    }

    // ---------------- DELETE USER ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long id) {

        User user = userRepository.findById(id)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if(user.getRole().getId() == 1){
            return ResponseEntity.ok(
                    ApiResponse.<Void>builder()
                            .success(false)
                            .message("Super Admin Can't be Deleted. Do not try again")
                            .data(null)
                            .status(200)
                            .timestamp(Instant.now())
                            .build());
        }




        user.setDeleted(true);
        user.setActiveSessionId(null);
        user.setActiveDeviceId(null);
        user.setAccountStatus("INACTIVE");

        userRepository.save(user);

        userDepartmentRepository.deleteByUserId(user.getId());
        UserResponse response = new UserResponse(user);

        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("User deleted successfully. Seat released.")
                        .data(null)
                        .status(200)
                        .timestamp(Instant.now())
                        .build()
        );
    }
}