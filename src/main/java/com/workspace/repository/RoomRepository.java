package com.workspace.repository;

import com.workspace.model.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Room> findForReservationById(Long id);

    List<Room> findByNameContainingIgnoreCaseAndCapacityGreaterThanEqualOrderByNameAsc(String name, int capacity);
}
