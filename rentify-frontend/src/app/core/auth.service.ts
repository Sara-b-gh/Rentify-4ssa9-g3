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

  /** Rôles lus dans le token Keycloak (la vraie protection reste au Gateway). */
  private readonly roles = computed<string[]>(() => this.lireToken()?.realm_access?.roles ?? []);
  readonly estAdmin = computed(() => this.roles().includes('ADMIN'));
  readonly estPersonnel = computed(() => this.estAdmin() || this.roles().includes('AGENT'));

  async connexion(email: string, motDePasse: string): Promise<void> {
    const r = await firstValueFrom(
      this.http.post<{ access_token: string }>(`${this.base}/auth/login`, { email, motDePasse }));
    sessionStorage.setItem('rentify.token', r.access_token);
    this.token.set(r.access_token);
    // Profil de l'utilisateur connecté (son id sert de clientId pour les réservations)
    let moi: Utilisateur;
    try {
      moi = await firstValueFrom(this.http.get<Utilisateur>(`${this.base}/utilisateurs/moi`));
    } catch (e) {
      // L'administrateur importé avec le realm Keycloak n'a pas de profil en base : on lit son token
      if (!this.estPersonnel()) { this.deconnexion(); throw e; }
      const t = this.lireToken();
      moi = { id: 0, nom: t?.family_name ?? '', prenom: t?.given_name ?? 'Administrateur', email, role: 'ADMIN' };
    }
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

  /** Décode la partie "données" du JWT (base64url, UTF-8). */
  private lireToken(): any {
    const jeton = this.token();
    if (!jeton) { return null; }
    try {
      const b64 = jeton.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      const octets = Uint8Array.from(atob(b64), (c) => c.charCodeAt(0));
      return JSON.parse(new TextDecoder().decode(octets));
    } catch {
      return null;
    }
  }

  private lireUtilisateur(): Utilisateur | null {
    const brut = sessionStorage.getItem('rentify.utilisateur');
    return brut ? (JSON.parse(brut) as Utilisateur) : null;
  }
}
