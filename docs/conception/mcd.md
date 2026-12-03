# Conceptual Data Model (CDM) — WorkSpace

```mermaid
erDiagram
    EMPLOYEE {
        bigint id PK
        string name
        string firstName
        string email UK
        string loginIdentifier UK
        string phone
        string passwordHash
        string role
    }
    ROOM {
        bigint id PK
        string name
        int capacity
        string location
    }
    EQUIPMENT_TYPE {
        bigint id PK
        string name
    }
    EQUIPMENT {
        bigint id PK
        string name
        string reference UK
        string status
        string mobility
    }
    RESERVATION {
        bigint id PK
        boolean equipmentOnlyReservation
        string subject
        datetime startDate
        datetime endDate
        int participantCount
    }
    RESERVATION_FEEDBACK {
        bigint reservationId PK, FK
        string status
        int rating
        string comment
        string issueReport
        datetime decisionDate
    }
    RESERVATION_NOTIFICATION {
        bigint id PK
        string subject
        string message
        datetime start
        boolean read
        boolean update
    }
    ARCHIVED_RESERVATION_FEEDBACK {
        bigint reservationId PK
        string subject
        string organizer
        string room
        string equipment
        datetime endDate
        string status
        int rating
        string comment
        string issueReport
        datetime decisionDate
    }

    EQUIPMENT_TYPE ||--o{ EQUIPMENT : categorizes
    ROOM o|--o{ EQUIPMENT : contains
    ROOM o{--o{ RESERVATION : is_reserved_for
    EMPLOYEE ||--o{ RESERVATION : organizes
    RESERVATION o{--o{ EQUIPMENT : reserves
    RESERVATION o{--o{ EMPLOYEE : invites
    RESERVATION o{--o{ EMPLOYEE : tracks_read_invitations
    RESERVATION ||--|| RESERVATION_FEEDBACK : has
    EMPLOYEE ||--o{ RESERVATION_NOTIFICATION : receives
```

## Core business rules

- Every employee has a unique login identifier and email address. On registration, the email address is used as the login identifier; the password is stored as a hash.
- Public registration always assigns the `EMPLOYEE` role. Users cannot choose the `ADMIN` role during registration.
- A reservation has exactly one organizer. It is for one or more rooms, optionally with equipment, or one or more mobile equipment items without a room. A room reservation may also have no equipment.
- A room reservation has zero or more registered invitees. Its participant count must be positive, include every selected invitee, and not exceed the combined capacity of its rooms. Every selected room must be available for the full time slot. Each invitee's read status is tracked separately.
- A reservation must end after it starts. Reservations for the same room or equipment cannot overlap, but may be adjacent. A room's capacity cannot be reduced if doing so would make the combined capacity insufficient for a current or upcoming reservation.
- Each equipment item has exactly one type and a unique reference. Its mobility is `FIXED` or `MOBILE`. Fixed equipment belongs to a room. Only mobile equipment that is not under maintenance can be reserved.
- Before a room is deleted, its fixed equipment and equipment under maintenance must be reassigned. Other mobile equipment is detached and kept in the inventory.
- Deleting a room removes only its relationship to each reservation. Reservations remain; a reservation with no remaining room is marked for room reassignment. Equipment deletion may still delete reservations that reserve that equipment.
- Every reservation has one feedback record, initially `PENDING`. After the reservation ends, the organizer can set it to `SUBMITTED` or `NO_FEEDBACK`. When the reservation is deleted, a recorded decision is copied to `ARCHIVED_RESERVATION_FEEDBACK`. The archived reservation ID is retained as historical data and has no foreign key to the deleted reservation.
- Invitations and their read status are stored through reservation relationships. Update and cancellation notifications have their own recipient and retain their displayed information if the reservation is deleted. Resource-deletion notifications are sent only for reservations that have not started.

The diagram uses English conceptual names. Existing SQL table and column names remain in French for compatibility with the current database schema. `ARCHIVED_RESERVATION_FEEDBACK` is a SQL archive table populated by the feedback journal; it has no live relationship to a reservation.
