package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.dto.ApiResponse;
import com.algomeet.userservice.dto.UserRequest;
import com.algomeet.userservice.dto.UserResponse;
import com.algomeet.userservice.exception.BadRequestException;
import com.algomeet.userservice.exception.ResourceNotFoundException;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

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

    /**
     * Admin creates user directly (HR onboarding use-case)
     */
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> createUser(@RequestBody UserRequest request) {

        licenseGuard.assertLicenseActive();
        licenseSeatService.assertSeatAvailable();

        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new BadRequestException("Email already exists");
        }

        Role role = roleRepository.findByName(request.getRole())
                .orElseThrow(() -> new ResourceNotFoundException("Invalid role"));

        User user = new User();
        user.setUserKey(UUID.randomUUID());
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setRoleId(role.getId());
        user.setTenantId(request.getTenantId());
        user.setLang(request.getLang());

        user.setDob(request.getDob());
        user.setGender(request.getGender());
        userRepository.save(user);
        String department = "";

        if (request.getDepartmentId() != null) {

            Department dept = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

            UserDepartment mapping = new UserDepartment();
            mapping.setUserId(user.getId());
            mapping.setDepartmentId(dept.getId());
            department = dept.getName();
            userDepartmentRepository.save(mapping);
        }
        user.setDepartmentName(department);
        userRepository.save(user);


        UserResponse response = new UserResponse(user);

        ApiResponse<UserResponse> apiResponse =
                new ApiResponse<>(true, "User created successfully", response);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(apiResponse);
    }
}
