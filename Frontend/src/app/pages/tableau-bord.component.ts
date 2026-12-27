import { Component, OnInit, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { StatsInfractions, StatsMaintenance } from '../core/models';
import { ToastService } from '../core/toast.service';

/** Vue d'ensemble : compteurs et, pour le personnel, statistiques. */
@Component({
  selector: 'app-tableau-bord',
  template: `
    <section class="hero">
      <h1>Bonjour {{ auth.utilisateur()?.prenom }}</h1>
      <p class="sous-titre">{{ auth.estPersonnel() ? "Vue d'ensemble de l'agence" : 'Votre espace de location' }}</p>
      <svg viewBox="0 0 400 140" aria-hidden="true">
        <path d="M20 100l28-44c6-9 16-14 27-14h130c12 0 23 5 31 14l32 30 50 8c10 2 17 10 17 20v6H20z" fill="#f97316"/>
        <path d="M80 56h82v30H60zM172 56h40c6 0 11 3 15 7l16 23h-71z" fill="#17161a" opacity=".85"/>
        <circle cx="110" cy="108" r="20" fill="#17161a"/><circle cx="110" cy="108" r="9" fill="#d6d3d1"/>
        <circle cx="300" cy="108" r="20" fill="#17161a"/><circle cx="300" cy="108" r="9" fill="#d6d3d1"/>
      </svg>
      <div class="rayure"></div>
    </section>

    <div class="grille">
      <div class="carte"><div class="chiffre">{{ compteurs().vehicules }}</div><div class="libelle">Véhicules</div></div>
      <div class="carte"><div class="chiffre">{{ compteurs().reservations }}</div><div class="libelle">Réservations</div></div>
      <div class="carte"><div class="chiffre">{{ compteurs().contrats }}</div><div class="libelle">Contrats</div></div>
      <div class="carte"><div class="chiffre">{{ compteurs().factures }}</div><div class="libelle">Factures</div></div>
      <div class="carte"><div class="chiffre">{{ compteurs().emails }}</div><div class="libelle">{{ auth.estPersonnel() ? 'Emails envoyés' : 'Mes emails' }}</div></div>
    </div>

    @if (auth.estPersonnel()) {
    <div class="grille">
      <div class="carte">
        <h2>Infractions (statistiques)</h2>
        @if (infractions(); as s) {
          <p><strong>{{ s.total }}</strong> infraction(s) pour <strong>{{ s.montantTotal }} TND</strong>
             (moyenne {{ s.montantMoyen }} TND)</p>
          <p class="libelle">Véhicule le plus verbalisé : {{ s.vehiculeLePlusVerbalise ?? '-' }}</p>
        } @else { <p class="vide">Service Infractions indisponible.</p> }
      </div>
      <div class="carte">
        <h2>Maintenance (statistiques)</h2>
        @if (maintenance(); as s) {
          <p><strong>{{ s.total }}</strong> intervention(s), coût total <strong>{{ s.coutTotal }} TND</strong>
             (moyenne {{ s.coutMoyen }} TND)</p>
          <p class="libelle">Véhicule le plus coûteux : {{ s.vehiculeLePlusCouteux ?? '-' }}</p>
        } @else { <p class="vide">Service Maintenance indisponible.</p> }
      </div>
    </div>
    }
  `,
})
export class TableauBordComponent implements OnInit {
  private api = inject(ApiService);
  auth = inject(AuthService);
  private toast = inject(ToastService);

  compteurs = signal({ vehicules: 0, reservations: 0, contrats: 0, factures: 0, emails: 0 });
  infractions = signal<StatsInfractions | null>(null);
  maintenance = signal<StatsMaintenance | null>(null);

  ngOnInit(): void {
    forkJoin({
      vehicules: this.api.vehicules(), reservations: this.api.listerReservations(),
      contrats: this.api.listerContrats(), factures: this.api.listerFactures(),
      emails: this.api.listerNotifications(),
    }).subscribe({
      next: (r) => this.compteurs.set({
        vehicules: r.vehicules.length, reservations: r.reservations.length, contrats: r.contrats.length,
        factures: r.factures.length, emails: r.emails.length }),
      error: (e) => this.toast.erreurHttp(e),
    });
    if (!this.auth.estPersonnel()) { return; }   // les statistiques sont réservées au personnel
    // Les statistiques sont facultatives : si un service est arrêté, la carte l'indique.
    this.api.statsInfractions().subscribe({ next: (s) => this.infractions.set(s), error: () => this.infractions.set(null) });
    this.api.statsMaintenance().subscribe({ next: (s) => this.maintenance.set(s), error: () => this.maintenance.set(null) });
  }
}
