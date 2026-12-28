# maintenance-service — Microservice Maintenance (Rentify)

Responsable : à compléter

Contexte DDD : Maintenance (interventions techniques sur les véhicules)

- Port : **8086**
- Base MySQL : **maintenance_db** (créée automatiquement)
- Identifiants : tous de type `Long` (auto-incrément)
- Références vers les autres services : **par identifiant uniquement** (aucune classe partagée)
- Swagger UI : http://localhost:8086/swagger-ui.html
- Santé : http://localhost:8086/actuator/health

## Lancer

1. Démarrer **MySQL** dans XAMPP.
2. Ouvrir le projet dans IntelliJ (JDK 21), recharger Maven.
3. Lancer `MaintenanceServiceApplication`.
   - Sans MySQL : variable d'environnement `SPRING_PROFILES_ACTIVE=h2`.
4. Ouvrir Swagger.

## Services appelés (à lancer avant de tester)

- **flotte-service** (port 8081)
- **utilisateurs-service** (port 8087)

Si l'un d'eux est arrêté, ce service répond **503**.

## Endpoints

| Méthode | URL | Rôle | Codes |
|---|---|---|---|
| GET | `/api/interventions` | Liste des interventions | 200 |
| GET | `/api/interventions/{id}` | Détail | 200 / 404 |
| POST | `/api/interventions` | Création | 201 / 400 / 404 / 409 / 503 |
| PUT | `/api/interventions/{id}/terminer?cout=150.0` | Terminer, enregistrer le coût et libérer le véhicule | 200 / 400 / 404 / 409 / 503 |
| PUT | `/api/interventions/{id}/annuler` | Annuler et libérer le véhicule | 200 / 404 / 409 / 503 |

## Exemples de corps JSON

**POST /api/interventions**
```json
{
  "vehiculeId": 1,
  "technicienId": 2,
  "type": "Vidange",
  "dateDebut": "2026-12-10",
  "dateFin": "2026-12-11"
}
```

## Scénario de test (Swagger)

1. Prérequis : **Flotte** (8081) avec un véhicule (id 1) et **Utilisateurs** (8087) avec un utilisateur AGENT actif (id 2).
2. POST `/api/interventions` (vehiculeId 1, technicienId 2, Vidange, 2026-12-10 → 2026-12-11) → 201, statut PLANIFIEE.
3. Dans **Flotte** : GET `/api/periodes-indisponibles` → une période créée automatiquement ; `disponibilite` du véhicule sur ces dates → `false`.
4. POST `/api/interventions` avec `vehiculeId` = 99 → 404 ; avec un `technicienId` de rôle CLIENT → 409 ; mêmes dates → 409.
5. PUT `/api/interventions/1/terminer?cout=-5` → 400 ; avec `cout=150.0` → 200 ; dans Flotte la période a disparu (véhicule de nouveau disponible).
6. PUT `/api/interventions/1/terminer?cout=150.0` une 2e fois → 409.
7. Arrêter **Flotte** puis POST `/api/interventions` → 503 et rien n'est enregistré.

## Tests unitaires

`mvn test` (ou IntelliJ : clic droit sur `src/test` puis Run).

## Pousser sur Git

```
git pull
git add Backend/maintenance-service
git commit -m "feat(maintenance): microservice Maintenance"
git push
```
