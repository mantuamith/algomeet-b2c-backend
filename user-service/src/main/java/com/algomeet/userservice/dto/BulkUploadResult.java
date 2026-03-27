package com.algomeet.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BulkUploadResult {

    private int totalRows;
    private int createdUsers;
    private int failedUsers;
    private List<String> errors;
}