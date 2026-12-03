package com.workspace.repository;

import com.workspace.model.Equipment;
import com.workspace.model.Reservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    Optional<Reservation> findByIdAndInviteesLoginIdentifierIgnoreCase(Long id, String identifier);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findForUpdateByIdAndInviteesLoginIdentifierIgnoreCase(Long id, String identifier);

    @Query("""
            select count(reservation) > 0 from Reservation reservation join reservation.invitees invite
            where lower(invite.loginIdentifier) = lower(:loginIdentifier)
              and invite not member of reservation.readInvitations
            """)
    boolean existsInvitationUnread(@Param("loginIdentifier") String loginIdentifier);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select reservation from Reservation reservation join reservation.invitees invite
            where lower(invite.loginIdentifier) = lower(:loginIdentifier)
              and invite not member of reservation.readInvitations
            order by reservation.id
            """)
    List<Reservation> findInvitationsUnreadForUpdate(@Param("loginIdentifier") String loginIdentifier);

    List<Reservation> findAllByInviteesLoginIdentifierIgnoreCaseOrderByStartDateDesc(String loginIdentifier);

    List<Reservation> findAllByEmployeeIdOrderByStartDateDesc(Long employeeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Reservation> findAllByRoomIdOrderById(Long roomId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select reservation from Reservation reservation
            where :equipment member of reservation.equipment
            order by reservation.id
            """)
    List<Reservation> findForUpdateByEquipment(@Param("equipment") Equipment equipment);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findForUpdateByIdAndEmployeeLoginIdentifierIgnoreCase(Long id, String identifier);

    long countByRoomId(Long roomId);

    boolean existsByRoomIdAndEndDateAfterAndParticipantCountGreaterThan(
            Long roomId, LocalDateTime instant, int capacity);

    long countByEquipmentId(Long equipmentId);

    @Query("select count(distinct reservation.room.id) from Reservation reservation "
            + "where reservation.startDate <= :instant and reservation.endDate > :instant")
    long countOccupiedRooms(@Param("instant") LocalDateTime instant);

    Optional<Reservation> findByIdAndEmployeeLoginIdentifierIgnoreCase(Long id, String loginIdentifier);

    List<Reservation> findAllByOrderByStartDateAsc();

    @EntityGraph(attributePaths = {"feedback", "room", "employee", "equipment"})
    List<Reservation> findAllByOrderByEndDateDescIdDesc();

    List<Reservation> findAllByStartDateLessThanAndEndDateGreaterThanOrderByStartDateAsc(
            LocalDateTime end, LocalDateTime start);

    boolean existsByRoomIdAndStartDateLessThanAndEndDateGreaterThan(
            Long roomId, LocalDateTime endDate, LocalDateTime startDate);

    boolean existsByRoomIdAndStartDateLessThanAndEndDateGreaterThanAndIdNot(
            Long roomId, LocalDateTime endDate, LocalDateTime startDate, Long reservationId);

    boolean existsByEquipmentIdAndStartDateLessThanAndEndDateGreaterThan(
            Long equipmentId, LocalDateTime endDate, LocalDateTime startDate);

    boolean existsByEquipmentIdAndStartDateLessThanAndEndDateGreaterThanAndIdNot(
            Long equipmentId, LocalDateTime endDate, LocalDateTime startDate, Long reservationId);
}
