package com.workspace.service;

import com.workspace.dto.TypeEquipementResume;
import com.workspace.model.TypeEquipement;
import com.workspace.repository.TypeEquipementRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TypeEquipementService {
    private final TypeEquipementRepository repository;

    public TypeEquipementService(TypeEquipementRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void initialiserCategories() {
        List.of("Souris", "Clavier", "Écran", "Ordinateur", "Tablette", "Téléphone",
                "Vidéoprojecteur", "Webcam", "Microphone", "Enceinte",
                "Système de visioconférence", "Imprimante", "Tableau", "Mobilier",
                "Câble / adaptateur", "Autre")
                .forEach(nom -> {
                    if (!repository.existsByNomIgnoreCase(nom)) {
                        repository.save(new TypeEquipement(nom));
                    }
                });

    }

    public List<TypeEquipementResume> lister() {
        return repository.findAllByOrderByNomAsc().stream()
                .map(type -> new TypeEquipementResume(type.getId(), type.getNom()))
                .toList();
    }
}
