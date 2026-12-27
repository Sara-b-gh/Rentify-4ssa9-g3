import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Estimation, Reservation, Utilisateur, Vehicule } from '../core/models';
import { ToastService } from '../core/toast.service';

/** Réservations : estimation avec remise longue durée (point d'excellence), création, annulation. */
@Component({
  selector: 'app-reservations',
  imports: [FormsModule],
  template: `
    <h1>Réservations</h1>
    <p class="sous-titre">Estimez, réservez et suivez vos locations.</p>

    <div class="carte">
      <h2>Nouvelle réservation</h2>
      <form (ngSubmit)="reserver()">
        <!-- Le personnel réserve pour un client ; un client réserve pour lui-même -->
        @if (auth.estPersonnel()) {
          <label>Client
            <select name="cli" [(ngModel)]="clientId" required>
              @for (u of clients(); track u.id) { <option [ngValue]="u.id">{{ u.prenom }} {{ u.nom }}</option> }
            </select>
          </label>
        }
        <label>Véhicule
          <select name="veh" [(ngModel)]="vehiculeId" (change)="estimation.set(null)" required>
            @for (v of vehicules(); track v.id) {
              <option [ngValue]="v.id">{{ v.marque }} {{ v.modele }} ({{ v.immatriculation }})</option>
            }
          </select>
        </label>
        <label>Du <input name="debut" type="date" [(ngModel)]="debut" required></label>
        <label>Au <input name="fin" type="date" [(ngModel)]="fin" required></label>
        <button type="button" class="secondaire" (click)="estimer()">Estimer le prix</button>
        <button type="submit">Réserver</button>
      </form>

      @if (estimation(); as e) {
        <div class="estimation">
          <div>{{ e.jours }} jour(s) × {{ e.prixJournalier }} TND = {{ e.montantBrut }} TND</div>
          @if (e.remisePourcent > 0) {
            <div>Remise longue durée {{ e.remisePourcent }} % : -{{ e.remise }} TND</div>
          }
          <div><strong>À payer : {{ e.montantNet }} TND</strong>
            <span class="badge" [class.ok]="e.disponible" [class.ko]="!e.disponible">
              {{ e.disponible ? 'Disponible' : 'Indisponible' }}</span></div>
        </div>
      }
      <p class="astuce">Remises : 10 % dès 7 jours, 15 % dès 14 jours, 20 % dès 30 jours.</p>
    </div>

    <div class="carte">
      <h2>Liste ({{ reservations().length }})</h2>
      @if (reservations().length === 0) { <p class="vide">Aucune réservation.</p> }
      @else {
        <table>
          <thead><tr><th>N°</th><th>Client</th><th>Véhicule</th><th>Période</th><th>Montant</th><th>Statut</th><th></th></tr></thead>
          <tbody>
            @for (r of reservations(); track r.id) {
              <tr><td>{{ r.id }}</td><td>{{ r.clientId }}</td><td>{{ r.vehiculeId }}</td>
                  <td>{{ r.dateDebut }} → {{ r.dateFin }}</td><td>{{ r.montantEstime }} TND</td>
                  <td><span class="badge" [class.ok]="r.statut === 'CONFIRMEE'" [class.ko]="r.statut === 'ANNULEE'">{{ r.statut }}</span></td>
                  <td>@if (r.statut === 'CONFIRMEE') {
                    <button class="danger petit" (click)="annuler(r.id)">Annuler</button> }</td></tr>
            }
          </tbody>
        </table>
      }
    </div>
  `,
})
export class ReservationsComponent implements OnInit {
  private api = inject(ApiService);
  auth = inject(AuthService);
  private toast = inject(ToastService);

  vehicules = signal<Vehicule[]>([]);
  reservations = signal<Reservation[]>([]);
  estimation = signal<Estimation | null>(null);
  vehiculeId: number | null = null;
  clients = signal<Utilisateur[]>([]);
  clientId: number | null = null;
  debut = '';
  fin = '';

  ngOnInit(): void {
    this.api.vehicules().subscribe({
      next: (l) => { this.vehicules.set(l); if (l.length) { this.vehiculeId = l[0].id; } },
      error: (e) => this.toast.erreurHttp(e),
    });
    if (this.auth.estPersonnel()) {
      this.api.utilisateurs().subscribe({
        next: (l) => {
          const clients = l.filter((u) => u.role === 'CLIENT');
          this.clients.set(clients);
          this.clientId = clients.length ? clients[0].id : null;
        },
        error: (e) => this.toast.erreurHttp(e),
      });
    }
    this.charger();
  }

  charger(): void {
    this.api.listerReservations().subscribe({ next: (l) => this.reservations.set(l), error: (e) => this.toast.erreurHttp(e) });
  }

  estimer(): void {
    if (!this.vehiculeId) { return; }
    this.api.estimer(this.vehiculeId, this.debut, this.fin).subscribe({
      next: (e) => this.estimation.set(e), error: (e) => this.toast.erreurHttp(e),
    });
  }

  reserver(): void {
    const id = this.auth.estPersonnel() ? this.clientId : this.auth.utilisateur()?.id;
    if (!id || !this.vehiculeId) { return; }
    this.api.creerReservation(id, this.vehiculeId, this.debut, this.fin).subscribe({
      next: (r) => { this.toast.succes(`Réservation n° ${r.id} confirmée : un email est envoyé`); this.estimation.set(null); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  annuler(id: number): void {
    this.api.annulerReservation(id).subscribe({
      next: () => { this.toast.succes(`Réservation n° ${id} annulée : un email est envoyé`); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }
}
