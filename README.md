# WorkSpace

WorkSpace manages a company's meeting rooms, equipment, and reservations.

## Users

- **Employee** — Views rooms, equipment, and availability. Employees book time slots, manage invitations, and update their profile and password. Public registration always assigns the `EMPLOYEE` role.
- **Administrator** — Manages rooms, room capacity, and equipment, including assignments and maintenance. Administrators can view the feedback log at `/admin/logs` and download it from `/admin/logs/export`.

## Test accounts

| Name | Login | Password |
| --- | --- | --- |
| Alex Martin | `alex.martin@example.invalid` | `DemoWorkspace2026!` |
| Camille Bernard | `camille.bernard@example.invalid` | `DemoWorkspace2026!` |

## Reservations

- An employee can reserve a room with or without mobile equipment, or reserve mobile equipment on its own. Reservations for the same room or equipment cannot overlap.
- For a room reservation, the organizer can select multiple rooms for the same time slot and invite registered users through the application. The participant count must include all selected invitees and must not exceed the rooms' combined capacity.
- Before a room reservation starts, its organizer can edit it. A reservation can be cancelled before it ends, removed from history after it ends, or downloaded as an `.ics` calendar file. Invitees can view its details but cannot edit it.
- The notification center groups invitations, cancellations, and changes to the time slot, room, or subject. Changes to equipment alone do not generate an update notification.
- After a reservation ends, the organizer can submit a rating from 1 to 5 with an optional comment and issue report, or choose not to provide feedback. Recorded feedback decisions are archived when a reservation is deleted.

## Resource administration

- A room's capacity cannot be reduced if doing so would make the combined capacity insufficient for a current or upcoming reservation.
- Before deleting a room, the administrator must reassign its fixed or maintained equipment. Mobile equipment that is not under maintenance is detached from the room and kept in the inventory.
- Deleting a room removes only that room from its reservations; the reservations stay. If it was the last room, the organizer can choose a replacement before the reservation starts. Deleting equipment still deletes reservations that reserve it. Affected participants are notified about upcoming reservations.

## Room REST API

The API uses HTTP Basic authentication and does not use a session. Authenticated accounts can read room data; only administrators can write it.

| Method and route | Operation |
| --- | --- |
| `GET /api/v1/salles` | List rooms, with optional `q` and `capaciteMin` filters |
| `GET /api/v1/salles/{id}` | View a room |
| `POST /api/v1/salles` | Create a room and return `201 Created` |
| `PUT /api/v1/salles/{id}` | Update a room and return `204 No Content` |
| `DELETE /api/v1/salles/{id}` | Delete a room and return `204 No Content` |

POST and PUT requests expect a JSON body with `name`, `capacity`, and `location`. The API returns `409 Conflict` if a capacity reduction would invalidate a reservation or equipment must be reassigned before a room can be deleted. Equipment reassignment is done in the administration interface. French route segments and the `capaciteMin` query parameter, along with French SQL table and column names, are existing technical contracts retained for compatibility.

## Local development

The project uses Java 21, Spring Boot, Spring MVC, Spring Security, Thymeleaf, Spring Data JPA, H2, Maven, and Tailwind CSS. See the [UML diagrams](docs/conception/uml.md) and the [conceptual data model](docs/conception/mcd.md).

Install a JDK 21 and Node.js with npm. The Maven wrapper is included. Generated CSS is ignored by Git. Build it after cloning, before running the application or packaging the JAR, and after changing Tailwind sources or Tailwind classes in templates.

### Linux and macOS

```sh
npm ci
npm run build:css
./mvnw spring-boot:run
```

### Windows

```ps1
npm ci
npm run build:css
.\mvnw.cmd spring-boot:run
```

The application is available at <http://localhost:8080>. H2 stores the demo database in `./data/workspace.mv.db`. The reservation time zone is configured as `Europe/Paris` by `workspace.time-zone` in [application.properties](src/main/resources/application.properties).

If no administrator account exists at startup, the application creates a local `admin` account with the password `admin`. Change this password before deploying the application.

To run the test suite with an in-memory H2 database on Linux or macOS, use:

```sh
./mvnw "-Dspring.datasource.url=jdbc:h2:mem:workspace-tests" test
```

On Windows, replace `./mvnw` with `./mvnw.cmd`.
