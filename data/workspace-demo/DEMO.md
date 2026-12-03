# Démonstration Oral WorkSpace — 2 décembre 2026

## Comptes de démonstration

| Rôle | Utilisateur | Identifiant | Mot de passe |
| --- | --- | --- | --- |
| Employé, organisateur | Alex Martin | `alex.martin@example.invalid` | `DemoWorkspace2026!` |
| Employée, invitée | Camille Bernard | `camille.bernard@example.invalid` | `DemoWorkspace2026!` |
| Administrateur | WorkSpace Administrateur | `admin` | `admin` |

## Démarrage

Depuis la racine du projet, avec Java 21 :

```bash
SPRING_DATASOURCE_URL='jdbc:h2:file:./data/workspace-demo/workspace' ./mvnw spring-boot:run
```

Ouvrir [WorkSpace](http://localhost:8080). La base de démo se trouve dans `data/workspace-demo/workspace.mv.db`.

## Données et déroulé

- **Salle Atlas** (6 places) — « Point équipe — démo », le 2 décembre de 10 h à 11 h. Alex organise la réunion et Camille a déjà reçu l’invitation.
- **Salle Horizon** (18 places) — libre pour la réservation en direct.
- **Vidéoprojecteur mobile** disponible et **webcam de conférence** en maintenance.

1. Se connecter avec Alex et afficher le créneau occupé dans Atlas.
2. Réserver Horizon sur un créneau libre, sélectionner le vidéoprojecteur et inviter Camille. Compter deux participants si Alex et Camille assistent à la réunion.
3. Ouvrir le compte de Camille dans un deuxième profil de navigateur et afficher la nouvelle invitation dans **Notifications**.
4. Revenir au compte d’Alex et télécharger le fichier `.ics` depuis le détail de la réservation.

## Notifications et retours

- **Camille** voit l’invitation à « Point équipe — démo » et une notification de modification.
- **Alex** voit l’invitation à « Préparation du prochain sprint » et une notification d’annulation.
- Côté **admin**, ouvrir **Logs** pour voir le signalement HDMI d’« Atelier support » (3/5), le statut **Sans retour** de « Revue du planning » et les retours **En attente**. Le bouton **Exporter en .log** télécharge le journal.
- Pour soumettre un retour en direct, ouvrir **Mes réservations → Historique → Essai du matériel** avec Alex.
- L’inventaire contient un équipement dans chacune des 16 catégories. Des appareils fixes sont affectés à Atlas et Horizon. La webcam est en maintenance.
