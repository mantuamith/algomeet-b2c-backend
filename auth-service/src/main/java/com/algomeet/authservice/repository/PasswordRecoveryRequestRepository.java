package com.algomeet.authservice.repository;

import com.algomeet.authservice.model.PasswordRecoveryRequest;
import com.algomeet.authservice.recovery.PasswordRecoveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PasswordRecoveryRequestRepository extends JpaRepository<PasswordRecoveryRequest, Long> {

    Optional<PasswordRecoveryRequest> findByTicketId(String ticketId);

    Optional<PasswordRecoveryRequest> findFirstByUserIdAndStatusInOrderByRequestedAtDesc(
            Long userId,
            Collection<PasswordRecoveryStatus> statuses
    );

    List<PasswordRecoveryRequest> findAllByOrderByRequestedAtDesc();

    List<PasswordRecoveryRequest> findByStatusOrderByRequestedAtDesc(PasswordRecoveryStatus status);
}
