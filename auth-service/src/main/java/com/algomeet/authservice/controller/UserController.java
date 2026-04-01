package com.algomeet.authservice.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.algomeet.authservice.controller.swagger.UserControllerDoc;
import com.algomeet.authservice.dto.AdminPasswordResetResponse;
import com.algomeet.authservice.dto.CommonResponse;
import com.algomeet.authservice.dto.SearchUsersFilter;
import com.algomeet.authservice.dto.UserResponse;
import com.algomeet.authservice.enums.ResponseCode;
import com.algomeet.authservice.service.UserService;

import lombok.AllArgsConstructor;

@RequestMapping("/auth/users")
@RestController
@AllArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class UserController implements UserControllerDoc {

	private UserService userService;

	// ===============================
	// ✅ SEARCH USERS
	// ===============================
	@GetMapping
	@PreAuthorize("hasAnyRole('SUPER_ADMIN','SA','ADMIN')")
	public ResponseEntity<CommonResponse<?>> getUsers(SearchUsersFilter filter) {

		Object result = userService.searchUsers(filter);

		return ResponseEntity.ok(
				CommonResponse.success(ResponseCode.SUCCESS, result)
		);
	}

	// ===============================
	// ✅ GET BY ID
	// ===============================
	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN','SA','ADMIN')")
	public ResponseEntity<CommonResponse<UserResponse>> findById(@PathVariable Long id) {

		UserResponse user = userService.findUserById(id);

		return ResponseEntity.ok(
				CommonResponse.success(ResponseCode.SUCCESS, user)
		);
	}

	// ===============================
	// ✅ GET BY USER KEY
	// ===============================
	@GetMapping("/by-user-key/{userKey}")
	@PreAuthorize("hasAnyRole('SUPER_ADMIN','SA','ADMIN')")
	public ResponseEntity<CommonResponse<UserResponse>> getUserByUserKey(
			@PathVariable UUID userKey) {

		UserResponse user = userService.findUserByUserKey(userKey);

		return ResponseEntity.ok(
				CommonResponse.success(ResponseCode.SUCCESS, user)
		);
	}

    @PutMapping("/{id}/reset-password")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SA','ADMIN')")
    public ResponseEntity<CommonResponse<AdminPasswordResetResponse>> resetPasswordToDefault(
            @PathVariable Long id) {

        AdminPasswordResetResponse response = userService.resetPasswordToDefault(id);

        return ResponseEntity.ok(
                CommonResponse.success(ResponseCode.AUTH_ADMIN_PASSWORD_RESET_SUCCESS, response)
        );
    }
}
