package com.algomeet.userservice.repository;
import java.util.Optional;

import com.algomeet.userservice.model.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    List<Department> findByIsDeletedFalse();

    Optional<Department> findByNameAndIsDeletedFalse(String name);

    boolean existsByNameIgnoreCaseAndIsDeletedFalse(String name);
}
