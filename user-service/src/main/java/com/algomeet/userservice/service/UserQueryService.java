package com.algomeet.userservice.service;

import com.algomeet.userservice.dto.PageResponse;
import com.algomeet.userservice.dto.UserResponse;
import com.algomeet.userservice.repository.UserRepository;
import com.algomeet.userservice.repository.UserSearchProjection;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserQueryService {

    private final UserRepository userRepository;

    public PageResponse<UserResponse> searchUsers(int page, int size) {

        Pageable pageable = PageRequest.of(page, size);

        Page<UserSearchProjection> result =
                userRepository.searchUsers(pageable);

        List<UserResponse> users = result.getContent().stream()
                .map(p -> {

                    UserResponse r = new UserResponse();

                    r.setId(p.getId());
                    r.setUsername(p.getUsername());
                    r.setEmail(p.getEmail());
                    r.setPassword(p.getPassword());
                    r.setRole(p.getRole());
                    r.setEnabled(Boolean.TRUE.equals(p.getEnabled()));
                    r.setActiveDeviceId(p.getActiveDeviceId());

                    if (p.getUserKey() != null)
                        r.setUserKey(p.getUserKey().toString());

                    r.setLoginTypePolicy(p.getLoginTypePolicy());
                    r.setTenantId(p.getTenantId());
                    r.setLang(p.getLang());
                    r.setPasswordResetRequired(p.getPasswordResetRequired());
                    r.setAccountStatus(p.getAccountStatus());

                    // department
                    r.setDepartmentName(p.getDepartmentName());

                    return r;
                }).toList();

        return PageResponse.<UserResponse>builder()
                .content(users)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .last(result.isLast())
                .build();
    }
}