package com.algomeet.userservice.license;

import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;

import javax.inject.Singleton;

@Component
@Getter
@Setter
public class LicenseComplianceState {

    private volatile boolean overLimit = false;
    private volatile long excessUsers = 0;
}