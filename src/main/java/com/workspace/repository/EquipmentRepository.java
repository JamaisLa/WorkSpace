package com.workspace.repository;

import com.workspace.model.Equipment;
import com.workspace.model.EquipmentStatus;
import com.workspace.model.EquipmentMobility;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Equipment> findForReservationById(Long id);

    @EntityGraph(attributePaths = {"equipmentType", "room"})
    @Query("""
            select e from Equipment e
            where (:status is null or e.status = :status)
              and (locate(lower(:q), lower(e.name)) > 0
                   or locate(lower(:q), lower(e.reference)) > 0)
            order by e.name, e.reference
            """)
    List<Equipment> search(@Param("q") String query, @Param("status") EquipmentStatus status);

    boolean existsByReferenceIgnoreCase(String reference);

    boolean existsByReferenceIgnoreCaseAndIdNot(String reference, Long id);

    List<Equipment> findAllByEquipmentTypeId(Long equipmentTypeId);

    List<Equipment> findAllByRoomId(Long roomId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Equipment> findForUpdateByRoomIdOrderById(Long roomId);

    long countByRoomId(Long roomId);

    List<Equipment> findAllByMobilityAndStatusNotOrderByNameAsc(
            EquipmentMobility mobility, EquipmentStatus status);
}
