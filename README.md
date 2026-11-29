# WorkSpace

## Objectif
Gérer les salles, les équipements et les réservations d’une entreprise.

## Utilisateurs
- Administrateur : gère les salles et les équipements.
- Employé : consulte les salles et le matériel, réserve un créneau et gère son profil.

## Fonctionnalités
- Inscription publique et connexion des employés ; l’inscription attribue le rôle `EMPLOYE`.
- Gérer les salles et les équipements, dont leur affectation et leur état de maintenance.
- Consulter les disponibilités et réserver une salle avec du matériel mobile.
- Empêcher les réservations qui se chevauchent et respecter la capacité des salles.
- Modifier son profil et son mot de passe.

## Règles métier
- Une réservation concerne une salle, un employé, un créneau et éventuellement des équipements mobiles.
- Une salle ou un équipement ne peut pas avoir deux réservations qui se chevauchent.
- Le nombre de participants ne dépasse pas la capacité de la salle.


## Technologies envisagées
- Java 21
- Spring Boot
- Spring MVC et Thymeleaf
- Tailwind
- Spring Data JPA
- H2
- Maven

## Développement local

Prérequis : Java 21 et Node.js avec npm.

Au premier démarrage, si aucun administrateur n’existe encore, le bootstrap crée le compte `admin` avec le mot de passe `admin`. Ce compte convient au développement local seulement ; changez le mot de passe avant toute mise en service.

Le CSS généré par Tailwind est ignoré par Git. Après un nouveau clone, installez les dépendances et compilez le CSS avant de lancer l’application ou de construire le JAR. Relancez `npm run build:css` après une modification des sources Tailwind ou des classes Tailwind dans les templates.


Sous Linux/macOS :

```bash
npm ci
npm run build:css
./mvnw spring-boot:run
```

Sous Windows :

```powershell
npm ci
npm run build:css
.\mvnw.cmd spring-boot:run
```
