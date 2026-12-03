package com.workspace.service;

import com.workspace.dto.EquipmentTypeSummary;
import com.workspace.model.EquipmentType;
import com.workspace.repository.EquipmentTypeRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EquipmentTypeService {
    private final EquipmentTypeRepository repository;

    public EquipmentTypeService(EquipmentTypeRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void initializeCategories() {
        List.of("Souris", "Clavier", "Écran", "Ordinateur", "Tablette", "Téléphone",
                "Vidéoprojecteur", "Webcam", "Microphone", "Enceinte",
                "Système de visioconférence", "Imprimante", "Tableau", "Mobilier",
                "Câble / adaptateur", "Autre")
                .forEach(name -> {
                    if (!repository.existsByNameIgnoreCase(name)) {
                        repository.save(new EquipmentType(name));
                    }
                });

    }

    public List<EquipmentTypeSummary> list() {
        return repository.findAllByOrderByNameAsc().stream()
                .map(type -> new EquipmentTypeSummary(type.getId(), type.getName()))
                .toList();
    }
}
