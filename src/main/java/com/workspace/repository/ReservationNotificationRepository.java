package com.workspace.repository;

import com.workspace.model.ReservationNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReservationNotificationRepository extends JpaRepository<ReservationNotification, Long> {
    List<ReservationNotification> findAllByRecipientLoginIdentifierIgnoreCaseOrderByIdDesc(String identifier);

    Optional<ReservationNotification> findByIdAndRecipientLoginIdentifierIgnoreCase(Long id, String identifier);

    @Modifying(flushAutomatically = true)
    @Query("""
            update ReservationNotification notification set notification.read = true
            where not notification.read and notification.recipient.id in (
                select employee.id from Employee employee
                where lower(employee.loginIdentifier) = lower(:loginIdentifier)
            )
            """)
    void markAllAsRead(@Param("loginIdentifier") String loginIdentifier);

    boolean existsByRecipientLoginIdentifierIgnoreCaseAndReadFalse(String identifier);
}
