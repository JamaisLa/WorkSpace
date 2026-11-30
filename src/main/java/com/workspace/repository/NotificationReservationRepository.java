package com.workspace.repository;

import com.workspace.model.NotificationReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationReservationRepository extends JpaRepository<NotificationReservation, Long> {
    List<NotificationReservation> findAllByDestinataire_IdentifiantConnexionIgnoreCaseOrderByIdDesc(String identifiant);

    Optional<NotificationReservation> findByIdAndDestinataire_IdentifiantConnexionIgnoreCase(Long id, String identifiant);

    @Modifying(flushAutomatically = true)
    @Query("""
            update NotificationReservation notification set notification.lue = true
            where not notification.lue and notification.destinataire.id in (
                select employe.id from Employe employe
                where lower(employe.identifiantConnexion) = lower(:identifiant)
            )
            """)
    void marquerToutesLues(@Param("identifiant") String identifiant);

    boolean existsByDestinataire_IdentifiantConnexionIgnoreCaseAndLueFalse(String identifiant);
}
