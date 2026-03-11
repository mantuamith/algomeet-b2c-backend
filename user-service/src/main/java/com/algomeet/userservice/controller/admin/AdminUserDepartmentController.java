package com.algomeet.userservice.controller.admin;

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

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserDepartmentController {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final UserDepartmentRepository userDepartmentRepository;

    // Assign / Change Department
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @PutMapping("/{userId}/department/{departmentId}")
    public ResponseEntity<?> assignDepartment(@PathVariable Long userId,
                                              @PathVariable Long departmentId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Department dept = departmentRepository.findById(departmentId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new RuntimeException("Department not found"));

        // Remove old mapping (1 department per user)
        userDepartmentRepository.deleteAllByUserId(userId);

        // Create new mapping
        UserDepartment mapping = new UserDepartment();
        mapping.setUserId(userId);
        mapping.setDepartmentId(departmentId);

        userDepartmentRepository.save(mapping);

        return ResponseEntity.ok("Department assigned successfully");
    }
}
