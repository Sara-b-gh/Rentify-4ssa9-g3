import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API_URL } from './api.config';
import {
  Categorie, Contrat, Estimation, Facture, Notification, Paiement, Reservation, Reste,
  StatsInfractions, StatsMaintenance, Vehicule, VehiculeDisponible
} from './models';

/** Tous les appels REST, regroupés par microservice. Tout passe par le Gateway. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  private flotte = `${API_URL}/flotte/api`;
  private reservations = `${API_URL}/reservations/api`;
  private contrats = `${API_URL}/contrats/api`;
  private facturation = `${API_URL}/facturation/api`;
  private notifications = `${API_URL}/notifications/api`;
  private infractions = `${API_URL}/infractions/api`;
  private maintenance = `${API_URL}/maintenance/api`;

  // ---------- Flotte ----------
  categories() { return this.http.get<Categorie[]>(`${this.flotte}/categories`); }
  creerCategorie(nom: string, tarifJournalier: number) {
    return this.http.post<Categorie>(`${this.flotte}/categories`, { nom, tarifJournalier });
  }
  vehicules() { return this.http.get<Vehicule[]>(`${this.flotte}/vehicules`); }
  creerVehicule(v: Omit<Vehicule, 'id'>) { return this.http.post<Vehicule>(`${this.flotte}/vehicules`, v); }
  /** Point d'excellence Flotte : véhicules louables sur une période, avec prix total. */
  vehiculesDisponibles(debut: string, fin: string, categorieId?: number | null) {
    let params = new HttpParams().set('debut', debut).set('fin', fin);
    if (categorieId) { params = params.set('categorieId', categorieId); }
    return this.http.get<VehiculeDisponible[]>(`${this.flotte}/vehicules/disponibles`, { params });
  }

  // ---------- Réservation ----------
  listerReservations() { return this.http.get<Reservation[]>(`${this.reservations}/reservations`); }
  creerReservation(clientId: number, vehiculeId: number, dateDebut: string, dateFin: string) {
    return this.http.post<Reservation>(`${this.reservations}/reservations`, { clientId, vehiculeId, dateDebut, dateFin });
  }
  annulerReservation(id: number) { return this.http.delete<void>(`${this.reservations}/reservations/${id}`); }
  /** Point d'excellence Réservation : prix dynamique (remise longue durée). */
  estimer(vehiculeId: number, debut: string, fin: string) {
    const params = new HttpParams().set('vehiculeId', vehiculeId).set('debut', debut).set('fin', fin);
    return this.http.get<Estimation>(`${this.reservations}/reservations/estimation`, { params });
  }

  // ---------- Contrats ----------
  listerContrats() { return this.http.get<Contrat[]>(`${this.contrats}/contrats`); }
  creerContrat(reservationId: number, kmDepart: number) {
    return this.http.post<Contrat>(`${this.contrats}/contrats`, { reservationId, kmDepart });
  }
  cloturerContrat(id: number, kmRetour: number) {
    return this.http.put<Contrat>(`${this.contrats}/contrats/${id}/cloturer`, null,
      { params: new HttpParams().set('kmRetour', kmRetour) });
  }

  // ---------- Facturation ----------
  listerFactures() { return this.http.get<Facture[]>(`${this.facturation}/factures`); }
  creerFacture(contratId: number) { return this.http.post<Facture>(`${this.facturation}/factures`, { contratId }); }
  reste(factureId: number) { return this.http.get<Reste>(`${this.facturation}/factures/${factureId}/reste`); }
  payer(factureId: number, montant: number, mode: string) {
    return this.http.post<Paiement>(`${this.facturation}/paiements`, { factureId, montant, mode });
  }
  paiementsDeFacture(factureId: number) {
    return this.http.get<Paiement[]>(`${this.facturation}/paiements/par-facture/${factureId}`);
  }

  // ---------- Notification ----------
  listerNotifications() { return this.http.get<Notification[]>(`${this.notifications}/notifications`); }
  renvoyerNotification(id: number) { return this.http.post<Notification>(`${this.notifications}/notifications/${id}/renvoyer`, null); }

  // ---------- Statistiques (points d'excellence Infractions et Maintenance) ----------
  statsInfractions() { return this.http.get<StatsInfractions>(`${this.infractions}/infractions/statistiques`); }
  statsMaintenance() { return this.http.get<StatsMaintenance>(`${this.maintenance}/interventions/statistiques`); }
}
