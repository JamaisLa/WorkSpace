package com.workspace.dto;

public record HourlyAvailability(String hour, String startDate, boolean available,
                                 boolean reserved, String reservedTimeSlot,
                                 String description) {
}
