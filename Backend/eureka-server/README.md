# eureka-server (Rentify)

Serveur de découverte de services (**Spring Cloud Netflix Eureka**) – Chapitre 4 du module Architecture Web Distribuée.

- Port : **8761** – dashboard : http://localhost:8761
- Les 7 microservices s'y enregistrent quand ils sont lancés avec le profil Spring `eureka`.
- Eureka est un annuaire, pas un proxy : les appels métier vont directement d'un service à l'autre.

## Lancer
1. `EurekaServerApplication` (triangle vert dans IntelliJ), ou `mvn spring-boot:run`.
2. Ouvrir http://localhost:8761 : « Instances currently registered » est vide au début.
3. Lancer ensuite chaque microservice avec **Active profiles = `eureka`** : il apparaît dans le tableau en moins de 30 s.

## Paramètres (valeurs par défaut du chapitre)
- heartbeat toutes les 30 s ; bail expiré après 90 s sans heartbeat ; éviction toutes les 60 s ;
- cache des clients rafraîchi toutes les 30 s ;
- auto-préservation active (`EUREKA_SELF_PRESERVATION=false` possible en développement uniquement).
