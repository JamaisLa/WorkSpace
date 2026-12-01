# WorkSpace

WorkSpace permet de gérer les salles, les équipements et les réservations d’une entreprise.

## Utilisateurs

- **Employé** — Consulte les salles, le matériel et les disponibilités. Il réserve des créneaux, gère ses invitations et met à jour son profil et son mot de passe. L’inscription publique attribue le rôle `EMPLOYE`.
- **Administrateur** — Gère les salles, leur capacité et les équipements, notamment l’affectation et la maintenance. Il consulte le journal des retours sur `/admin/logs` et peut le télécharger sur `/admin/logs/export`.

## Réservations

- Un employé peut réserver une salle avec ou sans matériel mobile, ou réserver du matériel mobile seul. Deux réservations d’une même salle ou d’un même équipement ne peuvent pas se chevaucher.
- Pour une réservation de salle, l’organisateur peut inviter des comptes depuis l’application. Le nombre de participants saisi doit couvrir au moins les invités sélectionnés. Il peut inclure des personnes sans compte et doit respecter la capacité de la salle.
- L’organisateur peut modifier une réservation de salle avant son début, annuler une réservation avant sa fin, supprimer une réservation terminée de son historique et télécharger un fichier calendrier `.ics`. Les invités accèdent au détail en lecture seule.
- Le centre de notifications regroupe les invitations, les annulations et les changements de créneau, de salle ou de motif. Un changement limité aux équipements ne génère pas de notification de modification.
- Après la fin du créneau, l’organisateur peut soumettre une note de 1 à 5 avec un commentaire et un signalement facultatifs, ou ignorer le retour. Les décisions déjà enregistrées sont archivées lorsqu’une réservation est supprimée.

## Administration des ressources

- Une baisse de capacité est refusée si une réservation en cours ou à venir dépasse la nouvelle capacité.
- Avant de supprimer une salle, l’administrateur doit réaffecter ses équipements fixes ou en maintenance. Les équipements mobiles hors maintenance sont détachés et conservés dans l’inventaire.
- La suppression d’une salle ou d’un équipement supprime les réservations associées. Seuls les organisateurs et les invités des réservations qui n’ont pas encore commencé reçoivent une notification de suppression.

## API REST des salles

L’API utilise HTTP Basic sans session. Les lectures sont ouvertes aux comptes authentifiés, les écritures sont réservées aux administrateurs.

| Méthode et route | Opération |
| --- | --- |
| `GET /api/v1/salles` | Lister les salles, avec les filtres facultatifs `q` et `capaciteMin` |
| `GET /api/v1/salles/{id}` | Consulter une salle |
| `POST /api/v1/salles` | Créer une salle et renvoyer `201 Created` |
| `PUT /api/v1/salles/{id}` | Modifier une salle et renvoyer `204 No Content` |
| `DELETE /api/v1/salles/{id}` | Supprimer une salle et renvoyer `204 No Content` |

Les requêtes POST et PUT attendent un corps JSON avec `nom`, `capacite` et `localisation`. L’API renvoie `409 Conflict` pour une baisse de capacité incompatible ou une suppression bloquée par des équipements à réaffecter. La réaffectation avant suppression se fait depuis l’interface d’administration.

## Développement local

Le projet utilise Java 21, Spring Boot, Spring MVC, Spring Security, Thymeleaf, Spring Data JPA, H2, Maven et Tailwind CSS. Voir les [diagrammes UML](docs/conception/uml.md) et le [modèle de données](docs/conception/mcd.md).

Installez un JDK 21 et Node.js avec npm. Le wrapper Maven est fourni. Le CSS généré est ignoré par Git. Compilez-le après un nouveau clone, avant de lancer l’application ou de construire le JAR, puis après toute modification des sources Tailwind ou des classes Tailwind dans les templates.

### Linux et macOS

```bash
npm ci
npm run build:css
./mvnw spring-boot:run
```

### Windows

```powershell
npm ci
npm run build:css
.\mvnw.cmd spring-boot:run
```

L’application est accessible sur <http://localhost:8080>. H2 utilise le fichier local `./data/workspace.mv.db`. Le fuseau des réservations est réglé sur `Europe/Paris` via `workspace.time-zone` dans [application.properties](src/main/resources/application.properties).

Si aucun administrateur n’existe au démarrage, l’application crée le compte local `admin` avec le mot de passe `admin`. Changez ce mot de passe avant toute mise en service.

Pour lancer la suite de tests avec H2 en mémoire sous Linux ou macOS, utilisez la commande suivante. Sous Windows, remplacez `./mvnw` par `.\mvnw.cmd`.

```bash
./mvnw "-Dspring.datasource.url=jdbc:h2:mem:workspace-tests" test
```
