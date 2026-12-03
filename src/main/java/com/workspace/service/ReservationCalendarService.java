package com.workspace.service;

import com.workspace.model.Reservation;
import com.workspace.repository.ReservationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ReservationCalendarService {
    private static final DateTimeFormatter UTC_DATE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
            .withZone(ZoneOffset.UTC);

    private final ReservationRepository reservationRepository;
    private final ZoneId zoneId;

    public ReservationCalendarService(ReservationRepository reservationRepository,
                                      @Value("${workspace.time-zone:Europe/Paris}") String timeZone) {
        this.reservationRepository = reservationRepository;
        this.zoneId = ZoneId.of(timeZone);
    }

    public String generate(Long reservationId, String employeeIdentifier) {
        Reservation reservation = reservationRepository
                .findByIdAndEmployeeLoginIdentifierIgnoreCase(reservationId, employeeIdentifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));

        String description = new StringBuilder()
                .append(reservation.isEquipmentOnlyReservation() ? "Réservation d’équipement"
                        : reservation.getRooms().isEmpty() ? "Salle supprimée — à réattribuer" : "Salles : " + roomNames(reservation))
                .append(reservation.isEquipmentOnlyReservation() ? "" : "\nParticipants : " + reservation.getParticipantCount())
                .append(reservation.getEquipment().isEmpty() ? "" : "\nÉquipements : "
                        + reservation.getEquipment().stream().map(equipment -> equipment.getName())
                        .sorted().collect(Collectors.joining(", ")))
                .toString();

        StringBuilder content = new StringBuilder();
        addAddLine(content, "BEGIN:VCALENDAR");
        addAddLine(content, "VERSION:2.0");
        addAddLine(content, "PRODID:-//WorkSpace//Reservations//FR");
        addAddLine(content, "CALSCALE:GREGORIAN");
        addAddLine(content, "METHOD:PUBLISH");
        addAddLine(content, "BEGIN:VEVENT");
        addAddLine(content, "UID:reservation-" + reservation.getId() + "@workspace.invalid");
        addAddLine(content, "DTSTAMP:" + UTC_DATE_TIME.format(Instant.now()));
        addAddLine(content, "DTSTART:" + formatUtc(reservation.getStartDate()));
        addAddLine(content, "DTEND:" + formatUtc(reservation.getEndDate()));
        addAddLine(content, "SUMMARY:" + escape(reservation.getSubject()));
        addAddLine(content, "DESCRIPTION:" + escape(description));
        if (!reservation.getRooms().isEmpty()) {
            addAddLine(content, "LOCATION:" + escape(roomNames(reservation)));
        }
        addAddLine(content, "STATUS:CONFIRMED");
        addAddLine(content, "END:VEVENT");
        addAddLine(content, "END:VCALENDAR");
        return content.toString();
    }

    private String roomNames(Reservation reservation) {
        return reservation.getRooms().stream().map(com.workspace.model.Room::getName).sorted()
                .collect(java.util.stream.Collectors.joining(", "));
    }

    private String formatUtc(LocalDateTime date) {
        return UTC_DATE_TIME.format(date.atZone(zoneId).withZoneSameInstant(ZoneOffset.UTC));
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\")
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace("\n", "\\n")
                .replace(",", "\\,")
                .replace(";", "\\;");
    }

    private static void addAddLine(StringBuilder content, String addLine) {
        int byteCount = 0;
        for (int index = 0; index < addLine.length();) {
            int point = addLine.codePointAt(index);
            String character = new String(Character.toChars(point));
            int byteLength = character.getBytes(StandardCharsets.UTF_8).length;
            if (byteCount + byteLength > 75) {
                content.append("\r\n ");
                byteCount = 1;
            }
            content.append(character);
            byteCount += byteLength;
            index += Character.charCount(point);
        }
        content.append("\r\n");
    }
}
