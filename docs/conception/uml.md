# UML Diagrams — WorkSpace

## Domain classes

Associations show the cardinalities in the Java domain model. Getters, setters, and constructors are omitted unless they express a business action.

```mermaid
classDiagram
    direction LR
    class Employee {
        -Long id
        -String name
        -String firstName
        -String email
        -String loginIdentifier
        -String phone
        -String passwordHash
        -EmployeeRole role
    }
    class Room {
        -Long id
        -String name
        -int capacity
        -String location
        -Set~Equipment~ equipment
    }
    class EquipmentType {
        -Long id
        -String name
    }
    class Equipment {
        -Long id
        -String name
        -String reference
        -EquipmentStatus status
        -EquipmentMobility mobility
        -EquipmentType equipmentType
        -Room room
    }
    class Reservation {
        -Long id
        -Set~Room~ rooms
        -boolean equipmentOnlyReservation
        -Employee employee
        -LocalDateTime startDate
        -LocalDateTime endDate
        -String subject
        -int participantCount
        -Set~Equipment~ equipment
        -Set~Employee~ invitees
        -Set~Employee~ readInvitations
        -ReservationFeedback feedback
    }
    class ReservationFeedback {
        -Long id
        -Status status
        -Integer rating
        -String comment
        -String issueReport
        -LocalDateTime decisionDate
        +submit(int rating, String comment, String issueReport, LocalDateTime date)
        +ignore(LocalDateTime date)
    }
    class ReservationNotification {
        -Long id
        -Employee recipient
        -String subject
        -String message
        -LocalDateTime start
        -boolean read
        -Boolean update
        +markAsRead()
    }
    class EmployeeRole {
        <<enumeration>>
        EMPLOYEE
        ADMIN
    }
    class EquipmentStatus {
        <<enumeration>>
        AVAILABLE
        ASSIGNED
        MAINTENANCE
    }
    class EquipmentMobility {
        <<enumeration>>
        FIXED
        MOBILE
    }
    class Status {
        <<enumeration>>
        PENDING
        SUBMITTED
        NO_FEEDBACK
    }

    Reservation "0..*" --> "1" Employee : organizer
    Reservation "0..*" --> "0..*" Employee : invitees
    Reservation "0..*" --> "0..*" Employee : read invitations
    Reservation "0..*" --> "1..*" Room : rooms
    Reservation "0..*" --> "0..*" Equipment : equipment
    Reservation "1" *-- "1" ReservationFeedback : feedback
    Equipment "0..*" --> "0..1" Room : room
    Equipment "0..*" --> "1" EquipmentType : type
    ReservationNotification "0..*" --> "1" Employee : recipient
    Employee ..> EmployeeRole
    Equipment ..> EquipmentStatus
    Equipment ..> EquipmentMobility
    ReservationFeedback ..> Status
```

`Status` is declared inside `ReservationFeedback`. An equipment-only reservation must reserve at least one equipment item. If deleting a room leaves a room reservation without rooms, it remains a room reservation marked for reassignment. Only invitees can have a read-invitation record. Archived feedback is stored in a SQL table by `FeedbackJournalService`, rather than in a live domain entity. The [conceptual data model](mcd.md) describes the archive and retention rules.

## Application dependencies

The arrows below show direct dependencies between application classes. Framework classes and infrastructure configuration are omitted.

### Reservations, invitations, and feedback

```mermaid
classDiagram
    direction LR
    class ReservationController
    class InvitationController
    class ReservationFeedbackController
    class NavigationModelAdvice
    class ReservationService
    class ReservationCalendarService
    class InvitationService
    class ReservationFeedbackService
    class FeedbackJournalService
    class ReservationNotificationService
    class RoomService
    class ReservationRepository
    class RoomRepository
    class EmployeeRepository
    class EquipmentRepository
    class ReservationNotificationRepository
    class JdbcTemplate

    ReservationController ..> ReservationService
    ReservationController ..> ReservationCalendarService
    ReservationController ..> InvitationService
    ReservationController ..> ReservationFeedbackService
    ReservationController ..> RoomService
    InvitationController ..> InvitationService
    InvitationController ..> ReservationNotificationService
    ReservationFeedbackController ..> ReservationFeedbackService
    ReservationFeedbackController ..> FeedbackJournalService
    NavigationModelAdvice ..> InvitationService
    NavigationModelAdvice ..> ReservationNotificationService
    ReservationService ..> ReservationRepository
    ReservationService ..> RoomRepository
    ReservationService ..> EmployeeRepository
    ReservationService ..> EquipmentRepository
    ReservationService ..> ReservationNotificationService
    ReservationService ..> FeedbackJournalService
    ReservationCalendarService ..> ReservationRepository
    InvitationService ..> ReservationRepository
    InvitationService ..> ReservationService
    InvitationService ..> ReservationNotificationService
    ReservationFeedbackService ..> ReservationRepository
    ReservationFeedbackService ..> ReservationService
    FeedbackJournalService ..> ReservationRepository
    FeedbackJournalService ..> JdbcTemplate
    ReservationNotificationService ..> ReservationNotificationRepository
    RoomService ..> RoomRepository
    RoomService ..> ReservationRepository
    RoomService ..> EquipmentRepository
    RoomService ..> ReservationNotificationService
    RoomService ..> ReservationService
```

### Rooms, equipment, and accounts

```mermaid
classDiagram
    direction LR
    class RoomController
    class RoomRestController
    class EquipmentController
    class RegistrationController
    class ProfileController
    class RoomService
    class EquipmentService
    class EquipmentTypeService
    class RegistrationService
    class ProfileService
    class EmployeeUserDetailsService
    class ReservationService
    class FeedbackJournalService
    class ReservationNotificationService
    class RoomRepository
    class EquipmentRepository
    class EquipmentTypeRepository
    class ReservationRepository
    class EmployeeRepository

    RoomController ..> RoomService
    RoomController ..> ReservationService
    RoomRestController ..> RoomService
    EquipmentController ..> EquipmentService
    EquipmentController ..> EquipmentTypeService
    EquipmentController ..> RoomService
    RegistrationController ..> RegistrationService
    ProfileController ..> ProfileService
    ProfileController ..> EmployeeUserDetailsService
    RoomService ..> RoomRepository
    RoomService ..> ReservationRepository
    RoomService ..> EquipmentRepository
    RoomService ..> ReservationNotificationService
    RoomService ..> ReservationService
    EquipmentService ..> EquipmentRepository
    EquipmentService ..> EquipmentTypeRepository
    EquipmentService ..> RoomRepository
    EquipmentService ..> ReservationRepository
    EquipmentService ..> ReservationNotificationService
    EquipmentService ..> FeedbackJournalService
    EquipmentTypeService ..> EquipmentTypeRepository
    RegistrationService ..> EmployeeRepository
    ProfileService ..> EmployeeRepository
    EmployeeUserDetailsService ..> EmployeeRepository
    ReservationService ..> ReservationRepository
    ReservationService ..> RoomRepository
    ReservationService ..> EmployeeRepository
    ReservationService ..> EquipmentRepository
    ReservationService ..> ReservationNotificationService
    ReservationService ..> FeedbackJournalService
    FeedbackJournalService ..> ReservationRepository
```

`FeedbackJournalService` writes archived decisions through `JdbcTemplate`. `ReservationCalendarService` generates ICS files. Page controllers without business dependencies, DTOs, and Spring components are not shown.
