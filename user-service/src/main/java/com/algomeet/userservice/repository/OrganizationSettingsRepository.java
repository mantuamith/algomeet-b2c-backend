package com.algomeet.userservice.repository;

import com.algomeet.userservice.dto.OrganizationSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrganizationSettingsRepository
        extends JpaRepository<OrganizationSettings, Long> {
    Optional<OrganizationSettings> findTopByOrderByIdAsc();
}