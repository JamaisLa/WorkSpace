package com.workspace.repository;

import com.workspace.model.EquipmentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EquipmentTypeRepository extends JpaRepository<EquipmentType, Long> {
    List<EquipmentType> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);
}
