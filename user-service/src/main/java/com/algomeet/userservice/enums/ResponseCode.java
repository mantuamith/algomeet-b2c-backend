package com.algomeet.userservice.enums;

import com.algomeet.userservice.util.MessageUtil;
import org.springframework.http.HttpStatus;

public enum ResponseCode {
    AUTH_REGISTER_SUCCESS("AUTH_REGISTER_SUCCESS", "User registered successfully", HttpStatus.OK.value()),
    AUTH_DUPLICATE_BOTH("AUTH_DUPLICATE_BOTH", "User and email both already exists.", HttpStatus.CONFLICT.value()),
    AUTH_DUPLICATE_EMAIL("AUTH_DUPLICATE_EMAIL","Email already exists.", HttpStatus.CONFLICT.value()),
    AUTH_DUPLICATE_USERNAME("AUTH_DUPLICATE_USERNAME","User name already exists", HttpStatus.CONFLICT.value()),
    SUCCESS("SUCCESS", "success", HttpStatus.OK.value()),
    BRANDING_UPLOAD_SUCCESS("LOGO_UPLOAD_SUCCESS", "Logo uploaded successfully", HttpStatus.OK.value()),
    APP_BOOTSTRAP_SUCCESS("APP_BOOTSTRAP_SUCCESS", "App bootstrap config", HttpStatus.OK.value());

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
