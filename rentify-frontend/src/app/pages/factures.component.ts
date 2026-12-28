import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Contrat, Facture, Paiement, Reste, ResumeFinancier } from '../core/models';
import { ToastService } from '../core/toast.service';

/** Facturation : facture d'un contrat clôturé, reste à payer, paiements (un email de facture par paiement). */
@Component({
  selector: 'app-factures',
  imports: [FormsModule],
  template: `
    <h1>Factures et paiements</h1>
    <p class="sous-titre">Factures et règlements.</p>

    <!-- Point d'excellence : résumé financier, personnel uniquement -->
    @if (resume(); as s) {
      <div class="grille">
        <div class="carte"><div class="chiffre">{{ s.totalFacture }}</div><div class="libelle">TND facturés ({{ s.nombreFactures }} factures)</div></div>
        <div class="carte"><div class="chiffre">{{ s.totalEncaisse }}</div><div class="libelle">TND encaissés</div></div>
        <div class="carte"><div class="chiffre">{{ s.totalImpaye }}</div><div class="libelle">TND impayés ({{ s.facturesImpayees }} factures)</div></div>
      </div>
    }

    @if (auth.estPersonnel()) {
    <div class="carte">
      <h2>Nouvelle facture</h2>
      @if (clotures().length === 0) { <p class="vide">Aucun contrat clôturé sans facture.</p> }
      @else {
        <form (ngSubmit)="creer()">
          <label>Contrat clôturé
            <select name="ctr" [(ngModel)]="contratId" required>
              @for (c of clotures(); track c.id) { <option [ngValue]="c.id">Contrat n° {{ c.id }}</option> }
            </select>
          </label>
          <button type="submit">Générer la facture</button>
        </form>
      }
    </div>
    }

    <div class="carte">
      <h2>Factures ({{ factures().length }})</h2>
      @if (factures().length === 0) { <p class="vide">Aucune facture.</p> }
      @else {
        <table>
          <thead><tr><th>N°</th><th>Contrat</th><th>Total</th><th>Statut</th><th></th></tr></thead>
          <tbody>
            @for (f of factures(); track f.id) {
              <tr><td>{{ f.id }}</td><td>{{ f.contratId }}</td><td>{{ f.montantTotal }} TND</td>
                  <td><span class="badge" [class.ok]="f.statut === 'PAYEE'" [class.attente]="f.statut !== 'PAYEE'">{{ f.statut }}</span></td>
                  <td><button class="secondaire petit" (click)="ouvrir(f)">Paiements</button></td></tr>
            }
          </tbody>
        </table>
      }
    </div>

    @if (selection(); as f) {
      <div class="carte">
        <h2>Facture n° {{ f.id }}</h2>
        @if (reste(); as r) {
          <p>Total {{ r.montantTotal }} TND · payé {{ r.totalPaye }} TND · <strong>reste {{ r.reste }} TND</strong></p>
        }
        @if (reste() && reste()!.reste > 0) {
          <form (ngSubmit)="payer()">
            <label>Montant (TND) <input name="mt" type="number" min="0.01" step="0.01" [(ngModel)]="montant" required></label>
            <label>Mode
              <select name="mode" [(ngModel)]="mode">
                <option>CARTE</option><option>ESPECES</option><option>VIREMENT</option>
              </select>
            </label>
            <button type="submit">Payer</button>
          </form>
          <p class="astuce">Chaque paiement envoie un email avec la facture.</p>
        }
        @if (paiements().length) {
          <table>
            <thead><tr><th>N°</th><th>Montant</th><th>Mode</th><th>Date</th></tr></thead>
            <tbody>@for (p of paiements(); track p.id) {
              <tr><td>{{ p.id }}</td><td>{{ p.montant }} TND</td><td>{{ p.mode }}</td><td>{{ p.datePaiement }}</td></tr> }</tbody>
          </table>
        }
      </div>
    }
  `,
})
export class FacturesComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  auth = inject(AuthService);

  factures = signal<Facture[]>([]);
  clotures = signal<Contrat[]>([]);
  selection = signal<Facture | null>(null);
  reste = signal<Reste | null>(null);
  resume = signal<ResumeFinancier | null>(null);
  paiements = signal<Paiement[]>([]);
  contratId: number | null = null;
  montant = 0;
  mode = 'CARTE';

  ngOnInit(): void { this.charger(); }

  charger(): void {
    // Rechargé après chaque facture ou paiement
    if (this.auth.estPersonnel()) {
      this.api.resumeFinancier().subscribe({ next: (s) => this.resume.set(s), error: () => this.resume.set(null) });
    }
    this.api.listerFactures().subscribe({
      next: (fs) => {
        this.factures.set(fs);
        // Contrats clôturés qui n'ont pas encore de facture
        this.api.listerContrats().subscribe({
          next: (cs) => {
            const factures = new Set(fs.map((f) => f.contratId));
            const libres = cs.filter((c) => c.statut === 'CLOTURE' && !factures.has(c.id));
            this.clotures.set(libres);
            this.contratId = libres.length ? libres[0].id : null;
          },
        });
      },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  creer(): void {
    if (!this.contratId) { return; }
    this.api.creerFacture(this.contratId).subscribe({
      next: (f) => { this.toast.succes(`Facture n° ${f.id} générée`); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  ouvrir(f: Facture): void {
    this.selection.set(f);
    this.api.reste(f.id).subscribe({
      next: (r) => { this.reste.set(r); this.montant = r.reste; },
      error: (e) => this.toast.erreurHttp(e),
    });
    this.api.paiementsDeFacture(f.id).subscribe({ next: (p) => this.paiements.set(p) });
  }

  payer(): void {
    const f = this.selection();
    if (!f) { return; }
    this.api.payer(f.id, this.montant, this.mode).subscribe({
      next: () => { this.toast.succes('Paiement enregistré : la facture est envoyée par email'); this.charger(); this.ouvrir(f); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }
}
