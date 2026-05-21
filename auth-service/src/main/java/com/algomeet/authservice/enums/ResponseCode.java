package com.algomeet.authservice.enums;

import com.algomeet.authservice.util.MessageUtil;

public enum ResponseCode {

    // ================= Registration =================
    AUTH_REGISTER_SUCCESS("AUTH_REGISTER_SUCCESS", "auth.register.success", 201),
    AUTH_REGISTER_FAILED("AUTH_REGISTER_FAILED", "auth.register.failed", 500),
    AUTH_DUPLICATE_REGISTER_REQUEST("AUTH_DUPLICATE_REGISTER_REQUEST", "auth.duplicate-register-request", 409),
    AUTH_DUPLICATE_BOTH("AUTH_DUPLICATE_BOTH", "auth.duplicate-both", 409),
    AUTH_DUPLICATE_EMAIL("AUTH_DUPLICATE_EMAIL","auth.duplicate-email", 409),
    AUTH_DUPLICATE_USERNAME("AUTH_DUPLICATE_USERNAME","auth.duplicate-username", 409),
    AUTH_LOGIN_BLOCKED("AUTH_LOGIN_BLOCKED", "auth.login.blocked", 403),

    // ================= License =================
    AUTH_LICENSE_EXPIRED("AUTH_LICENSE_EXPIRED", "auth.license.expired", 403),
    AUTH_LICENSE_NOT_LOADED("AUTH_LICENSE_NOT_LOADED", "auth.license.not-loaded", 500),
    AUTH_LICENSE_SEAT_LIMIT_EXCEEDED("AUTH_LICENSE_SEAT_LIMIT_EXCEEDED", "auth.license.seat-limit-exceeded", 403),
    AUTH_LICENSE_VALIDATION_FAILED("AUTH_LICENSE_VALIDATION_FAILED", "auth.license.validation-failed", 500),

    // ================= Auth =================
    AUTH_LOGIN_SUCCESS("AUTH_LOGIN_SUCCESS", "auth.login.success", 200),
    AUTH_QR_LOGIN_STARTED("AUTH_QR_LOGIN_STARTED", "auth.qr.started", 200),
    AUTH_QR_LOGIN_PENDING("AUTH_QR_LOGIN_PENDING", "auth.qr.pending", 200),
    AUTH_QR_LOGIN_APPROVED("AUTH_QR_LOGIN_APPROVED", "auth.qr.approved", 200),
    AUTH_QR_LOGIN_REJECTED("AUTH_QR_LOGIN_REJECTED", "auth.qr.rejected", 200),
    AUTH_QR_LOGIN_EXPIRED("AUTH_QR_LOGIN_EXPIRED", "auth.qr.expired", 200),
    AUTH_INVALID_CREDENTIALS("AUTH_INVALID_CREDENTIALS", "auth.invalid-credentials", 401),
    AUTH_LOGIN_FAILED("AUTH_LOGIN_FAILED", "auth.login.failed", 500),

    AUTH_REFRESH_SUCCESS("AUTH_REFRESH_SUCCESS", "auth.refresh.success", 200),
    AUTH_INVALID_REFRESH_TOKEN("AUTH_INVALID_REFRESH_TOKEN", "auth.invalid-refresh-token", 401),
    AUTH_REFRESH_FAILED("AUTH_REFRESH_FAILED", "auth.refresh.failed", 500),

    AUTH_LOGOUT_SUCCESS("AUTH_LOGOUT_SUCCESS", "auth.logout.success", 200),
    AUTH_LOGOUT_FAILED("AUTH_LOGOUT_FAILED", "auth.logout.failed", 500),

    AUTH_USER_DELETED("AUTH_USER_DELETED", "auth.user.deleted", 200),
    AUTH_DELETE_FAILED("AUTH_DELETE_FAILED", "auth.delete-failed", 500),

    AUTH_LOGIN_ERROR("AUTH_LOGIN_ERROR", "auth.login.error", 500),

    AUTH_FORGOT_EXPIRED_OTP("AUTH_FORGOT_EXPIRED_OTP", "auth.forgot-expired-otp", 400),
    AUTH_FORGOT_INVALID_OTP("AUTH_FORGOT_INVALID_OTP", "auth.forgot-invalid-otp", 400),
    AUTH_FORGOT_ATTEMPTS_EXCEEDED("AUTH_FORGOT_ATTEMPTS_EXCEEDED", "auth.forgot-attempts-exceeded", 429),
    AUTH_FORGOT_CHANNEL_MISMATCH("AUTH_FORGOT_CHANNEL_MISMATCH", "auth.forgot-channel-mismatch", 400),
    AUTH_FORGOT_INVALID_TICKET("AUTH_FORGOT_INVALID_TICKET", "auth.forgot-invalid-ticket", 400),
    AUTH_FORGOT_EXPIRED_TICKET("AUTH_FORGOT_EXPIRED_TICKET", "auth.forgot-expired-ticket", 400),
    AUTH_FORGOT_INIT_SUCCESS("AUTH_FORGOT_INIT_SUCCESS", "auth.forgot-init-success", 200),
    AUTH_FORGOT_VERIFY_SUCCESS("AUTH_FORGOT_VERIFY_SUCCESS", "auth.forgot-verify-success", 200),
    AUTH_PASSWORD_RESET_REQUIRED("AUTH_PASSWORD_RESET_REQUIRED", "auth.password-reset-required", 403),

    AUTH_SESSION_REVOKED("AUTH_SESSION_REVOKED", "auth.session.revoked", 401),
    AUTH_DEVICE_LOCKED("AUTH_DEVICE_LOCKED", "auth.device.locked", 403),

    AUTH_DUPLICATE_PHONE("AUTH_DUPLICATE_PHONE", "auth.duplicate-phone", 409),
    AUTH_PASSWORD_RESET_SUCCESS("AUTH_PASSWORD_RESET_SUCCESS", "auth.password-reset-success", 200),
    AUTH_PASSWORD_CHANGE_SUCCESS("AUTH_PASSWORD_CHANGE_SUCCESS", "auth.password-change-success", 200),
    AUTH_INVALID_CURRENT_PASSWORD("AUTH_INVALID_CURRENT_PASSWORD", "auth.invalid-current-password", 401),
    AUTH_ADMIN_PASSWORD_RESET_SUCCESS("AUTH_ADMIN_PASSWORD_RESET_SUCCESS", "auth.admin-password-reset-success", 200),
    AUTH_PASSWORD_RECOVERY_REQUEST_CREATED("AUTH_PASSWORD_RECOVERY_REQUEST_CREATED", "auth.password-recovery-request-created", 200),
    AUTH_PASSWORD_RECOVERY_STATUS("AUTH_PASSWORD_RECOVERY_STATUS", "auth.password-recovery-status", 200),
    AUTH_PASSWORD_RECOVERY_SESSION_CREATED("AUTH_PASSWORD_RECOVERY_SESSION_CREATED", "auth.password-recovery-session-created", 200),
    AUTH_PASSWORD_RECOVERY_REVIEW_STARTED("AUTH_PASSWORD_RECOVERY_REVIEW_STARTED", "auth.password-recovery-review-started", 200),
    AUTH_PASSWORD_RECOVERY_APPROVED("AUTH_PASSWORD_RECOVERY_APPROVED", "auth.password-recovery-approved", 200),
    AUTH_PASSWORD_RECOVERY_REJECTED("AUTH_PASSWORD_RECOVERY_REJECTED", "auth.password-recovery-rejected", 200),
    AUTH_PASSWORD_RECOVERY_RESET_SUCCESS("AUTH_PASSWORD_RECOVERY_RESET_SUCCESS", "auth.password-recovery-reset-success", 200),


    // ================= Profile =================
    SUCCESS("SUCCESS", "success", 200),
    UPDATE_USER_PROFILE_SUCCESS("UPDATE_USER_PROFILE_SUCCESS", "user-profile.update.success", 200),
    ADD_SECURITY_QUESTION_SUCCESS("ADD_SECURITY_QUESTION_SUCCESS", "security-question.add.success", 201),
    UPDATE_SECURITY_QUESTION_SUCCESS("UPDATE_SECURITY_QUESTION_SUCCESS", "security-question.update.success", 200),
    DELETE_SECURITY_QUESTION_SUCCESS("DELETE_SECURITY_QUESTION_SUCCESS", "security-question.delete.success", 200),

    SECURITY_QUESTION_ID_EXISTS("SECURITY_QUESTION_ID_EXISTS", "security-question.id-exists", 409),

    ADD_USER_SECURITY_QUESTION_SUCCESS("ADD_USER_SECURITY_QUESTION_SUCCESS", "user-security-question.add.success", 201),
    USER_SECURITY_QUESTION_ID_EXISTS("USER_SECURITY_QUESTION_ID_EXISTS", "user-security-question.id-exists", 409),
    USER_SECURITY_QUESTION_VERIFY_FAILED("USER_SECURITY_QUESTION_VERIFY_FAILED", "user-security-question.verify.failed", 400),
    USER_SECURITY_QUESTION_ID_NOT_FOUND("USER_SECURITY_QUESTION_ID_NOT_FOUND", "user-security-question.id-not-found", 404),
    USER_SECURITY_QUESTION_VERIFY_SUCCESS("USER_SECURITY_QUESTION_VERIFY_SUCCESS", "user-security-question.verify.success", 200),
    DELETE_USER_SECURITY_QUESTION_SUCCESS("DELETE_USER_SECURITY_QUESTION_SUCCESS", "user-security-question.delete.success", 200);

    private final String code;
    private final String messageKey;
    private final int httpStatus;

    ResponseCode(String code, String messageKey, int httpStatus) {
        this.code = code;
        this.messageKey = messageKey;
        this.httpStatus = httpStatus;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return MessageUtil.getMessage(messageKey);
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
