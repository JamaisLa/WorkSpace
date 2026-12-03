package com.workspace.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "reservation")
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "reservation_salle",
            joinColumns = @JoinColumn(name = "reservation_id"),
            inverseJoinColumns = @JoinColumn(name = "salle_id"))
    private Set<Room> rooms = new LinkedHashSet<>();

    @Column(name = "equipement_seul")
    private Boolean equipmentOnlyReservation;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employe_id", nullable = false)
    private Employee employee;

    @NotNull
    @Column(name = "date_debut", nullable = false)
    private LocalDateTime startDate;

    @NotNull
    @Column(name = "date_fin", nullable = false)
    private LocalDateTime endDate;

    @NotBlank
    @Size(max = 200)
    @Column(name = "objet", nullable = false, length = 200)
    private String subject;

    @Positive
    @Column(name = "nombre_participants", nullable = false)
    private int participantCount;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "reservation_equipement",
            joinColumns = @JoinColumn(name = "reservation_id"),
            inverseJoinColumns = @JoinColumn(name = "equipement_id"))
    private Set<Equipment> equipment = new LinkedHashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "reservation_invite",
            joinColumns = @JoinColumn(name = "reservation_id"),
            inverseJoinColumns = @JoinColumn(name = "employe_id"))
    private Set<Employee> invitees = new LinkedHashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "reservation_invitation_lue",
            joinColumns = @JoinColumn(name = "reservation_id"),
            inverseJoinColumns = @JoinColumn(name = "employe_id"))
    private Set<Employee> readInvitations = new LinkedHashSet<>();

    @OneToOne(mappedBy = "reservation", cascade = CascadeType.ALL, fetch = FetchType.LAZY, optional = false)
    private ReservationFeedback feedback;

    protected Reservation() {
    }

    public Reservation(Room room, Employee employee, LocalDateTime startDate, LocalDateTime endDate,
                       String subject, int participantCount, Set<Equipment> equipment) {
        setRoom(room);
        this.equipmentOnlyReservation = room == null;
        this.employee = employee;
        this.startDate = startDate;
        this.endDate = endDate;
        this.subject = subject;
        this.participantCount = participantCount;
        setEquipment(equipment);
        this.feedback = new ReservationFeedback(this);
    }

    public ReservationFeedback getFeedback() {
        return feedback;
    }

    public Long getId() {
        return id;
    }

    public Room getRoom() {
        return rooms.stream().findFirst().orElse(null);
    }

    public void setRoom(Room room) {
        this.rooms.clear();
        if (room != null) this.rooms.add(room);
    }

    public Set<Room> getRooms() {
        return rooms;
    }

    public boolean isEquipmentOnlyReservation() {
        return Boolean.TRUE.equals(equipmentOnlyReservation);
    }

    public void setRooms(Set<Room> rooms) {
        this.rooms = rooms == null ? new LinkedHashSet<>() : new LinkedHashSet<>(rooms);
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public int getParticipantCount() {
        return participantCount;
    }

    public void setParticipantCount(int participantCount) {
        this.participantCount = participantCount;
    }

    public Set<Employee> getReadInvitations() {
        return readInvitations;
    }

    public Set<Employee> getInvitees() {
        return invitees;
    }

    public Set<Equipment> getEquipment() {
        return equipment;
    }

    public void setEquipment(Set<Equipment> equipment) {
        this.equipment = equipment == null ? new LinkedHashSet<>() : new LinkedHashSet<>(equipment);
    }
}
