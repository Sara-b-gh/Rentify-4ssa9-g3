# flotte-service — Microservice Flotte (Rentify)

Contexte DDD : Flotte (véhicules, catégories, périodes d'indisponibilité)

- Port : **8081**
- Base MySQL : **flotte_db** (créée automatiquement)
- Identifiants : tous de type `Long` (auto-incrément)
- Références vers les autres services : **par identifiant uniquement** (aucune classe partagée)
- Swagger UI : http://localhost:8081/swagger-ui.html
- Santé : http://localhost:8081/actuator/health

## Lancer

1. Démarrer **MySQL** dans XAMPP.
2. Ouvrir le projet dans IntelliJ (JDK 21), recharger Maven.
3. Lancer `FlotteServiceApplication`.
   - Sans MySQL : variable d'environnement `SPRING_PROFILES_ACTIVE=h2`.
4. Ouvrir Swagger.

## Endpoints

| Méthode | URL | Rôle | Codes |
|---|---|---|---|
| GET | `/api/categories` | Liste des catégories | 200 |
| GET | `/api/categories/{id}` | Détail | 200 / 404 |
| POST | `/api/categories` | Création | 201 / 400 / 404 / 409 / 503 |
| PUT | `/api/categories/{id}` | Modification | 200 / 400 / 404 / 409 |
| DELETE | `/api/categories/{id}` | Suppression | 204 / 404 |
| GET | `/api/vehicules` | Liste des véhicules | 200 |
| GET | `/api/vehicules/disponibles?debut=2026-12-01&fin=2026-12-05` | Véhicules disponibles sur la période | 200 / 400 |
| GET | `/api/vehicules/{id}` | Détail | 200 / 404 |
| POST | `/api/vehicules` | Création | 201 / 400 / 404 / 409 / 503 |
| PUT | `/api/vehicules/{id}` | Modification | 200 / 400 / 404 / 409 |
| PATCH | `/api/vehicules/{id}/statut` | Modification ciblée du statut | 200 / 400 / 404 |
| DELETE | `/api/vehicules/{id}` | Suppression | 204 / 404 |
| GET | `/api/vehicules/{id}/disponibilite?debut=2026-12-01&fin=2026-12-05` | Disponibilité + prix (utilisé par Réservation) | 200 / 400 / 404 |
| GET | `/api/vehicules/par-immatriculation/{immatriculation}` | Véhicule par immatriculation (utilisé par Infractions) | 200 / 404 |
| GET | `/api/periodes-indisponibles` | Liste des périodes | 200 |
| GET | `/api/periodes-indisponibles/{id}` | Détail | 200 / 404 |
| POST | `/api/periodes-indisponibles` | Création | 201 / 400 / 404 / 409 / 503 |
| PUT | `/api/periodes-indisponibles/{id}` | Modification | 200 / 400 / 404 / 409 |
| DELETE | `/api/periodes-indisponibles/{id}` | Suppression | 204 / 404 |
| DELETE | `/api/periodes-indisponibles/par-source/{sourceId}` | Supprimer les périodes d'une source (utilisé par Maintenance) | 204 |

## Exemples de corps JSON

**POST /api/categories**
```json
{
  "nom": "Citadine",
  "tarifJournalier": 50.0
}
```

**POST /api/vehicules**
```json
{
  "immatriculation": "123 TUN 4567",
  "marque": "Renault",
  "modele": "Clio",
  "kilometrage": 12000,
  "categorieId": 1
}
```

**PATCH /api/vehicules/{id}/statut**
```json
{
  "statut": "EN_MAINTENANCE"
}
```

**POST /api/periodes-indisponibles**
```json
{
  "vehiculeId": 1,
  "dateDebut": "2026-12-10",
  "dateFin": "2026-12-15",
  "motif": "Révision"
}
```

## Scénario de test (Swagger)

1. POST `/api/categories` (Citadine, 50.0) → 201, noter l'`id` (1).
2. POST `/api/vehicules` avec `categorieId` = 1 → 201.
3. POST `/api/vehicules` avec la même immatriculation → 409.
4. POST `/api/vehicules` avec `categorieId` = 99 → 404.
5. GET `/api/vehicules/1/disponibilite?debut=2026-12-01&fin=2026-12-05` → `{"disponible":true,"prixJournalier":50.0}`.
5a. GET `/api/vehicules/disponibles?debut=2026-12-01&fin=2026-12-05` → liste des véhicules disponibles sans période d'indisponibilité chevauchante.
6. POST `/api/periodes-indisponibles` (véhicule 1, 2026-12-01 → 2026-12-10) → 201, puis refaire l'étape 5 → `disponible:false`.
7. GET `/api/vehicules/999` → 404.
8. GET `/api/vehicules/par-immatriculation/123%20TUN%204567` → le véhicule (utilisé par Infractions).
9. Après avoir planifié une intervention dans **Maintenance** pour ce véhicule, la période apparaît dans `/api/periodes-indisponibles` et `disponibilite` renvoie `false`.

## Tests unitaires

`mvn test` (ou IntelliJ : clic droit sur `src/test` puis Run).

## Événements RabbitMQ

Flotte consomme `reservation.confirmee` et `reservation.annulee` sur l'échange `rentify.events`.
Les messages sont appliqués de façon répétable en associant la période à l'identifiant de réservation.
Les erreurs sont retentées trois fois, puis envoyées dans la file `flotte.reservation.dlq`.
RabbitMQ est désactivé par défaut; démarrer le broker puis définir `RABBIT_ENABLED=true` pour activer la consommation.

## Pousser sur Git

```
git pull
git add Backend/flotte-service
git commit -m "feat(flotte): microservice Flotte"
git push
```
