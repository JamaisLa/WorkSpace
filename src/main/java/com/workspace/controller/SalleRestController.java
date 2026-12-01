package com.workspace.controller;

import com.workspace.dto.SalleForm;
import com.workspace.dto.SalleResume;
import com.workspace.service.SalleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/salles")
public class SalleRestController {
    private final SalleService salles;

    public SalleRestController(SalleService salles) {
        this.salles = salles;
    }

    @GetMapping
    public List<SalleResume> lister(@RequestParam(defaultValue = "") String q,
                                    @RequestParam(defaultValue = "0") int capaciteMin) {
        return salles.rechercher(q, capaciteMin);
    }

    @GetMapping("/{id}")
    public SalleResume consulter(@PathVariable Long id) {
        return salles.consulter(id);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SalleResume> creer(@Valid @RequestBody SalleForm form) {
        Long id = salles.creer(form);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}").buildAndExpand(id).toUri();
        return ResponseEntity.created(location).body(salles.consulter(id));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void modifier(@PathVariable Long id, @Valid @RequestBody SalleForm form) {
        salles.modifier(id, form);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        salles.supprimer(id);
    }
}
