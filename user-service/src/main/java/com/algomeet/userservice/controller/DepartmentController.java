package com.algomeet.userservice.controller;

import com.algomeet.userservice.model.Department;
import com.algomeet.userservice.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/internal/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentRepository departmentRepository;

    // ---------------- CREATE ----------------
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping
    public ResponseEntity<Department> create(@RequestBody Department dept) {

        dept.setId(null); // ensure new record
        dept.setDeleted(false);
        dept.setStatus("ACTIVE");

        Department saved = departmentRepository.save(dept);
        return ResponseEntity.ok(saved);
    }

    // ---------------- LIST ACTIVE ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @GetMapping
    public ResponseEntity<List<Department>> list() {
        return ResponseEntity.ok(departmentRepository.findByIsDeletedFalse());
    }

    // ---------------- GET BY ID ----------------
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<Department> get(@PathVariable Long id) {

        Department dept = departmentRepository.findById(id)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new RuntimeException("Department not found"));

        return ResponseEntity.ok(dept);
    }

    // ---------------- UPDATE ----------------
    @PutMapping("/{id}")
    public ResponseEntity<Department> update(@PathVariable Long id,
                                             @RequestBody Department req) {

        Department dept = departmentRepository.findById(id)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new RuntimeException("Department not found"));

        dept.setName(req.getName());
        dept.setDescription(req.getDescription());

        Department updated = departmentRepository.save(dept);
        return ResponseEntity.ok(updated);
    }

    // ---------------- SOFT DELETE ----------------
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> softDelete(@PathVariable Long id) {

        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));

        dept.setDeleted(true);
        dept.setStatus("INACTIVE");

        departmentRepository.save(dept);
        return ResponseEntity.noContent().build();
    }
}
