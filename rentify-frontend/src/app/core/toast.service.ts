import { Injectable, signal } from '@angular/core';

/** Petit message de retour affiché en haut de l'écran (succès ou erreur). */
@Injectable({ providedIn: 'root' })
export class ToastService {
  readonly message = signal<{ texte: string; erreur: boolean } | null>(null);
  private minuteur: ReturnType<typeof setTimeout> | undefined;

  succes(texte: string): void { this.afficher(texte, false); }
  erreur(texte: string): void { this.afficher(texte, true); }

  /** Transforme une erreur HTTP en message lisible (le backend renvoie { message: "..." }). */
  erreurHttp(e: any): void {
    if (e?.status === 0) {
      this.erreur('Gateway injoignable : vérifier que le Gateway (port 8080) est démarré.');
    } else if (e?.status === 403) {
      this.erreur('Action non autorisée pour votre rôle.');
    } else {
      this.erreur(e?.error?.message ?? `Erreur ${e?.status ?? ''}`);
    }
  }

  private afficher(texte: string, erreur: boolean): void {
    this.message.set({ texte, erreur });
    clearTimeout(this.minuteur);
    this.minuteur = setTimeout(() => this.message.set(null), 6000);
  }
}
