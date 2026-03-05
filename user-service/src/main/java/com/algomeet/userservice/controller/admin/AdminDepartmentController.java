package com.algomeet.userservice.controller.admin;

import com.algomeet.userservice.model.Department;
import com.algomeet.userservice.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/departments")
@RequiredArgsConstructor
public class AdminDepartmentController {

    private final DepartmentRepository departmentRepository;

    // Create Department
    @PostMapping
    public ResponseEntity<Department> create(@RequestBody Department dept) {

        dept.setId(dept.getId());
        dept.setDeleted(false);
        dept.setStatus("ACTIVE");

        return ResponseEntity.ok(departmentRepository.save(dept));
    }

    // List Departments
    @GetMapping
    public ResponseEntity<List<Department>> list() {
        return ResponseEntity.ok(departmentRepository.findByIsDeletedFalse());
    }

    // Update Department
    @PutMapping("/{id}")
    public ResponseEntity<Department> update(@PathVariable Long id,
                                             @RequestBody Department req) {

        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));

        dept.setName(req.getName());
        dept.setDescription(req.getDescription());

        return ResponseEntity.ok(departmentRepository.save(dept));
    }

    // Soft Delete Department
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
