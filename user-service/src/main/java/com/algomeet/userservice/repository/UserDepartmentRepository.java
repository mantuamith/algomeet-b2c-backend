package com.algomeet.userservice.repository;

import com.algomeet.userservice.model.UserDepartment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserDepartmentRepository extends JpaRepository<UserDepartment, Long> {

    List<UserDepartment> findByDepartmentId(Long departmentId);

    List<UserDepartment> findByUserId(Long userId);

    void deleteAllByUserId(Long userId);

    void deleteByUserId(Long id);
}
