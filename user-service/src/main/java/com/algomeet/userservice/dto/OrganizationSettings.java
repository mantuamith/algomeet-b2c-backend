package com.algomeet.userservice.dto;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "organization_settings")
@Data
public class OrganizationSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String domain;
    private String supportEmail;
    private String supportPhone;
    private String brandName;
    private String logoUrl;
}