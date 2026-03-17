package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.dto.ApiResponse;
import com.algomeet.userservice.dto.DepartmentResponse;
import com.algomeet.userservice.exception.ResourceNotFoundException;
import com.algomeet.userservice.model.Department;
import com.algomeet.userservice.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/departments")
@RequiredArgsConstructor
public class AdminDepartmentController {

    private final DepartmentRepository departmentRepository;

    // ---------------- CREATE ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse<DepartmentResponse>> create(@RequestBody Department dept) {

        dept.setId(null);
        dept.setDeleted(false);
        dept.setStatus("ACTIVE");

        Department saved = departmentRepository.save(dept);

        return ResponseEntity.status(HttpStatus.OK)
                .body(new ApiResponse<>(
                        true,
                        "Department created successfully",
                        new DepartmentResponse(saved)
                ));
    }

    // ---------------- LIST ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<DepartmentResponse>>> list() {

        List<DepartmentResponse> departments =
                departmentRepository.findByIsDeletedFalse()
                        .stream()
                        .map(DepartmentResponse::new)
                        .collect(Collectors.toList());

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Departments fetched successfully",
                        departments
                )
        );
    }

    // ---------------- UPDATE ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<DepartmentResponse>> update(
            @PathVariable Long id,
            @RequestBody Department req
    ) {

        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        dept.setName(req.getName());
        dept.setDescription(req.getDescription());

        Department updated = departmentRepository.save(dept);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Department updated successfully",
                        new DepartmentResponse(updated)
                )
        );
    }

    // ---------------- DELETE ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {

        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        dept.setDeleted(true);
        dept.setStatus("INACTIVE");

        departmentRepository.save(dept);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Department deleted successfully",
                        null
                )
        );
    }
}