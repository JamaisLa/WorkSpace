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
    @Query("select distinct reservation from Reservation reservation join reservation.rooms room where room.id = :roomId order by reservation.id")
    List<Reservation> findAllByRoomIdOrderById(@Param("roomId") Long roomId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select reservation from Reservation reservation
            where :equipment member of reservation.equipment
            order by reservation.id
            """)
    List<Reservation> findForUpdateByEquipment(@Param("equipment") Equipment equipment);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findForUpdateByIdAndEmployeeLoginIdentifierIgnoreCase(Long id, String identifier);

    @Query("select count(distinct reservation) from Reservation reservation join reservation.rooms room where room.id = :roomId")
    long countByRoomId(@Param("roomId") Long roomId);

    @EntityGraph(attributePaths = "rooms")
    List<Reservation> findAllByRoomsIdAndEndDateAfter(Long roomId, LocalDateTime instant);

    @Query("select count(reservation) > 0 from Reservation reservation join reservation.rooms room where room.id = :roomId and reservation.endDate > :instant and reservation.participantCount > :capacity")
    boolean existsByRoomIdAndEndDateAfterAndParticipantCountGreaterThan(
            @Param("roomId") Long roomId, @Param("instant") LocalDateTime instant, @Param("capacity") int capacity);

    long countByEquipmentId(Long equipmentId);

    @Query("select count(distinct room.id) from Reservation reservation join reservation.rooms room "
            + "where reservation.startDate <= :instant and reservation.endDate > :instant")
    long countOccupiedRooms(@Param("instant") LocalDateTime instant);

    Optional<Reservation> findByIdAndEmployeeLoginIdentifierIgnoreCase(Long id, String loginIdentifier);

    List<Reservation> findAllByOrderByStartDateAsc();

    @EntityGraph(attributePaths = {"feedback", "rooms", "employee", "equipment"})
    List<Reservation> findAllByOrderByEndDateDescIdDesc();

    List<Reservation> findAllByStartDateLessThanAndEndDateGreaterThanOrderByStartDateAsc(
            LocalDateTime end, LocalDateTime start);

    @Query("select count(reservation) > 0 from Reservation reservation join reservation.rooms room where room.id = :roomId and reservation.startDate < :endDate and reservation.endDate > :startDate")
    boolean existsByRoomIdAndStartDateLessThanAndEndDateGreaterThan(
            @Param("roomId") Long roomId, @Param("endDate") LocalDateTime endDate, @Param("startDate") LocalDateTime startDate);

    @Query("select count(reservation) > 0 from Reservation reservation join reservation.rooms room where room.id = :roomId and reservation.startDate < :endDate and reservation.endDate > :startDate and reservation.id <> :reservationId")
    boolean existsByRoomIdAndStartDateLessThanAndEndDateGreaterThanAndIdNot(
            @Param("roomId") Long roomId, @Param("endDate") LocalDateTime endDate, @Param("startDate") LocalDateTime startDate, @Param("reservationId") Long reservationId);

    boolean existsByEquipmentIdAndStartDateLessThanAndEndDateGreaterThan(
            Long equipmentId, LocalDateTime endDate, LocalDateTime startDate);

    boolean existsByEquipmentIdAndStartDateLessThanAndEndDateGreaterThanAndIdNot(
            Long equipmentId, LocalDateTime endDate, LocalDateTime startDate, Long reservationId);
}
