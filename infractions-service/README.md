# infractions-service — Microservice Infractions (Rentify)

Responsable : à compléter

Contexte DDD : Infractions (contraventions et identification du conducteur)

- Port : **8084**
- Base MySQL : **infractions_db** (créée automatiquement)
- Identifiants : tous de type `Long` (auto-incrément)
- Références vers les autres services : **par identifiant uniquement** (aucune classe partagée)
- Swagger UI : http://localhost:8084/swagger-ui.html
- Santé : http://localhost:8084/actuator/health

## Lancer

1. Démarrer **MySQL** dans XAMPP.
2. Ouvrir le projet dans IntelliJ (JDK 21), recharger Maven.
3. Lancer `InfractionsServiceApplication`.
   - Sans MySQL : variable d'environnement `SPRING_PROFILES_ACTIVE=h2`.
4. Ouvrir Swagger.

## Services appelés (à lancer avant de tester)

- **flotte-service** (port 8081)
- **contrats-service** (port 8083)

Si l'un d'eux est arrêté, ce service répond **503**.

## Endpoints

| Méthode | URL | Rôle | Codes |
|---|---|---|---|
| GET | `/api/infractions` | Liste des infractions | 200 |
| GET | `/api/infractions/{id}` | Détail | 200 / 404 |
| POST | `/api/infractions` | Création | 201 / 400 / 404 / 409 / 503 |
| PUT | `/api/infractions/{id}` | Modification | 200 / 400 / 404 / 409 |
| DELETE | `/api/infractions/{id}` | Suppression | 204 / 404 |
| GET | `/api/infractions/par-immatriculation/{immatriculation}` | Infractions d'un véhicule | 200 |
| POST | `/api/infractions/{id}/identifier` | Identifier le conducteur (appelle Flotte puis Contrats) | 201 / 404 / 409 / 503 |
| GET | `/api/identifications` | Liste des identifications | 200 |
| GET | `/api/identifications/{id}` | Détail | 200 / 404 |
| GET | `/api/identifications/par-infraction/{infractionId}` | Identification d'une infraction (utilisé par Facturation) | 200 / 404 |

## Exemples de corps JSON

**POST /api/infractions**
```json
{
  "immatriculation": "123 TUN 4567",
  "dateHeure": "2026-12-03T14:30:00",
  "lieu": "Avenue Habib Bourguiba, Tunis",
  "montant": 60.0
}
```

## Scénario de test (Swagger)

1. Prérequis : **Flotte** (8081) avec un véhicule `123 TUN 4567`, **Contrats** (8083) avec un contrat sur ce véhicule couvrant le 3 décembre et un conducteur principal.
2. POST `/api/infractions` (immatriculation `123 TUN 4567`, dateHeure `2026-12-03T14:30:00`, montant 60) → 201, statut NOUVELLE.
3. POST `/api/infractions` avec une immatriculation inconnue → 404 (introuvable dans Flotte) ; avec `montant` -5 → 400.
4. POST `/api/infractions/1/identifier` → 201 : le conducteur principal du contrat actif est trouvé automatiquement.
5. GET `/api/infractions/1` → statut IDENTIFIEE ; refaire `identifier` → 409.
6. POST `/api/infractions` avec une date hors de tout contrat puis `identifier` → 404.
7. Arrêter **Contrats** puis `identifier` → 503.

## Tests unitaires

`mvn test` (ou IntelliJ : clic droit sur `src/test` puis Run).

## Pousser sur Git

```
git pull
git add Backend/infractions-service
git commit -m "feat(infractions): microservice Infractions"
git push
```
