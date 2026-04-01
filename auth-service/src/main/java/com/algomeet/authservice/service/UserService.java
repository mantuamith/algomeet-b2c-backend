package com.algomeet.authservice.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.algomeet.authservice.dto.AdminPasswordResetResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import com.algomeet.authservice.client.UserClient;
import com.algomeet.authservice.dto.PageResponse;
import com.algomeet.authservice.dto.SearchUsersFilter;
import com.algomeet.authservice.dto.UserResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
	private final UserClient userClient;
	
	public PageResponse<UserResponse> searchUsers(SearchUsersFilter filter) {
		PageResponse<UserResponse> rawPage =
				userClient.findAll(filter.getPage(), filter.getSize()).getBody();

		assert rawPage != null;

		List<UserResponse> users = rawPage.getContent();

        return PageResponse.<UserResponse>builder()
                .content(users)
                .page(rawPage.getPage())
                .size(rawPage.getSize())
                .totalElements(rawPage.getTotalElements())
                .totalPages(rawPage.getTotalPages())
                .last(rawPage.isLast())
                .build();
	}
	
	public UserResponse findUserById(Long id) {
		UserResponse resp = userClient.findUserById(id);		
		return resp;
	}
	
	public UserResponse findUserByUserKey(UUID userKey) {
		UserResponse resp = userClient.findUserByUserKey(userKey);		
		return resp;
	}

    public AdminPasswordResetResponse resetPasswordToDefault(Long id) {
        UserResponse user = userClient.resetPasswordToDefault(id);

        return AdminPasswordResetResponse.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .passwordResetRequired(Boolean.TRUE.equals(user.getPasswordResetRequired()))
                .build();
    }
}
