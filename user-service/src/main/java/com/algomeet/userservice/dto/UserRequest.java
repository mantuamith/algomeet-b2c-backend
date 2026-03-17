package com.algomeet.userservice.dto;

import com.algomeet.userservice.model.GENDER;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserRequest {

    private String email;
    private String phone;
    private String username;
    private String password;              // already BCrypted

    private String country;
    private String state;
    private String city;
    private String pinCode;

    private Boolean isEmailVerified;      // from auth-service channel
    private Boolean isPhoneVerified;

    private Integer loginTypePolicy;

    // -------- Role (String from Auth → resolved to role_id internally) --------
    private String role;

    // keep for now (used in JWT + existing flow)
    private Integer tenantId;

    /** User preferred language */
    private String lang;


    // Used to assign user to department during creation
    private Long departmentId;

    //Set to true if user is a new user
    private GENDER gender;

    private Long dob;
}
