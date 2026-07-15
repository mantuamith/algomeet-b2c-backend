package com.algomeet.userservice.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;


import java.math.BigDecimal;

import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_key", nullable = false, columnDefinition = "uuid")
    private UUID userKey;

    private String firstName;
    private String lastName;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(name = "personal_room_id", length = 32)
    private String personalRoomId;

    @Column(nullable = false)
    private String password;

    @Column(unique = true)
    private String email;


    @Column(unique = true)
    private String phone;

    @Column(name = "google_sub", unique = true)
    private String googleSub;

    @Column(name = "apple_sub", unique = true)
    private String appleSub;

    /**
     * 0:any, 1:mobile, 2:web, 3:desktop
     * Matches Step-1R migration: login_type_policy SMALLINT NOT NULL DEFAULT 0
     */
    @Column(name = "login_type_policy", nullable = false)
    private Short loginTypePolicy = 0;

    @Column(name = "active_device_id", length = 128)
    private String activeDeviceId;

    @Column(name = "active_session_id", length = 128)
    private String activeSessionId;


    private String country;
    private String region;
    private String city;
    @Enumerated(EnumType.STRING)
    @Column(name = "gender")
    private GENDER gender;
    private Long dob;

    @Column(name = "is_email_verified", nullable = false)
    private boolean isEmailVerified = false;

    @Column(name = "is_phone_verified", nullable = false)
    private boolean isPhoneVerified = false;


    /**
     * Value can be (ANDROID, IOS, WEB. HARMONYOS)
     */
    private String deviceType;

    /**
     * FCM registration token for the active device. Used by notification-service
     * to deliver push notifications when the user has no live WebSocket session.
     */
    @Column(name = "device_token", length = 512)
    private String deviceToken;

    @Column(name = "account_status", length = 20)
    private String accountStatus = "PROVISIONED";

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", insertable = false, updatable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Role role;

    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted = false;


    @Column(name = "tenant_id", nullable = false, columnDefinition = "int default 0")
    private Integer tenantId = 0;
    
    /**
     * User preferred language
     */
    @Column(name = "lang", length = 5, nullable = false, columnDefinition = "VARCHAR(5) DEFAULT 'en'")
    private String lang;

    @PrePersist @PreUpdate
    void normalize() {
        if (username != null)
            username = username.trim().toLowerCase(Locale.ROOT);
        if (email != null)
            email    = email.trim().toLowerCase(Locale.ROOT);
        if (userKey == null) {
            userKey = java.util.UUID.randomUUID();
        }
        
        if (tenantId == null) {
            tenantId = 0;
        }

    }

}
