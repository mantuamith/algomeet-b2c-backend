package com.algomeet.userservice.dto;

import com.algomeet.userservice.model.GENDER;
import com.algomeet.userservice.model.User;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UserResponse {
    private Long id;
    private String username;
    private String email;
    private String password;
    private String role;
    private boolean enabled;
    private String activeDeviceId;
    private String googleSub;
    private String appleSub;


    /**
     * Coming from Apple APN, or Google Firebase
     */
    private String deviceToken;
    /**
     * Value can be (ANDROID, IOS, WEB. HARMONYOS)
     */
    private String deviceType;

    private String userKey;
    private String accountStatus;



    // NEW: expose loginTypePolicy so auth-service can enforce device policy
    private Short loginTypePolicy;

    private Integer tenantId;
    
    private String lang;
    private GENDER gender;
    private Long dob;

    public UserResponse(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.email = user.getEmail();
        this.password = user.getPassword();
        this.loginTypePolicy = user.getLoginTypePolicy(); // <-- added
        this.role = user.getRole() != null ? user.getRole().getName() : null;
        this.activeDeviceId = user.getActiveDeviceId();
        this.googleSub = user.getGoogleSub();
        this.appleSub = user.getAppleSub();
        this.deviceToken = user.getDeviceToken();
        this.deviceType = user.getDeviceType();

        if(user.getUserKey() != null) {
        	this.userKey = user.getUserKey().toString();
        }
        this.accountStatus = user.getAccountStatus();
        
        this.tenantId = user.getTenantId();
        this.lang = user.getLang();
        this.gender = user.getGender();
        this.dob = user.getDob();
    }
}
