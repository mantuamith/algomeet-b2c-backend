package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.model.Department;
import com.algomeet.userservice.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/departments")
@RequiredArgsConstructor
public class AdminDepartmentController {

    private final DepartmentRepository departmentRepository;

    // ---------------- CREATE ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @PostMapping
    public ResponseEntity<Department> create(@RequestBody Department dept) {

        dept.setId(null);
        dept.setDeleted(false);
        dept.setStatus("ACTIVE");

        return ResponseEntity.ok(departmentRepository.save(dept));
    }

    // ---------------- LIST ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @GetMapping
    public ResponseEntity<List<Department>> list() {

        return ResponseEntity.ok(
                departmentRepository.findByIsDeletedFalse()
        );
    }

    // ---------------- UPDATE ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<Department> update(
            @PathVariable Long id,
            @RequestBody Department req
    ) {

        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));

        dept.setName(req.getName());
        dept.setDescription(req.getDescription());

        return ResponseEntity.ok(departmentRepository.save(dept));
    }

    // ---------------- DELETE ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));

        dept.setDeleted(true);
        dept.setStatus("INACTIVE");

        departmentRepository.save(dept);

        return ResponseEntity.noContent().build();
    }
}