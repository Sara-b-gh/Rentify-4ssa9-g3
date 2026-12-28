# contrats-service — Microservice Contrats (Rentify)

Responsable : à compléter

Contexte DDD : Contrats (contrat de location, conducteurs, états des lieux)

- Port : **8083**
- Base MySQL : **contrats_db** (créée automatiquement)
- Identifiants : tous de type `Long` (auto-incrément)
- Références vers les autres services : **par identifiant uniquement** (aucune classe partagée)
- Swagger UI : http://localhost:8083/swagger-ui.html
- Santé : http://localhost:8083/actuator/health

## Lancer

1. Démarrer **MySQL** dans XAMPP.
2. Ouvrir le projet dans IntelliJ (JDK 21), recharger Maven.
3. Lancer `ContratsServiceApplication`.
   - Sans MySQL : variable d'environnement `SPRING_PROFILES_ACTIVE=h2`.
4. Ouvrir Swagger.

## Services appelés (à lancer avant de tester)

- **reservation-service** (port 8082)
- **utilisateurs-service** (port 8087)

Si l'un d'eux est arrêté, ce service répond **503**.

## Endpoints

| Méthode | URL | Rôle | Codes |
|---|---|---|---|
| GET | `/api/contrats` | Liste des contrats | 200 |
| GET | `/api/contrats/{id}` | Détail | 200 / 404 |
| POST | `/api/contrats` | Création | 201 / 400 / 404 / 409 / 503 |
| DELETE | `/api/contrats/{id}` | Suppression | 204 / 404 |
| PUT | `/api/contrats/{id}/cloturer?kmRetour=12500` | Clôturer le contrat | 200 / 400 / 404 / 409 |
| GET | `/api/contrats/actif?vehiculeId=1&dateHeure=2026-12-03T14:30:00` | Contrat d'un véhicule à une date (utilisé par Infractions) | 200 / 404 |
| GET | `/api/conducteurs` | Liste des conducteurs | 200 |
| GET | `/api/conducteurs/{id}` | Détail | 200 / 404 |
| POST | `/api/conducteurs` | Création | 201 / 400 / 404 / 409 / 503 |
| DELETE | `/api/conducteurs/{id}` | Suppression | 204 / 404 |
| GET | `/api/conducteurs/par-contrat/{contratId}` | Conducteurs d'un contrat | 200 |
| GET | `/api/etats-des-lieux` | Liste des état des lieuxs | 200 |
| GET | `/api/etats-des-lieux/{id}` | Détail | 200 / 404 |
| POST | `/api/etats-des-lieux` | Création | 201 / 400 / 404 / 409 / 503 |
| PUT | `/api/etats-des-lieux/{id}` | Modification | 200 / 400 / 404 / 409 |
| DELETE | `/api/etats-des-lieux/{id}` | Suppression | 204 / 404 |
| GET | `/api/etats-des-lieux/par-contrat/{contratId}` | États des lieux d'un contrat | 200 |

## Exemples de corps JSON

**POST /api/contrats**
```json
{
  "reservationId": 1,
  "kmDepart": 12000
}
```

**POST /api/conducteurs**
```json
{
  "contratId": 1,
  "userId": 1,
  "principal": true
}
```

**POST /api/etats-des-lieux**
```json
{
  "contratId": 1,
  "type": "DEPART",
  "carburant": "Plein",
  "dommages": "Aucun"
}
```

## Scénario de test (Swagger)

1. Prérequis : **Utilisateurs** (8087), **Flotte** (8081) et **Réservation** (8082) lancés, avec un client (id 1) actif et son permis valide, un véhicule (id 1) et une réservation confirmée (id 1).
2. POST `/api/contrats` avec `{"reservationId": 1, "kmDepart": 12000}` → 201 ; `clientId`, `vehiculeId` et les dates sont repris automatiquement de la réservation.
3. POST `/api/contrats` avec `reservationId` = 999 → 404 (introuvable dans Réservation) ; le refaire avec 1 → 409.
4. Annuler la réservation dans **Réservation**, puis POST `/api/contrats` pour elle → 409 (non confirmée).
5. POST `/api/conducteurs` (contratId 1, userId 1, principal true) → 201 ; `numeroPermis` est repris du service Utilisateurs.
6. POST `/api/conducteurs` avec `userId` = 99 → 404 ; avec un utilisateur sans permis valide → 404 ou 409 ; un 2e principal → 409.
7. POST `/api/etats-des-lieux` (DEPART) → 201 ; refaire DEPART → 409 ; RETOUR → 201.
8. PUT `/api/contrats/1/cloturer?kmRetour=11000` → 400 ; avec 12500 → 200 ; refaire → 409.
9. Arrêter **Réservation** puis POST `/api/contrats` → 503.

## Tests unitaires

`mvn test` (ou IntelliJ : clic droit sur `src/test` puis Run).

## Pousser sur Git

```
git pull
git add Backend/contrats-service
git commit -m "feat(contrats): microservice Contrats"
git push
```
