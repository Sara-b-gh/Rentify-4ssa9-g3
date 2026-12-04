# Rentify – Frontend Angular 19

Interface du parcours complet : connexion/inscription, véhicules (recherche de disponibilité),
réservations (estimation avec remise), contrats, factures/paiements, historique des emails.

## Lancer
1. Démarrer le backend (Docker, Keycloak, services, Gateway sur http://localhost:8080).
2. Dans ce dossier (CMD) :

    npm install
    npm start

3. Ouvrir http://localhost:4200

Le frontend appelle uniquement le Gateway (`src/app/core/api.config.ts`, `API_URL`).
Le CORS est autorisé pour `http://localhost:*` dans le Gateway.
