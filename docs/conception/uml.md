# UML — WorkSpace

## Classes du domaine

Les associations indiquent les cardinalités du modèle Java. Les accesseurs et les constructeurs sont omis.

```mermaid
classDiagram
    direction LR
    class Employe {
        -Long id
        -String nom
        -String prenom
        -String email
        -String identifiantConnexion
        -String telephone
        -String motDePasseHash
        -RoleEmploye role
    }
    class Salle {
        -Long id
        -String nom
        -int capacite
        -String localisation
    }
    class TypeEquipement {
        -Long id
        -String nom
    }
    class Equipement {
        -Long id
        -String nom
        -String reference
        -EtatEquipement etat
        -MobiliteEquipement mobilite
    }
    class Reservation {
        -Long id
        -String objet
        -LocalDateTime dateDebut
        -LocalDateTime dateFin
        -int nombreParticipants
    }
    class RetourReservation {
        -Long id
        -Statut statut
        -Integer note
        -String commentaire
        -String signalement
        -LocalDateTime dateDecision
        +soumettre(int note, String commentaire, String signalement, LocalDateTime date)
        +ignorer(LocalDateTime date)
    }
    class NotificationReservation {
        -Long id
        -String objet
        -String message
        -LocalDateTime debut
        -boolean lue
        -Boolean modification
        +marquerLue()
    }
    class RoleEmploye {
        <<enumeration>>
        EMPLOYE
        ADMIN
    }
    class EtatEquipement {
        <<enumeration>>
        DISPONIBLE
        AFFECTE
        MAINTENANCE
    }
    class MobiliteEquipement {
        <<enumeration>>
        FIXE
        MOBILE
    }
    class Statut {
        <<enumeration>>
        EN_ATTENTE
        SOUMIS
        SANS_RETOUR
    }

    Reservation "0..*" --> "1" Employe : organisateur
    Reservation "0..*" --> "0..*" Employe : invités
    Reservation "0..*" --> "0..*" Employe : invitations lues
    Reservation "0..*" --> "0..1" Salle : salle
    Reservation "0..*" --> "0..*" Equipement : matériel réservé
    Reservation "1" *-- "1" RetourReservation : retour
    Equipement "0..*" --> "0..1" Salle : affectation
    Equipement "0..*" --> "1" TypeEquipement : type
    NotificationReservation "0..*" --> "1" Employe : destinataire
    Employe ..> RoleEmploye
    Equipement ..> EtatEquipement
    Equipement ..> MobiliteEquipement
    RetourReservation ..> Statut
```

`Statut` est une énumération déclarée dans `RetourReservation`. Une réservation d’équipement seul possède au moins un équipement. Seuls les comptes invités peuvent figurer parmi les invitations lues. L’archive des retours est une table SQL alimentée par `JournalRetoursService`. Le [MCD](mcd.md) décrit sa structure et les règles de conservation.

## Dépendances applicatives

Les flèches représentent les dépendances directes déclarées dans les classes. Le premier diagramme couvre les réservations et les retours. Le second couvre les ressources et les comptes.

### Réservations et retours

```mermaid
classDiagram
    direction LR
    class ReservationController {
        <<controller>>
    }
    class InvitationController {
        <<controller>>
    }
    class RetourReservationController {
        <<controller>>
    }
    class NavigationModelAdvice {
        <<controller>>
    }
    class ReservationService {
        <<service>>
    }
    class ReservationCalendarService {
        <<service>>
    }
    class InvitationService {
        <<service>>
    }
    class RetourReservationService {
        <<service>>
    }
    class JournalRetoursService {
        <<service>>
    }
    class NotificationReservationService {
        <<service>>
    }
    class SalleService {
        <<service>>
    }
    class ReservationRepository {
        <<interface>>
    }
    class SalleRepository {
        <<interface>>
    }
    class EquipementRepository {
        <<interface>>
    }
    class EmployeRepository {
        <<interface>>
    }
    class NotificationReservationRepository {
        <<interface>>
    }

    ReservationController ..> ReservationService
    ReservationController ..> ReservationCalendarService
    ReservationController ..> SalleService
    ReservationController ..> InvitationService
    ReservationController ..> RetourReservationService
    InvitationController ..> InvitationService
    InvitationController ..> NotificationReservationService
    RetourReservationController ..> RetourReservationService
    RetourReservationController ..> JournalRetoursService
    NavigationModelAdvice ..> InvitationService
    NavigationModelAdvice ..> NotificationReservationService
    ReservationService ..> ReservationRepository
    ReservationService ..> SalleRepository
    ReservationService ..> EmployeRepository
    ReservationService ..> EquipementRepository
    ReservationService ..> NotificationReservationService
    ReservationService ..> JournalRetoursService
    ReservationCalendarService ..> ReservationRepository
    InvitationService ..> ReservationRepository
    InvitationService ..> ReservationService
    InvitationService ..> NotificationReservationService
    RetourReservationService ..> ReservationRepository
    RetourReservationService ..> ReservationService
    JournalRetoursService ..> ReservationRepository
    NotificationReservationService ..> NotificationReservationRepository
    SalleService ..> SalleRepository
    SalleService ..> ReservationRepository
    SalleService ..> EquipementRepository
    SalleService ..> NotificationReservationService
    SalleService ..> JournalRetoursService
    SalleService ..> ReservationService
```

### Ressources et comptes

```mermaid
classDiagram
    direction LR
    class SalleController {
        <<controller>>
    }
    class SalleRestController {
        <<controller>>
    }
    class EquipementController {
        <<controller>>
    }
    class InscriptionController {
        <<controller>>
    }
    class ProfilController {
        <<controller>>
    }
    class SalleService {
        <<service>>
    }
    class EquipementService {
        <<service>>
    }
    class TypeEquipementService {
        <<service>>
    }
    class InscriptionService {
        <<service>>
    }
    class ProfilService {
        <<service>>
    }
    class EmployeUserDetailsService {
        <<service>>
    }
    class ReservationService {
        <<service>>
    }
    class JournalRetoursService {
        <<service>>
    }
    class NotificationReservationService {
        <<service>>
    }
    class SalleRepository {
        <<interface>>
    }
    class EquipementRepository {
        <<interface>>
    }
    class TypeEquipementRepository {
        <<interface>>
    }
    class ReservationRepository {
        <<interface>>
    }
    class EmployeRepository {
        <<interface>>
    }

    SalleController ..> SalleService
    SalleController ..> ReservationService
    SalleRestController ..> SalleService
    EquipementController ..> EquipementService
    EquipementController ..> TypeEquipementService
    EquipementController ..> SalleService
    InscriptionController ..> InscriptionService
    ProfilController ..> ProfilService
    ProfilController ..> EmployeUserDetailsService
    SalleService ..> SalleRepository
    SalleService ..> ReservationRepository
    SalleService ..> EquipementRepository
    SalleService ..> NotificationReservationService
    SalleService ..> JournalRetoursService
    SalleService ..> ReservationService
    EquipementService ..> EquipementRepository
    EquipementService ..> TypeEquipementRepository
    EquipementService ..> SalleRepository
    EquipementService ..> ReservationRepository
    EquipementService ..> NotificationReservationService
    EquipementService ..> JournalRetoursService
    TypeEquipementService ..> TypeEquipementRepository
    InscriptionService ..> EmployeRepository
    ProfilService ..> EmployeRepository
    EmployeUserDetailsService ..> EmployeRepository
    ReservationService ..> ReservationRepository
    ReservationService ..> SalleRepository
    ReservationService ..> EmployeRepository
    ReservationService ..> EquipementRepository
    ReservationService ..> NotificationReservationService
    ReservationService ..> JournalRetoursService
    JournalRetoursService ..> ReservationRepository
```

Le journal écrit ses archives via `JdbcTemplate`. L’export ICS est produit par `ReservationCalendarService`. Les DTO, les composants techniques de Spring et les contrôleurs de page sans dépendance métier sont omis.
