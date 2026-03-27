package com.algomeet.authservice.controller;

import java.io.UnsupportedEncodingException;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.UUID;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import com.algomeet.authservice.controller.swagger.UserSecurityQuestionControllerDoc;
import com.algomeet.authservice.dto.*;
import com.algomeet.authservice.enums.ResponseCode;
import com.algomeet.authservice.service.UserSecurityQuestionService;
import com.algomeet.authservice.util.SecurityQuestionSha256Util;
import com.algomeet.authservice.util.SecurityUtil;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth/user-security-questions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class UserSecurityQuestionController implements UserSecurityQuestionControllerDoc {

	private final UserSecurityQuestionService userSecurityQuestionService;

	// ===============================
	// ✅ CREATE SINGLE
	// ===============================
	@PostMapping
	public ResponseEntity<CommonResponse<UserSecurityQuestionResponse>> create(
			@Valid @RequestBody UserSecurityQuestionRequest request) {

		UUID userKey = SecurityUtil.getUserKey();
		request.setUserProfileId(userKey.toString());

		if (Objects.nonNull(
				userSecurityQuestionService.getByUserProfileIdAndQuestionId(userKey, request.getSecurityQuestionId()))) {

			return ResponseEntity.status(HttpStatus.CONFLICT)
					.body(CommonResponse.failure(ResponseCode.USER_SECURITY_QUESTION_ID_EXISTS));
		}

		UserSecurityQuestionResponse resp = userSecurityQuestionService.create(request);
		maskAnswer(resp);

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(CommonResponse.success(ResponseCode.ADD_USER_SECURITY_QUESTION_SUCCESS, resp));
	}

	// ===============================
	// ✅ CREATE BULK
	// ===============================
	@PostMapping("/batch")
	public ResponseEntity<CommonResponse<List<UserSecurityQuestionResponse>>> create(
			@RequestBody List<UserSecurityQuestionRequest> requests) {

		UUID userKey = SecurityUtil.getUserKey();

		if (CollectionUtils.isEmpty(requests)) {
			return ResponseEntity.badRequest()
					.body(CommonResponse.failure(ResponseCode.USER_SECURITY_QUESTION_VERIFY_FAILED));
		}

		for (UserSecurityQuestionRequest r : requests) {
			if (Objects.nonNull(
					userSecurityQuestionService.getByUserProfileIdAndQuestionId(userKey, r.getSecurityQuestionId()))) {

				return ResponseEntity.status(HttpStatus.CONFLICT)
						.body(CommonResponse.failure(ResponseCode.USER_SECURITY_QUESTION_ID_EXISTS));
			}
		}

		List<UserSecurityQuestionResponse> respList = new ArrayList<>();

		for (UserSecurityQuestionRequest request : requests) {
			request.setUserProfileId(userKey.toString());
			UserSecurityQuestionResponse created = userSecurityQuestionService.create(request);
			maskAnswer(created);
			respList.add(created);
		}

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(CommonResponse.success(ResponseCode.ADD_USER_SECURITY_QUESTION_SUCCESS, respList));
	}

	// ===============================
	// ✅ GET ALL (CURRENT USER)
	// ===============================
	@GetMapping
	public ResponseEntity<CommonResponse<List<UserSecurityQuestionResponse>>> getByUserProfileId() {

		UUID userKey = SecurityUtil.getUserKey();

		List<UserSecurityQuestionResponse> respList =
				userSecurityQuestionService.getByUserProfileId(userKey);

		if (!CollectionUtils.isEmpty(respList)) {
			respList.forEach(UserSecurityQuestionController::maskAnswer);
		}

		return ResponseEntity.ok(
				CommonResponse.success(ResponseCode.SUCCESS, respList)
		);
	}

	// ===============================
	// ❌ DEPRECATED
	// ===============================
	@Deprecated
	@GetMapping("/{userProfileId}")
	public ResponseEntity<CommonResponse<List<UserSecurityQuestionResponse>>> getByUserProfileId(
			@PathVariable UUID userProfileId) {
		return getByUserProfileId();
	}

	// ===============================
	// ✅ DELETE
	// ===============================
	@PreAuthorize("hasAnyRole('SA','ADMIN')")
	@DeleteMapping("/{userProfileId}")
	public ResponseEntity<CommonResponse<UserSecurityQuestionResponse>> deleteByUserProfileId(@PathVariable UUID userProfileId) {

		userSecurityQuestionService.deleteByUserProfileId(userProfileId);

		return ResponseEntity.ok(
				CommonResponse.success(ResponseCode.DELETE_USER_SECURITY_QUESTION_SUCCESS, null)
		);
	}

	// ===============================
	// ❌ DEPRECATED
	// ===============================
	@Deprecated
	@GetMapping("/{userProfileId}/{securityQuestionId}")
	public ResponseEntity<CommonResponse<UserSecurityQuestionResponse>> getByUserProfileIdAndQuestionId(
			@PathVariable UUID userProfileId,
			@PathVariable String securityQuestionId) {

		UUID userKey = SecurityUtil.getUserKey();

		UserSecurityQuestionResponse resp =
				userSecurityQuestionService.getByUserProfileIdAndQuestionId(userKey, securityQuestionId);

		if (resp == null) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(CommonResponse.failure(ResponseCode.USER_SECURITY_QUESTION_ID_NOT_FOUND));
		}

		maskAnswer(resp);

		return ResponseEntity.ok(
				CommonResponse.success(ResponseCode.SUCCESS, resp)
		);
	}

	// ===============================
	// ❌ DEPRECATED VERIFY
	// ===============================
	@Deprecated
	@PostMapping("/{userProfileId}/{securityQuestionId}/verify-answer")
	public ResponseEntity<CommonResponse<VerifySecurityQuestionResponse>> verifyAnswer(
			@PathVariable UUID userProfileId,
			@PathVariable String securityQuestionId,
			@Valid @RequestBody VerifySecurityQuestionRequest request) throws UnsupportedEncodingException, NoSuchAlgorithmException {

		return verifyAnswer(securityQuestionId, request);
	}

	// ===============================
	// ✅ VERIFY
	// ===============================
	@PostMapping("/{securityQuestionId}/verify-answer")
	public ResponseEntity<CommonResponse<VerifySecurityQuestionResponse>> verifyAnswer(
			@PathVariable String securityQuestionId,
			@Valid @RequestBody VerifySecurityQuestionRequest request) {

		UUID userKey = SecurityUtil.getUserKey();

		UserSecurityQuestionResponse saved =
				userSecurityQuestionService.getByUserProfileIdAndQuestionId(userKey, securityQuestionId);

		if (saved == null) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(CommonResponse.failure(ResponseCode.USER_SECURITY_QUESTION_ID_NOT_FOUND));
		}

		boolean valid;

		if (SecurityQuestionSha256Util.isValidSha256Format(saved.getAnswer())) {
            try {
                valid = SecurityQuestionSha256Util.verifyAnswer(request.getAnswer(), saved.getAnswer());
            } catch (NoSuchAlgorithmException e) {
                throw new RuntimeException(e);
            } catch (UnsupportedEncodingException e) {
                throw new RuntimeException(e);
            }
        } else {
			valid = saved.getAnswer() != null
					&& request.getAnswer() != null
					&& saved.getAnswer().equalsIgnoreCase(request.getAnswer().trim());
		}

		VerifySecurityQuestionResponse response = new VerifySecurityQuestionResponse(
				valid,
				valid
						? ResponseCode.USER_SECURITY_QUESTION_VERIFY_SUCCESS.getMessage()
						: ResponseCode.USER_SECURITY_QUESTION_VERIFY_FAILED.getMessage()
		);

		return ResponseEntity.ok(
				CommonResponse.success(ResponseCode.SUCCESS, response)
		);
	}

	// ===============================
	// 🔒 MASK ANSWER
	// ===============================
	private static void maskAnswer(UserSecurityQuestionResponse resp) {
		if (resp != null) resp.setAnswer("***");
	}
}