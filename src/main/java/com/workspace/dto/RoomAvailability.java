package com.workspace.dto;

import java.util.List;

public record RoomAvailability(Long id, String name, int capacity, List<HourlyAvailability> hours) {
}
