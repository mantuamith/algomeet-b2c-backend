package com.algomeet.authservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class QrLoginApprovalRequest {

    @Schema(description = "Approve or reject the pending QR pairing request.", example = "true")
    private Boolean approve = Boolean.TRUE;
}
