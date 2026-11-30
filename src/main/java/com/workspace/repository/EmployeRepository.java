package com.workspace.repository;

import com.workspace.model.Employe;
import com.workspace.model.RoleEmploye;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeRepository extends JpaRepository<Employe, Long> {
    Optional<Employe> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    Optional<Employe> findByIdentifiantConnexionIgnoreCase(String identifiantConnexion);

    List<Employe> findAllByIdNotOrderByNomAscPrenomAsc(Long id);

    boolean existsByRole(RoleEmploye role);
}
