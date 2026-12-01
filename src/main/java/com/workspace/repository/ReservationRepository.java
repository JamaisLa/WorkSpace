package com.workspace.repository;

import com.workspace.model.Equipement;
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
    Optional<Reservation> findByIdAndInvites_IdentifiantConnexionIgnoreCase(Long id, String identifiant);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findForUpdateByIdAndInvites_IdentifiantConnexionIgnoreCase(Long id, String identifiant);

    @Query("""
            select count(reservation) > 0 from Reservation reservation join reservation.invites invite
            where lower(invite.identifiantConnexion) = lower(:identifiant)
              and invite not member of reservation.invitationsLues
            """)
    boolean existeInvitationNonLue(@Param("identifiant") String identifiant);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select reservation from Reservation reservation join reservation.invites invite
            where lower(invite.identifiantConnexion) = lower(:identifiant)
              and invite not member of reservation.invitationsLues
            order by reservation.id
            """)
    List<Reservation> findInvitationsNonLuesForUpdate(@Param("identifiant") String identifiant);

    List<Reservation> findAllByInvites_IdentifiantConnexionIgnoreCaseOrderByDateDebutDesc(String identifiantConnexion);

    List<Reservation> findAllByEmploye_IdOrderByDateDebutDesc(Long employeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Reservation> findAllBySalle_IdOrderById(Long salleId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select reservation from Reservation reservation
            where :equipement member of reservation.equipements
            order by reservation.id
            """)
    List<Reservation> findForUpdateByEquipement(@Param("equipement") Equipement equipement);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findForUpdateByIdAndEmploye_IdentifiantConnexionIgnoreCase(Long id, String identifiant);

    long countBySalle_Id(Long salleId);

    boolean existsBySalle_IdAndDateFinAfterAndNombreParticipantsGreaterThan(
            Long salleId, LocalDateTime instant, int capacite);

    long countByEquipements_Id(Long equipementId);

    @Query("select count(distinct reservation.salle.id) from Reservation reservation "
            + "where reservation.dateDebut <= :instant and reservation.dateFin > :instant")
    long countSallesOccupees(@Param("instant") LocalDateTime instant);

    Optional<Reservation> findByIdAndEmploye_IdentifiantConnexionIgnoreCase(Long id, String identifiantConnexion);

    List<Reservation> findAllByOrderByDateDebutAsc();

    @EntityGraph(attributePaths = {"retour", "salle", "employe", "equipements"})
    List<Reservation> findAllByOrderByDateFinDescIdDesc();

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
