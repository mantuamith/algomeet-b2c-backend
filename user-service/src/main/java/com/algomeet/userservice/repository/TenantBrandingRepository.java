package com.algomeet.userservice.repository;

import com.algomeet.userservice.model.TenantBranding;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TenantBrandingRepository extends JpaRepository<TenantBranding, Long> {
    Optional<TenantBranding> findByTenantId(Integer tenantId);
}