import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Contrat, Reservation } from '../core/models';
import { ToastService } from '../core/toast.service';

/** Contrats : création à partir d'une réservation CONFIRMEE, puis clôture avec le kilométrage de retour. */
@Component({
  selector: 'app-contrats',
  imports: [FormsModule],
  template: `
    <h1>Contrats</h1>
    <p class="sous-titre">Contrats de location.</p>

    @if (auth.estPersonnel()) {
    <div class="carte">
      <h2>Nouveau contrat</h2>
      @if (confirmees().length === 0) { <p class="vide">Aucune réservation confirmée disponible.</p> }
      @else {
        <form (ngSubmit)="creer()">
          <label>Réservation confirmée
            <select name="res" [(ngModel)]="reservationId" required>
              @for (r of confirmees(); track r.id) {
                <option [ngValue]="r.id">n° {{ r.id }} : {{ r.dateDebut }} → {{ r.dateFin }} ({{ r.montantEstime }} TND)</option>
              }
            </select>
          </label>
          <label>Kilométrage de départ <input name="km" type="number" min="0" [(ngModel)]="kmDepart" required></label>
          <button type="submit">Créer le contrat</button>
        </form>
      }
    </div>
    }

    <div class="carte">
      <h2>Liste ({{ contrats().length }})</h2>
      @if (contrats().length === 0) { <p class="vide">Aucun contrat.</p> }
      @else {
        <table>
          <thead><tr><th>N°</th><th>Réservation</th><th>Période</th><th>Km départ</th><th>Km retour</th><th>Frais de retard</th><th>Statut</th>@if (auth.estPersonnel()) { <th>Clôture</th> }</tr></thead>
          <tbody>
            @for (c of contrats(); track c.id) {
              <tr><td>{{ c.id }}</td><td>{{ c.reservationId }}</td><td>{{ c.dateDebut }} → {{ c.dateFin }}</td>
                  <td>{{ c.kmDepart }}</td><td>{{ c.kmRetour ?? '-' }}</td>
                  <td>{{ c.fraisRetard ? c.fraisRetard + ' TND' : '-' }}</td>
                  <td><span class="badge" [class.ok]="c.statut === 'CLOTURE'" [class.attente]="c.statut !== 'CLOTURE'">{{ c.statut }}</span></td>
                  @if (auth.estPersonnel()) { <td>@if (c.statut !== 'CLOTURE') {
                    <input class="petit" type="number" [min]="c.kmDepart" placeholder="km retour" #km>
                    <input class="petit" type="date" title="Date de retour (aujourd’hui par défaut)" #retour>
                    <button class="petit" (click)="cloturer(c.id, +km.value, retour.value)">Clôturer</button> }</td> }</tr>
            }
          </tbody>
        </table>
      }
    </div>
  `,
})
export class ContratsComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  auth = inject(AuthService);

  contrats = signal<Contrat[]>([]);
  confirmees = signal<Reservation[]>([]);
  reservationId: number | null = null;
  kmDepart = 0;

  ngOnInit(): void { this.charger(); }

  charger(): void {
    this.api.listerContrats().subscribe({
      next: (cs) => {
        this.contrats.set(cs);
        // On ne propose que les réservations confirmées qui n'ont pas encore de contrat
        this.api.listerReservations().subscribe({
          next: (rs) => {
            const prises = new Set(cs.map((c) => c.reservationId));
            const libres = rs.filter((r) => r.statut === 'CONFIRMEE' && !prises.has(r.id));
            this.confirmees.set(libres);
            this.reservationId = libres.length ? libres[0].id : null;
          },
        });
      },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  creer(): void {
    if (!this.reservationId) { return; }
    this.api.creerContrat(this.reservationId, this.kmDepart).subscribe({
      next: (c) => { this.toast.succes(`Contrat n° ${c.id} créé`); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  cloturer(id: number, kmRetour: number, dateRetour: string): void {
    this.api.cloturerContrat(id, kmRetour, dateRetour).subscribe({
      next: () => { this.toast.succes(`Contrat n° ${id} clôturé : un email est envoyé`); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }
}
