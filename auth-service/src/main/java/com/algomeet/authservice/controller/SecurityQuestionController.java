package com.algomeet.authservice.controller;

import java.util.List;
import java.util.Objects;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.algomeet.authservice.controller.swagger.SecurityQuestionControllerDoc;
import com.algomeet.authservice.dto.CommonResponse;
import com.algomeet.authservice.dto.SecurityQuestionRequest;
import com.algomeet.authservice.dto.SecurityQuestionResponse;
import com.algomeet.authservice.enums.ResponseCode;
import com.algomeet.authservice.service.SecurityQuestionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@RestController
@RequestMapping("/auth/security-questions")
@SecurityRequirement(name = "bearerAuth")
public class SecurityQuestionController implements SecurityQuestionControllerDoc {

    private final SecurityQuestionService securityQuestionService;

    // ===============================
    // ✅ CREATE
    // ===============================
    @PostMapping
    @PreAuthorize("hasAnyRole('SA','ADMIN','SUPER_ADMIN')")
    public ResponseEntity<CommonResponse<SecurityQuestionResponse>> create(
            @Valid @RequestBody SecurityQuestionRequest request) {

        if (Objects.nonNull(securityQuestionService.getById(request.getId()))) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(CommonResponse.failure(ResponseCode.SECURITY_QUESTION_ID_EXISTS));
        }

        SecurityQuestionResponse response = securityQuestionService.create(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CommonResponse.success(ResponseCode.ADD_SECURITY_QUESTION_SUCCESS, response));
    }

    // ===============================
    // ✅ GET BY ID
    // ===============================
    @GetMapping("/{id}")
    public ResponseEntity<CommonResponse<SecurityQuestionResponse>> getById(@PathVariable String id) {

        SecurityQuestionResponse response = securityQuestionService.getById(id);

        return ResponseEntity.ok(
                CommonResponse.success(ResponseCode.SUCCESS, response)
        );
    }

    // ===============================
    // ✅ GET ALL
    // ===============================
    @GetMapping
    public ResponseEntity<CommonResponse<List<SecurityQuestionResponse>>> getAll() {

        List<SecurityQuestionResponse> response = securityQuestionService.getAll();

        return ResponseEntity.ok(
                CommonResponse.success(ResponseCode.SUCCESS, response)
        );
    }

    // ===============================
    // ✅ UPDATE
    // ===============================
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SA','ADMIN','SUPER_ADMIN')")
    public ResponseEntity<CommonResponse<SecurityQuestionResponse>> update(
            @PathVariable String id,
            @RequestBody SecurityQuestionRequest request) {

        SecurityQuestionResponse response = securityQuestionService.update(id, request);

        return ResponseEntity.ok(
                CommonResponse.success(ResponseCode.UPDATE_SECURITY_QUESTION_SUCCESS, response)
        );
    }

    // ===============================
    // ✅ DELETE
    // ===============================
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SA','ADMIN','SUPER_ADMIN')")
    public ResponseEntity<CommonResponse<?>> delete(@PathVariable String id) {

        securityQuestionService.delete(id);

        return ResponseEntity.ok(
                CommonResponse.success(ResponseCode.DELETE_SECURITY_QUESTION_SUCCESS, null)
        );
    }
}