package com.workspace.repository;

import com.workspace.model.Reservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findAllByEmploye_IdOrderByDateDebutDesc(Long employeId);

    List<Reservation> findAllBySalle_Id(Long salleId);

    long countBySalle_Id(Long salleId);

    long countByEquipements_Id(Long equipementId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select r from Reservation r
            where exists (select e.id from r.equipements e where e.id = :equipementId)
            order by r.id
            """)
    List<Reservation> trouverLieesPourSuppressionEquipement(@Param("equipementId") Long equipementId);

    @Query("select count(distinct reservation.salle.id) from Reservation reservation "
            + "where reservation.dateDebut <= :instant and reservation.dateFin > :instant")
    long countSallesOccupees(@Param("instant") LocalDateTime instant);

    Optional<Reservation> findByIdAndEmploye_IdentifiantConnexionIgnoreCase(Long id, String identifiantConnexion);

    List<Reservation> findAllByOrderByDateDebutAsc();

    List<Reservation> findAllByDateDebutLessThanAndDateFinGreaterThanOrderByDateDebutAsc(
            LocalDateTime fin, LocalDateTime debut);

    boolean existsBySalle_IdAndDateDebutLessThanAndDateFinGreaterThan(
            Long salleId, LocalDateTime dateFin, LocalDateTime dateDebut);

    boolean existsBySalle_IdAndDateDebutLessThanAndDateFinGreaterThanAndIdNot(
            Long salleId, LocalDateTime dateFin, LocalDateTime dateDebut, Long reservationId);

    boolean existsByEquipements_IdAndDateDebutLessThanAndDateFinGreaterThan(
            Long equipementId, LocalDateTime dateFin, LocalDateTime dateDebut);

    boolean existsByEquipements_IdAndDateDebutLessThanAndDateFinGreaterThanAndIdNot(
            Long equipementId, LocalDateTime dateFin, LocalDateTime dateDebut, Long reservationId);
}
