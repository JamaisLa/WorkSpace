package com.workspace.repository;

import com.workspace.model.NotificationAnnulation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationAnnulationRepository extends JpaRepository<NotificationAnnulation, Long> {
    List<NotificationAnnulation> findAllByDestinataire_IdentifiantConnexionIgnoreCaseOrderByIdDesc(String identifiant);

    Optional<NotificationAnnulation> findByIdAndDestinataire_IdentifiantConnexionIgnoreCase(Long id, String identifiant);

    boolean existsByDestinataire_IdentifiantConnexionIgnoreCaseAndLueFalse(String identifiant);
}
