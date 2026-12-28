# Rentify : tests et préparation de la validation

## 1. Démarrage (dans cet ordre)
1. `cd docker` puis `docker compose up -d` (MySQL, RabbitMQ, MailHog, Adminer).
2. Keycloak sur le port 8180, realm `utilisateurs-service/keycloak/rentify-realm.json` importé.
3. Dans IntelliJ : **Reload Maven** (le pom du Gateway a changé), puis lancer Eureka (si utilisé),
   les 8 services avec vos profils habituels, et le Gateway en dernier.
4. `cd rentify-frontend`, `npm install`, `npm start`, ouvrir http://localhost:4200

## 2. Préparer les comptes
| Compte | Comment |
|---|---|
| ADMIN | `admin@rentify.tn` / `admin123` (importé avec le realm) |
| CLIENT (2 comptes) | onglet Inscription du frontend |
| AGENT (technicien) | Swagger > Utilisateurs > POST `/api/auth/login` (admin), Authorize, puis POST `/api/utilisateurs` avec `"role": "AGENT"` |

## 3. Tests Swagger (http://localhost:8080/swagger-ui.html)
Coller le token dans **Authorize** (le bouton existe maintenant pour tous les services).

| Test | Token | Attendu |
|---|---|---|
| POST Flotte `/api/categories` | aucun | 401 |
| POST Flotte `/api/categories` | CLIENT | 403 |
| POST Flotte `/api/categories` | ADMIN | 201 |
| GET Maintenance `/api/interventions` | CLIENT | 403 |
| GET Reservations `/api/reservations` | CLIENT | 200, seulement ses réservations |
| GET Reservations `/api/reservations/{id d'un autre client}` | CLIENT | 403 |
| DELETE Infractions `/api/infractions/{id}` | AGENT | 403 |

## 4. Scénario de démonstration
1. **ADMIN** : ajouter une catégorie puis un véhicule.
2. **CLIENT** : le menu n'a ni Maintenance ni Infractions ; rechercher, estimer, réserver.
3. **ADMIN** : créer le contrat. Puis dans Swagger (obligatoire pour « Identifier ») :
   - Utilisateurs > POST `/api/permis` pour le client (`utilisateurId`, `numero`, `dateObtention`, `dateExpiration` future) ;
   - Contrats > POST `/api/conducteurs` avec `{"contratId": 1, "userId": <id du client>, "principal": true}`.
4. **ADMIN** : Infractions > ajouter (date comprise dans le contrat) > Identifier > voir l'email dans MailHog.
5. **ADMIN** : clôturer le contrat, générer la facture.
6. **CLIENT** : Mes factures > payer > voir Mes emails.
7. **ADMIN** : Maintenance > planifier > le véhicule n'est plus disponible sur ces dates > modifier > terminer.

## 5. Questions probables du professeur
- **Pourquoi un Gateway ?** Point d'entrée unique : routage, CORS et ici authentification et autorisation.
- **Qui authentifie ?** Keycloak émet un JWT ; le Gateway vérifie sa signature et lit les rôles.
- **401 ou 403 ?** 401 : pas de token valide. 403 : identifié, mais rôle insuffisant.
- **Cacher les boutons suffit-il ?** Non. C'est du confort ; la protection est côté serveur.
- **Comment un client ne voit que ses données ?** Le Gateway ajoute `X-Client-Id` (après avoir supprimé
  celui du navigateur) et chaque service filtre ses propres données.
- **Synchrone ou asynchrone ?** OpenFeign pour les vérifications entre services, RabbitMQ pour les emails.
- **Et une base par service ?** Chaque contexte DDD possède ses données et référence les autres par identifiant.
- **Limite connue ?** Les ports 8081 à 8088 restent accessibles directement en local. En production, seul
  le Gateway serait exposé (réseau Docker privé), ou chaque service validerait aussi le JWT.
