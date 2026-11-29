import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { forkJoin } from 'rxjs';

interface Facture {
  id: number;
  clientId: number;
  contratId: number;
  dateEmission: string;
  montantTotal: number;
  statut: string;
}

interface Paiement {
  id: number;
  factureId: number;
  montant: number;
  mode: string;
}

interface Penalite {
  id: number;
  factureId: number;
  infractionId: number;
  montant?: number;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App implements OnInit {

  private http = inject(HttpClient);

  readonly API = 'http://localhost:8080/api';

  page = 'dashboard';
  loading = false;
  submitting = false;
  connected = false;
  success = '';
  error = '';

  factures: Facture[] = [];
  paiements: Paiement[] = [];
  penalites: Penalite[] = [];

  menu = [
    { id: 'dashboard', label: 'Tableau de bord', icon: 'grid' },
    { id: 'factures', label: 'Factures', icon: 'file-earmark-text' },
    { id: 'paiements', label: 'Paiements', icon: 'wallet2' },
    { id: 'penalites', label: 'Penalites', icon: 'exclamation-circle' }
  ];

  nouvelleFacture = { contratId: 1 };

  paiement = {
    factureId: 0,
    montant: 0,
    mode: 'CARTE'
  };

  penalite = {
    factureId: 0,
    infractionId: 1
  };

  ngOnInit(): void {
    this.charger();
  }

  changerPage(page: string): void {
    this.page = page;
    this.success = '';
    this.error = '';
  }

  charger(): void {
    this.loading = true;
    this.error = '';

    forkJoin({
      factures: this.http.get<Facture[]>(`${this.API}/factures`),
      paiements: this.http.get<Paiement[]>(`${this.API}/paiements`),
      penalites: this.http.get<Penalite[]>(`${this.API}/penalites`)
    }).subscribe({
      next: data => {
        this.factures = data.factures;
        this.paiements = data.paiements;
        this.penalites = data.penalites;
        this.connected = true;
        this.loading = false;

        const premiere = this.factures.find(f => f.statut === 'EMISE');

        if (premiere && !this.paiement.factureId) {
          this.paiement.factureId = premiere.id;
        }

        if (premiere && !this.penalite.factureId) {
          this.penalite.factureId = premiere.id;
        }
      },
      error: err => {
        this.connected = false;
        this.loading = false;
        this.afficherErreur(err);
      }
    });
  }

  get totalFacture(): number {
    return this.factures.reduce((s, f) => s + f.montantTotal, 0);
  }

  get totalPaye(): number {
    return this.paiements.reduce((s, p) => s + p.montant, 0);
  }

  get totalRestant(): number {
    return this.factures.reduce((s, f) => s + this.reste(f), 0);
  }

  get facturesPayees(): number {
    return this.factures.filter(f => f.statut === 'PAYEE').length;
  }

  get progression(): number {
    return this.totalFacture
      ? Math.min(100, this.totalPaye / this.totalFacture * 100)
      : 0;
  }

  get facturesOuvertes(): Facture[] {
    return this.factures.filter(f => f.statut === 'EMISE');
  }

  reste(facture: Facture): number {
    const paye = this.paiements
      .filter(p => p.factureId === facture.id)
      .reduce((s, p) => s + p.montant, 0);

    return Math.max(0, facture.montantTotal - paye);
  }

  montantRestantSelectionne(): number {
    const f = this.factures.find(
      item => item.id === Number(this.paiement.factureId)
    );
    return f ? this.reste(f) : 0;
  }

  preparerPaiement(facture: Facture): void {
    this.changerPage('paiements');
    this.paiement.factureId = facture.id;
    this.paiement.montant = this.reste(facture);
  }

  creerFacture(): void {
    this.envoyer('factures', this.nouvelleFacture,
      'Facture creee avec succes.');
  }

  effectuerPaiement(): void {
    if (!this.paiement.factureId || this.paiement.montant <= 0) {
      this.error = 'Selectionnez une facture et un montant valide.';
      return;
    }

    if (this.paiement.montant > this.montantRestantSelectionne() + 0.001) {
      this.error = 'Le montant depasse le reste a payer.';
      return;
    }

    this.envoyer('paiements', this.paiement,
      'Paiement enregistre. Consultez Mailpit pour la notification.');

  }

  ajouterPenalite(): void {
    this.envoyer('penalites', this.penalite,
      'Penalite enregistree avec succes.');
  }

  private envoyer(endpoint: string, body: object, message: string): void {
    this.error = '';
    this.success = '';
    this.submitting = true;

    this.http.post(`${this.API}/${endpoint}`, body).subscribe({
      next: () => {
        this.submitting = false;
        this.success = message;

        if (endpoint === 'paiements') {
          this.paiement.montant = 0;
        }

        this.charger();
      },
      error: err => {
        this.submitting = false;
        this.afficherErreur(err);
      }
    });
  }

  private afficherErreur(err: any): void {
    if (err.status === 0) {
      this.error = 'Gateway inaccessible. Verifiez le port 8080 et CORS.';
    } else {
      this.error = err.error?.message
        || `Erreur HTTP ${err.status}`;
    }
  }
}
