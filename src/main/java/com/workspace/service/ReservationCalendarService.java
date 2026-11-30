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
                                      @Value("${workspace.time-zone:Europe/Paris}") String fuseauHoraire) {
        this.reservationRepository = reservationRepository;
        this.zoneId = ZoneId.of(fuseauHoraire);
    }

    public String generer(Long reservationId, String identifiantEmploye) {
        Reservation reservation = reservationRepository
                .findByIdAndEmploye_IdentifiantConnexionIgnoreCase(reservationId, identifiantEmploye)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));

        String description = new StringBuilder()
                .append(reservation.getSalle() == null ? "Réservation d’équipement" : "Salle : " + reservation.getSalle().getNom())
                .append(reservation.getSalle() == null ? "" : "\nParticipants : " + reservation.getNombreParticipants())
                .append(reservation.getEquipements().isEmpty() ? "" : "\nÉquipements : "
                        + reservation.getEquipements().stream().map(equipement -> equipement.getNom())
                        .sorted().collect(Collectors.joining(", ")))
                .toString();

        StringBuilder contenu = new StringBuilder();
        ajouterLigne(contenu, "BEGIN:VCALENDAR");
        ajouterLigne(contenu, "VERSION:2.0");
        ajouterLigne(contenu, "PRODID:-//WorkSpace//Reservations//FR");
        ajouterLigne(contenu, "CALSCALE:GREGORIAN");
        ajouterLigne(contenu, "METHOD:PUBLISH");
        ajouterLigne(contenu, "BEGIN:VEVENT");
        ajouterLigne(contenu, "UID:reservation-" + reservation.getId() + "@workspace.invalid");
        ajouterLigne(contenu, "DTSTAMP:" + UTC_DATE_TIME.format(Instant.now()));
        ajouterLigne(contenu, "DTSTART:" + formaterUtc(reservation.getDateDebut()));
        ajouterLigne(contenu, "DTEND:" + formaterUtc(reservation.getDateFin()));
        ajouterLigne(contenu, "SUMMARY:" + echapper(reservation.getObjet()));
        ajouterLigne(contenu, "DESCRIPTION:" + echapper(description));
        if (reservation.getSalle() != null) {
            ajouterLigne(contenu, "LOCATION:" + echapper(reservation.getSalle().getNom()));
        }
        ajouterLigne(contenu, "STATUS:CONFIRMED");
        ajouterLigne(contenu, "END:VEVENT");
        ajouterLigne(contenu, "END:VCALENDAR");
        return contenu.toString();
    }

    private String formaterUtc(LocalDateTime date) {
        return UTC_DATE_TIME.format(date.atZone(zoneId).withZoneSameInstant(ZoneOffset.UTC));
    }

    private static String echapper(String texte) {
        return texte.replace("\\", "\\\\")
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace("\n", "\\n")
                .replace(",", "\\,")
                .replace(";", "\\;");
    }

    private static void ajouterLigne(StringBuilder contenu, String ligne) {
        int octets = 0;
        for (int index = 0; index < ligne.length();) {
            int point = ligne.codePointAt(index);
            String caractere = new String(Character.toChars(point));
            int longueur = caractere.getBytes(StandardCharsets.UTF_8).length;
            if (octets + longueur > 75) {
                contenu.append("\r\n ");
                octets = 1;
            }
            contenu.append(caractere);
            octets += longueur;
            index += Character.charCount(point);
        }
        contenu.append("\r\n");
    }
}
