package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.dto.ApiResponse;
import com.algomeet.userservice.dto.DepartmentAssignmentResponse;
import com.algomeet.userservice.exception.ResourceNotFoundException;
import com.algomeet.userservice.model.Department;
import com.algomeet.userservice.model.User;
import com.algomeet.userservice.model.UserDepartment;
import com.algomeet.userservice.repository.DepartmentRepository;
import com.algomeet.userservice.repository.UserDepartmentRepository;
import com.algomeet.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserDepartmentController {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final UserDepartmentRepository userDepartmentRepository;

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @PutMapping("/{userId}/department/{departmentId}")
    public ResponseEntity<ApiResponse<Void>> assignDepartment(
            @PathVariable Long userId,
            @PathVariable Long departmentId) {

        User user = userRepository.findById(userId)
                .filter(u -> !u.isDeleted()) // ✅ important
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Department dept = departmentRepository.findById(departmentId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        userDepartmentRepository.deleteAllByUserId(userId);

        UserDepartment mapping = new UserDepartment();
        mapping.setUserId(userId);
        mapping.setDepartmentId(departmentId);

        userDepartmentRepository.save(mapping);

        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Department assigned successfully")
                        .data(null)
                        .status(200)
                        .timestamp(java.time.Instant.now())
                        .build()
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @GetMapping("/{userId}/department")
    public ResponseEntity<ApiResponse<DepartmentAssignmentResponse>> getUserDepartment(
            @PathVariable Long userId) {

        User user = userRepository.findById(userId)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<UserDepartment> mappings = userDepartmentRepository.findByUserId(userId);

        if (mappings.isEmpty()) {
            throw new ResourceNotFoundException("User has no department assigned");
        }

        Long deptId = mappings.get(0).getDepartmentId();

        Department dept = departmentRepository.findById(deptId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        DepartmentAssignmentResponse response =
                new DepartmentAssignmentResponse(userId, deptId, dept.getName());

        return ResponseEntity.ok(
                ApiResponse.<DepartmentAssignmentResponse>builder()
                        .success(true)
                        .message("User department fetched successfully")
                        .data(response)
                        .status(200)
                        .timestamp(java.time.Instant.now())
                        .build()
        );
    }
}