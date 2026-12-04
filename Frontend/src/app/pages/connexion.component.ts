import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { ToastService } from '../core/toast.service';

/** Connexion (token Keycloak via le service Utilisateurs) et inscription d'un nouveau client. */
@Component({
  selector: 'app-connexion',
  imports: [FormsModule],
  template: `
    <div class="connexion-page">
      <div class="connexion-visuel">
        <div>
          <h1>Louez la bonne voiture,<br>au bon prix.</h1>
          <p>Réservez en ligne, signez votre contrat et payez votre facture, le tout depuis un seul endroit.</p>
        </div>
        <svg viewBox="0 0 400 140" aria-hidden="true">
          <path d="M20 100l28-44c6-9 16-14 27-14h130c12 0 23 5 31 14l32 30 50 8c10 2 17 10 17 20v6H20z" fill="#f97316"/>
          <path d="M80 56h82v30H60zM172 56h40c6 0 11 3 15 7l16 23h-71z" fill="#17161a" opacity=".85"/>
          <circle cx="110" cy="108" r="20" fill="#17161a"/><circle cx="110" cy="108" r="9" fill="#d6d3d1"/>
          <circle cx="300" cy="108" r="20" fill="#17161a"/><circle cx="300" cy="108" r="9" fill="#d6d3d1"/>
        </svg>
        <ul><li>Remises longue durée</li><li>Emails de confirmation</li><li>Paiement en plusieurs fois</li></ul>
      </div>
      <div class="connexion-form">
      <h2>Bienvenue sur Rentify</h2>

      <div class="onglets">
        <button [class.actif]="mode() === 'connexion'" (click)="mode.set('connexion')">Connexion</button>
        <button [class.actif]="mode() === 'inscription'" (click)="mode.set('inscription')">Inscription</button>
      </div>

      @if (mode() === 'connexion') {
        <form (ngSubmit)="seConnecter()">
          <label>Email <input name="email" type="email" [(ngModel)]="email" required></label>
          <label>Mot de passe <input name="mdp" type="password" [(ngModel)]="motDePasse" required></label>
          <button type="submit" [disabled]="occupe()">Se connecter</button>
        </form>
      } @else {
        <form (ngSubmit)="sInscrire()">
          <label>Nom <input name="nom" [(ngModel)]="nom" required></label>
          <label>Prénom <input name="prenom" [(ngModel)]="prenom" required></label>
          <label>Email <input name="email2" type="email" [(ngModel)]="email" required></label>
          <label>Téléphone <input name="tel" [(ngModel)]="telephone"></label>
          <label>Mot de passe (6 caractères minimum)
            <input name="mdp2" type="password" [(ngModel)]="motDePasse" minlength="6" required></label>
          <button type="submit" [disabled]="occupe()">Créer mon compte</button>
        </form>
        <p class="astuce">Un email de bienvenue est envoyé après l'inscription.</p>
      }
      </div>
    </div>
  `,
})
export class ConnexionComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  private toast = inject(ToastService);

  mode = signal<'connexion' | 'inscription'>('connexion');
  occupe = signal(false);
  email = '';
  motDePasse = '';
  nom = '';
  prenom = '';
  telephone = '';

  async seConnecter(): Promise<void> {
    this.occupe.set(true);
    try {
      await this.auth.connexion(this.email, this.motDePasse);
      this.router.navigate(['/']);
    } catch (e) {
      this.toast.erreurHttp(e);
    } finally {
      this.occupe.set(false);
    }
  }

  async sInscrire(): Promise<void> {
    this.occupe.set(true);
    try {
      await this.auth.inscription(this.nom, this.prenom, this.email, this.telephone, this.motDePasse);
      this.toast.succes('Compte créé : un email de bienvenue a été envoyé. Vous pouvez vous connecter.');
      this.mode.set('connexion');
    } catch (e) {
      this.toast.erreurHttp(e);
    } finally {
      this.occupe.set(false);
    }
  }
}
