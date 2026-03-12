package com.algomeet.authservice.dto;

import java.util.Map;
import java.util.UUID;

import lombok.Builder;
import org.springframework.security.access.AccessDeniedException;

import com.algomeet.authservice.enums.UserRole;
import com.algomeet.authservice.util.SecurityUtil;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
public class UserResponse implements SecuredDto{
    private Long id;
    private String username;
    private String email;
    private String phone;
    private String password;
    private String role;
    private boolean enabled;
    private Short loginTypePolicy;
    private String activeDeviceId;
    private UUID userKey;
    private String departmentName;
    /**
     * Coming from Apple APN, or Google Firebase
     */
    private String deviceToken;
    /**
     * Value can be (ANDROID, IOS, WEB. HARMONYOS)
     */
    private String deviceType;
    private Integer tenantId;
    private String lang;
    private Boolean passwordResetRequired;
    private String accountStatus;

    @SuppressWarnings("unchecked")
    public UserResponse(Map<String, Object> map) {
        if (map == null) return;

        this.id = map.get("id") != null ? ((Number) map.get("id")).longValue() : null;
        this.username = (String) map.get("username");
        this.email = (String) map.get("email");
        this.activeDeviceId = (String) map.get("activeDeviceId");

        // loginTypePolicy (can come as Integer / String)
        Object ltp = map.get("loginTypePolicy");
        if (ltp instanceof Number) {
            this.loginTypePolicy = ((Number) ltp).shortValue();
        } else if (ltp instanceof String) {
            try {
                this.loginTypePolicy = Short.valueOf((String) ltp);
            } catch (NumberFormatException ignored) {}
        }

        Object dept = map.get("departmentName");
        if (dept != null) {
            this.departmentName = dept.toString();
        }

        // ✅ FIXED — safely read Boolean
        Object prr = map.get("passwordResetRequired");
        if (prr instanceof Boolean) {
            this.passwordResetRequired = (Boolean) prr;
        } else if (prr instanceof String) {
            this.passwordResetRequired = Boolean.parseBoolean((String) prr);
        }

        // ✅ FIXED — safely read String
        Object status = map.get("accountStatus");
        if (status != null) {
            this.accountStatus = status.toString();
        }

        // role & enabled optional
        this.role = (String) map.get("role");

        Object enabledVal = map.get("enabled");
        this.enabled = enabledVal instanceof Boolean && (Boolean) enabledVal;

        Object tenant = map.get("tenantId");
        if (tenant instanceof Number) {
            this.tenantId = ((Number) tenant).intValue();
        }
    }

    @Override
	public void secured() {
		// Check if user has authority, access right or data owner
		if (!SecurityUtil.isSAUser()) {			
			if (SecurityUtil.isUserHasAdminRole()) { 
				// User has admin role but lower than "SA" check if user has same tenant Id to the record his/she is trying to access.
			    if (SecurityUtil.getTenantId() != tenantId) {
			    	throw new AccessDeniedException("Access denied");
			    }
			} else {
				// For ordinary users, check the user key to identify if the user is the data owner.
				if (userKey == null) {
					throw new RuntimeException("Invalid record userKey has null value");
				}
								
				if (!(userKey.equals(SecurityUtil.getUserKey()) 	
						/* SecurityUtil.getUserKey() returned null if user token has not passed in the request header yet.
						 * This will happen during registration or login those login URIs are exempted from authentication.
						 */	
						|| (SecurityUtil.getUserKey() == null))) {
					throw new AccessDeniedException("Access denied");
				}				
			}					
		}	
				
		// Hide fields for non-admin users
		if (SecurityUtil.isUserHasAdminRole()) {
			tenantId = null;
		}
	}
}
