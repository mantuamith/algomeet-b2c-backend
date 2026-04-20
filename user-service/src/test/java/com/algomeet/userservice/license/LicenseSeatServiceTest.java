package com.algomeet.userservice.license;

import com.algoframe.licensing.offline.model.VerifiedLicense;
import com.algomeet.userservice.dto.LicenseUsageResponse;
import com.algomeet.userservice.exception.LicenseException;
import com.algomeet.userservice.repository.OrganizationSettingsRepository;
import com.algomeet.userservice.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LicenseSeatServiceTest {

    @Mock private LicenseRuntimeLoader loader;
    @Mock private UserRepository userRepository;
    @Mock private OrganizationSettingsRepository organizationSettingsRepository;

    @Test
    void assertSeatAvailable_excludesSuperAdminFromSeatCount() {
        LicenseSeatService service = new LicenseSeatService(loader, userRepository, organizationSettingsRepository);
        VerifiedLicense license = mock(VerifiedLicense.class);

        when(loader.getLicense()).thenReturn(license);
        when(license.getFeatures()).thenReturn(Set.of("USERS_5"));
        when(loader.extractUserLimit(Set.of("USERS_5"))).thenReturn(5);
        when(userRepository.countActiveUsersExcludingRole("SUPER_ADMIN")).thenReturn(4L);

        service.assertSeatAvailable();

        verify(userRepository).countActiveUsersExcludingRole("SUPER_ADMIN");
    }

    @Test
    void assertSeatAvailable_throwsWhenNonSuperAdminSeatsHitLimit() {
        LicenseSeatService service = new LicenseSeatService(loader, userRepository, organizationSettingsRepository);
        VerifiedLicense license = mock(VerifiedLicense.class);

        when(loader.getLicense()).thenReturn(license);
        when(license.getFeatures()).thenReturn(Set.of("USERS_2"));
        when(loader.extractUserLimit(Set.of("USERS_2"))).thenReturn(2);
        when(userRepository.countActiveUsersExcludingRole("SUPER_ADMIN")).thenReturn(2L);

        assertThatThrownBy(service::assertSeatAvailable)
                .isInstanceOf(LicenseException.class)
                .hasMessageContaining("Licensed=2")
                .hasMessageContaining("Used=2");
    }

    @Test
    void getUsage_reportsSeatsWithoutSuperAdminUsers() {
        LicenseSeatService service = new LicenseSeatService(loader, userRepository, organizationSettingsRepository);
        VerifiedLicense license = mock(VerifiedLicense.class);
        Instant expiresAt = Instant.parse("2030-01-01T00:00:00Z");

        when(loader.getLicense()).thenReturn(license);
        when(license.getFeatures()).thenReturn(Set.of("USERS_10", "WHITE_LABEL"));
        when(loader.extractUserLimit(Set.of("USERS_10", "WHITE_LABEL"))).thenReturn(10);
        when(license.isExpired()).thenReturn(false);
        when(license.getProduct()).thenReturn("AlgoMeet");
        when(license.getPlan()).thenReturn("Enterprise");
        when(license.getExpiresAt()).thenReturn(expiresAt);
        when(userRepository.countActiveUsersExcludingRole("SUPER_ADMIN")).thenReturn(3L);

        LicenseUsageResponse usage = service.getUsage();

        assertThat(usage.getUsedSeats()).isEqualTo(3L);
        assertThat(usage.getAvailableSeats()).isEqualTo(7);
    }
}
