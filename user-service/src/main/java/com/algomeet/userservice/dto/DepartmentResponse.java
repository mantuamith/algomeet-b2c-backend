package com.algomeet.userservice.dto;

import com.algomeet.userservice.model.Department;
import lombok.Data;

@Data
public class DepartmentResponse {

    private Long id;
    private String name;
    private String description;
    private String status;

    public DepartmentResponse(Department dept) {
        this.id = dept.getId();
        this.name = dept.getName();
        this.description = dept.getDescription();
        this.status = dept.getStatus();
    }
}