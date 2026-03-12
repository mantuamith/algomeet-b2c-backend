package com.algomeet.userservice.repository;

import java.util.UUID;

public interface UserSearchProjection {

    Long getId();

    String getUsername();

    String getEmail();

    String getPassword();

    String getRole();

    Boolean getEnabled();

    String getActiveDeviceId();

    UUID getUserKey();

    Short getLoginTypePolicy();

    Integer getTenantId();

    String getLang();

    Boolean getPasswordResetRequired();

    String getAccountStatus();

    String getDepartmentName();

}