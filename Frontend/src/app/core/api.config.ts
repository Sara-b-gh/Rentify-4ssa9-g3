/**
 * Adresse du Gateway Rentify : le frontend n'appelle QUE le Gateway (port 8080),
 * qui redirige vers le bon microservice (/flotte, /reservations, /contrats...).
 */
export const API_URL = 'http://localhost:8080';

/** Outils de démonstration (ouverts dans un nouvel onglet depuis le tableau de bord). */
export const OUTILS = {
  swagger: 'http://localhost:8080/swagger-ui.html',
  mailhog: 'http://localhost:8025',
  rabbitmq: 'http://localhost:15672',
  adminer: 'http://localhost:8090',
};
