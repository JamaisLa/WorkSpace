package com.workspace.repository;

import com.workspace.model.Employee;
import com.workspace.model.EmployeeRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    Optional<Employee> findByLoginIdentifierIgnoreCase(String loginIdentifier);

    List<Employee> findAllByIdNotOrderByNameAscFirstNameAsc(Long id);

    boolean existsByRole(EmployeeRole role);
}
