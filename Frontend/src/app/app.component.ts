import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { ToastService } from './core/toast.service';

/** Cadre de l'application : barre de navigation, message de retour et contenu de la page. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="barre">
      <a class="logo" routerLink="/">
        <!-- Icône voiture simple (dessin original) -->
        <svg viewBox="0 0 48 48" aria-hidden="true">
          <path d="M6 28l4-9c.6-1.4 2-2.3 3.5-2.3h21c1.5 0 2.9.9 3.5 2.3l4 9v6a2 2 0 0 1-2 2h-3a3 3 0 0 1-6 0H17a3 3 0 0 1-6 0H8a2 2 0 0 1-2-2v-6z" fill="#f97316"/>
          <path d="M13 19.5h22l2.6 6H10.4z" fill="#17161a" opacity=".85"/>
          <circle cx="14" cy="35" r="3.2" fill="#17161a"/><circle cx="34" cy="35" r="3.2" fill="#17161a"/>
        </svg>
        <span>Rent<em>ify</em></span>
      </a>
      @if (auth.connecte()) {
        <nav>
          <a routerLink="/" routerLinkActive="actif" [routerLinkActiveOptions]="{ exact: true }">Tableau de bord</a>
          <a routerLink="/vehicules" routerLinkActive="actif">Véhicules</a>
          <a routerLink="/reservations" routerLinkActive="actif">{{ auth.estPersonnel() ? 'Réservations' : 'Mes réservations' }}</a>
          <a routerLink="/contrats" routerLinkActive="actif">{{ auth.estPersonnel() ? 'Contrats' : 'Mes contrats' }}</a>
          <a routerLink="/factures" routerLinkActive="actif">{{ auth.estPersonnel() ? 'Factures' : 'Mes factures' }}</a>
          @if (auth.estPersonnel()) {
            <a routerLink="/maintenance" routerLinkActive="actif">Maintenance</a>
          }
          <a routerLink="/infractions" routerLinkActive="actif">{{ auth.estPersonnel() ? 'Infractions' : 'Mes infractions' }}</a>
          <a routerLink="/notifications" routerLinkActive="actif">{{ auth.estPersonnel() ? 'Emails' : 'Mes emails' }}</a>
        </nav>
        <div class="profil">
          <span>{{ auth.utilisateur()?.prenom }} {{ auth.utilisateur()?.nom }}</span>
          <button class="secondaire" (click)="auth.deconnexion()">Déconnexion</button>
        </div>
      }
    </header>

    @if (toast.message(); as m) {
      <div class="toast" [class.erreur]="m.erreur">{{ m.texte }}</div>
    }

    <main><router-outlet /></main>
  `,
})
export class AppComponent {
  auth = inject(AuthService);
  toast = inject(ToastService);
}
