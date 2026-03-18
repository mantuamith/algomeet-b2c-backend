package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.dto.ApiResponse;
import com.algomeet.userservice.dto.DepartmentResponse;
import com.algomeet.userservice.exception.BadRequestException;
import com.algomeet.userservice.exception.ResourceNotFoundException;
import com.algomeet.userservice.model.Department;
import com.algomeet.userservice.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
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

        String normalizedName = dept.getName().trim();

        if (departmentRepository.existsByNameIgnoreCaseAndIsDeletedFalse(normalizedName)) {
            throw new BadRequestException("Department already exists: " + normalizedName);
        }

        dept.setId(null);
        dept.setName(normalizedName);
        dept.setDeleted(false);
        dept.setStatus("ACTIVE");

        Department saved = departmentRepository.save(dept);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<DepartmentResponse>builder()
                        .success(true)
                        .message("Department created successfully")
                        .data(new DepartmentResponse(saved))
                        .status(201)
                        .timestamp(Instant.now())
                        .build());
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
                ApiResponse.<List<DepartmentResponse>>builder()
                        .success(true)
                        .message("Departments fetched successfully")
                        .data(departments)
                        .status(200)
                        .timestamp(Instant.now())
                        .build()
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
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        String newName = req.getName().trim();

        // 🔥 Prevent duplicate rename
        boolean exists = departmentRepository
                .existsByNameIgnoreCaseAndIsDeletedFalse(newName);

        if (exists && !dept.getName().equalsIgnoreCase(newName)) {
            throw new BadRequestException("Department already exists: " + newName);
        }

        dept.setName(newName);
        dept.setDescription(req.getDescription());

        Department updated = departmentRepository.save(dept);

        return ResponseEntity.ok(
                ApiResponse.<DepartmentResponse>builder()
                        .success(true)
                        .message("Department updated successfully")
                        .data(new DepartmentResponse(updated))
                        .status(200)
                        .timestamp(Instant.now())
                        .build()
        );
    }

    // ---------------- DELETE ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {

        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        if (dept.isDeleted()) {
            throw new ResourceNotFoundException("Department already deleted");
        }

        dept.setDeleted(true);
        dept.setStatus("INACTIVE");

        departmentRepository.save(dept);

        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Department deleted successfully")
                        .data(null)
                        .status(200)
                        .timestamp(Instant.now())
                        .build()
        );
    }
}