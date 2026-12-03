package com.workspace.dto;

import java.util.List;

public record ReservationSummary(Long id, String subject, String startDate, String endDate,
                                String room, Integer participantCount, List<String> equipment,
                                boolean modifiable, boolean history, boolean equipmentOnlyReservation) {
}
