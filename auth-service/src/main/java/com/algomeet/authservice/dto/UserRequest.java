package com.algomeet.authservice.dto;

import org.springframework.security.access.AccessDeniedException;

import com.algomeet.authservice.enums.UserRole;
import com.algomeet.authservice.util.SecurityUtil;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserRequest implements SecuredDto{
    private String email;
    private String phone;
    private String firstName;
    private String lastName;
    private String username;
    private String password;          // already BCrypt

    private String googleSub;
    private String appleSub;

    private String country;
    private String state;
    private String city;
    private String pinCode;


    private Boolean isEmailVerified;
    private Boolean isPhoneVerified;
    private Integer loginTypePolicy;  // from config if you enforce one
    
    private String role;
    private Integer tenantId;
    
    /** User preferred language */
    private String lang;
    
	@Override
	public void secured() {		
		// If user not admin
		if (!SecurityUtil.isUserHasAdminRole()) {
			setRole(UserRole.ROLE_USER.name());
			setTenantId(null);	// Use default tenant Id
		}	
		
		if (role != null 
				&& (UserRole.ROLE_SA.name().equals(role.trim().toUpperCase())
						|| "SA".equals(role.trim().toUpperCase()))){
			throw new AccessDeniedException("Not allowed to create user with SA role");
		}
	}
}
