# MCD — WorkSpace

```mermaid
erDiagram
    EMPLOYE {
        identifiant idEmploye PK
        texte nom
        texte prenom
        texte email UK
        texte identifiantConnexion UK
        texte telephone
        texte motDePasseHash
        texte role
    }
    SALLE {
        identifiant idSalle PK
        texte nom
        entier capacite
        texte localisation
    }
    TYPE_EQUIPEMENT {
        identifiant idType PK
        texte nom
    }
    EQUIPEMENT {
        identifiant idEquipement PK
        texte nom
        texte reference UK
        texte etat
        texte mobilite
    }
    RESERVATION {
        identifiant idReservation PK
        texte objet
        dateHeure dateDebut
        dateHeure dateFin
        entier nombreParticipants
    }

    RETOUR_RESERVATION {
        identifiant reservationId PK, FK
        texte statut
        entier note
        texte commentaire
        texte signalement
        dateHeure dateDecision
    }
    NOTIFICATION {
        identifiant idNotification PK
        texte objet
        texte message
        dateHeure debut
        booleen lue
        booleen modification
    }
    ARCHIVE_RETOUR_RESERVATION {
        identifiant reservationId PK
        texte objet
        texte organisateur
        texte salle
        texte equipements
        dateHeure dateFin
        texte statut
        entier note
        texte commentaire
        texte signalement
        dateHeure dateDecision
    }

    TYPE_EQUIPEMENT ||--o{ EQUIPEMENT : categorise
    SALLE o|--o{ EQUIPEMENT : accueille
    SALLE o|--o{ RESERVATION : concerne
    EMPLOYE ||--o{ RESERVATION : organise
    RESERVATION o{--o{ EQUIPEMENT : reserve
    RESERVATION o{--o{ EMPLOYE : invite
    RESERVATION o{--o{ EMPLOYE : invitation_lue_par
    RESERVATION ||--|| RETOUR_RESERVATION : possede
    EMPLOYE ||--o{ NOTIFICATION : recoit
```

## Règles essentielles

- Chaque employé a un compte avec un identifiant unique et un email unique. À l’inscription, l’email sert d’identifiant ; le mot de passe est stocké sous forme hachée.
- L’inscription publique attribue toujours le rôle `EMPLOYE`. Le rôle `ADMIN` ne peut pas être choisi à l’inscription.
- Une réservation a un seul organisateur. Elle concerne soit une salle et éventuellement du matériel, soit un ou plusieurs équipements mobiles seuls.
- Pour une réservation de salle, les invités disposant d’un compte sont liés individuellement à la réservation. Le nombre de participants saisi doit être positif, couvrir au minimum les invités sélectionnés et rester dans la capacité de la salle. L’état de lecture d’une invitation est propre à chaque invité.
- La fin d’une réservation doit être après son début. Les réservations d’une même salle ou d’un même équipement ne peuvent pas se chevaucher et peuvent se suivre sans intervalle. Une baisse de capacité ne peut pas rendre incompatibles les réservations en cours ou à venir.
- Un équipement a un seul type et une référence unique. Sa mobilité vaut `FIXE` ou `MOBILE`. Un équipement fixe est rattaché à une salle. Seuls les équipements mobiles hors maintenance sont réservables.
- Lors de la suppression d’une salle, les équipements fixes ou en maintenance doivent être réaffectés au préalable. Les mobiles hors maintenance sont détachés et conservés dans l’inventaire.
- Chaque réservation a un retour initialement `EN_ATTENTE`. Après la fin du créneau, l’organisateur peut le passer à `SOUMIS` ou à `SANS_RETOUR`. Une décision enregistrée est copiée dans `ARCHIVE_RETOUR_RESERVATION` à la suppression de la réservation. L’identifiant archivé conserve la référence historique, sans clé étrangère vers la réservation supprimée.
- Les invitations et leur lecture sont gérées par les associations de la réservation. Les notifications de modification et d’annulation ont leur propre destinataire et conservent les informations affichées après suppression de la réservation. Pour une suppression de ressource, la notification concerne uniquement les réservations qui n’ont pas encore commencé.
