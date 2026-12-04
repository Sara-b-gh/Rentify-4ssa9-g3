import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { API_URL } from './api.config';
import { Utilisateur } from './models';

/** Connexion : le service Utilisateurs échange email + mot de passe contre un token Keycloak (JWT). */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);
  private base = `${API_URL}/utilisateurs/api`;

  /** Le token reste dans sessionStorage : il disparaît à la fermeture de l'onglet. */
  readonly token = signal<string | null>(sessionStorage.getItem('rentify.token'));
  readonly utilisateur = signal<Utilisateur | null>(this.lireUtilisateur());
  readonly connecte = computed(() => this.token() !== null);

  async connexion(email: string, motDePasse: string): Promise<void> {
    const r = await firstValueFrom(
      this.http.post<{ access_token: string }>(`${this.base}/auth/login`, { email, motDePasse }));
    sessionStorage.setItem('rentify.token', r.access_token);
    this.token.set(r.access_token);
    // Profil de l'utilisateur connecté (son id sert de clientId pour les réservations)
    const moi = await firstValueFrom(this.http.get<Utilisateur>(`${this.base}/utilisateurs/moi`));
    sessionStorage.setItem('rentify.utilisateur', JSON.stringify(moi));
    this.utilisateur.set(moi);
  }

  inscription(nom: string, prenom: string, email: string, telephone: string, motDePasse: string) {
    return firstValueFrom(this.http.post<Utilisateur>(`${this.base}/utilisateurs/inscription`,
      { nom, prenom, email, telephone, motDePasse }));
  }

  deconnexion(): void {
    sessionStorage.removeItem('rentify.token');
    sessionStorage.removeItem('rentify.utilisateur');
    this.token.set(null);
    this.utilisateur.set(null);
    this.router.navigate(['/connexion']);
  }

  private lireUtilisateur(): Utilisateur | null {
    const brut = sessionStorage.getItem('rentify.utilisateur');
    return brut ? (JSON.parse(brut) as Utilisateur) : null;
  }
}
