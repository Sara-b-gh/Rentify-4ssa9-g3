# gateway-service (port 8080)

Point d'entrée unique de Rentify + **un seul Swagger** pour tous les microservices.

- Swagger : http://localhost:8080/swagger-ui.html -> liste déroulante **"Select a definition"** : choisir le microservice.
- Routage : `http://localhost:8080/<service>/api/...` (ex. `/flotte/api/vehicules`, `/reservations/api/reservations`).
- Sans Eureka : adresses directes (localhost:808x). Avec le profil `eureka` : `lb://nom-du-service`.
