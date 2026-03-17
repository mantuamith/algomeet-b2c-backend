package com.algomeet.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DepartmentAssignmentResponse {

    private Long userId;
    private Long departmentId;
    private String departmentName;
}