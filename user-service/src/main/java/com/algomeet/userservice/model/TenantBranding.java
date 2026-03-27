package com.algomeet.userservice.model;

import jakarta.persistence.*;
import lombok.Data;


import java.time.Instant;

@Entity
@Table(name = "tenant_branding")
@Data
public class TenantBranding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", unique = true)
    private Integer tenantId = 0;

    private String brandName;

    private boolean logoUploaded;

    private String logoPath;

    private Instant updatedAt = Instant.now();
}