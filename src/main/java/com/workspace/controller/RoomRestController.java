package com.workspace.controller;

import com.workspace.dto.RoomForm;
import com.workspace.dto.RoomSummary;
import com.workspace.service.RoomService;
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
public class RoomRestController {
    private final RoomService rooms;

    public RoomRestController(RoomService rooms) {
        this.rooms = rooms;
    }

    @GetMapping
    public List<RoomSummary> list(@RequestParam(defaultValue = "") String q,
                                    @RequestParam(name = "capaciteMin", defaultValue = "0") int minimumCapacity) {
        return rooms.search(q, minimumCapacity);
    }

    @GetMapping("/{id}")
    public RoomSummary view(@PathVariable Long id) {
        return rooms.view(id);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RoomSummary> create(@Valid @RequestBody RoomForm form) {
        Long id = rooms.create(form);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}").buildAndExpand(id).toUri();
        return ResponseEntity.created(location).body(rooms.view(id));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable Long id, @Valid @RequestBody RoomForm form) {
        rooms.update(id, form);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        rooms.delete(id);
    }
}
