/**
 * Adresse du Gateway Rentify : le frontend n'appelle QUE le Gateway (port 8080),
 * qui redirige vers le bon microservice (/flotte, /reservations, /contrats...).
 */
export const API_URL = 'http://localhost:8080';
