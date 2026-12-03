package com.workspace.dto;

import com.workspace.model.EquipmentStatus;
import com.workspace.model.EquipmentMobility;

public record EquipmentSummary(Long id, String name, String reference, EquipmentStatus status,
                               EquipmentMobility mobility, Long equipmentTypeId,
                               String equipmentTypeName, Long roomId, String roomName) {
}
