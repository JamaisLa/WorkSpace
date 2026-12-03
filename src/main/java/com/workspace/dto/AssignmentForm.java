package com.workspace.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class AssignmentForm {
    @NotNull(message = "Choisissez une salle.")
    @Positive(message = "Choisissez une salle valide.")
    private Long roomId;

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }
}
