import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Intervention, InterventionSaisie, Utilisateur, Vehicule } from '../core/models';
import { ToastService } from '../core/toast.service';

/** Maintenance : planifier, modifier, terminer, annuler et supprimer les interventions. */
@Component({
  selector: 'app-maintenance',
  imports: [FormsModule],
  template: `
    <h1>Maintenance</h1>
    <p class="sous-titre">Interventions sur le parc. Un véhicule en intervention est indisponible à la location.</p>

    <div class="carte">
      <h2>{{ edition() ? 'Modifier l’intervention n° ' + edition() : 'Planifier une intervention' }}</h2>
      @if (techniciens().length === 0) { <p class="vide">Aucun technicien : créez d’abord un utilisateur avec le rôle AGENT.</p> }
      <form (ngSubmit)="enregistrer()">
        <label>Véhicule
          <select name="veh" [(ngModel)]="saisie.vehiculeId" required>
            @for (v of vehicules(); track v.id) { <option [ngValue]="v.id">{{ v.marque }} {{ v.modele }} ({{ v.immatriculation }})</option> }
          </select>
        </label>
        <label>Technicien
          <select name="tech" [(ngModel)]="saisie.technicienId" required>
            @for (t of techniciens(); track t.id) { <option [ngValue]="t.id">{{ t.prenom }} {{ t.nom }}</option> }
          </select>
        </label>
        <label>Type <input name="type" [(ngModel)]="saisie.type" placeholder="Vidange" required></label>
        <label>Du <input name="debut" type="date" [(ngModel)]="saisie.dateDebut" required></label>
        <label>Au <input name="fin" type="date" [(ngModel)]="saisie.dateFin" required></label>
        <button type="submit" [disabled]="!saisie.vehiculeId || !saisie.technicienId">
          {{ edition() ? 'Enregistrer' : 'Planifier' }}</button>
        @if (edition()) { <button type="button" class="secondaire" (click)="reinitialiser()">Abandonner</button> }
      </form>
    </div>

    <div class="carte">
      <h2>Interventions ({{ liste().length }})</h2>
      @if (liste().length === 0) { <p class="vide">Aucune intervention.</p> }
      @else {
        <table>
          <thead><tr><th>N°</th><th>Véhicule</th><th>Type</th><th>Période</th><th>Coût</th><th>Statut</th><th>Actions</th></tr></thead>
          <tbody>
            @for (i of liste(); track i.id) {
              <tr><td>{{ i.id }}</td><td>{{ nomVehicule(i.vehiculeId) }}</td><td>{{ i.type }}</td>
                <td>{{ i.dateDebut }} → {{ i.dateFin }}</td><td>{{ i.cout === null ? '-' : i.cout + ' TND' }}</td>
                <td><span class="badge" [class.ok]="i.statut === 'TERMINEE'" [class.ko]="i.statut === 'ANNULEE'"
                      [class.attente]="i.statut === 'PLANIFIEE'">{{ i.statut }}</span></td>
                <td>
                  @if (i.statut === 'PLANIFIEE') {
                    <input class="petit" type="number" min="0" placeholder="coût" #cout>
                    <button class="petit" [disabled]="cout.value === ''" (click)="terminer(i.id, +cout.value)">Terminer</button>
                    <button class="secondaire petit" (click)="modifier(i)">Modifier</button>
                    <button class="secondaire petit" (click)="annuler(i.id)">Annuler</button>
                  }
                  @if (auth.estAdmin()) { <button class="danger petit" (click)="supprimer(i.id)">Supprimer</button> }
                </td></tr>
            }
          </tbody>
        </table>
      }
    </div>
  `,
})
export class MaintenanceComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  auth = inject(AuthService);

  liste = signal<Intervention[]>([]);
  vehicules = signal<Vehicule[]>([]);
  techniciens = signal<Utilisateur[]>([]);
  edition = signal<number | null>(null);      // id en cours de modification
  saisie: InterventionSaisie = this.vide();

  ngOnInit(): void {
    this.api.vehicules().subscribe({ next: (l) => this.vehicules.set(l), error: (e) => this.toast.erreurHttp(e) });
    // Un technicien est un compte actif AGENT ou ADMIN
    this.api.utilisateurs().subscribe({
      next: (l) => this.techniciens.set(l.filter((u) => u.role !== 'CLIENT')),
      error: (e) => this.toast.erreurHttp(e),
    });
    this.charger();
  }

  charger(): void {
    this.api.listerInterventions().subscribe({ next: (l) => this.liste.set(l), error: (e) => this.toast.erreurHttp(e) });
  }

  nomVehicule(id: number): string {
    const v = this.vehicules().find((x) => x.id === id);
    return v ? `${v.marque} ${v.modele} (${v.immatriculation})` : `n° ${id}`;
  }

  enregistrer(): void {
    const id = this.edition();
    const appel = id ? this.api.modifierIntervention(id, this.saisie) : this.api.creerIntervention(this.saisie);
    appel.subscribe({
      next: () => { this.toast.succes(id ? 'Intervention modifiée' : 'Intervention planifiée'); this.reinitialiser(); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  modifier(i: Intervention): void {
    this.edition.set(i.id);
    this.saisie = { vehiculeId: i.vehiculeId, technicienId: i.technicienId, type: i.type, dateDebut: i.dateDebut, dateFin: i.dateFin };
  }

  reinitialiser(): void { this.edition.set(null); this.saisie = this.vide(); }

  terminer(id: number, cout: number): void {
    this.api.terminerIntervention(id, cout).subscribe({
      next: () => { this.toast.succes('Intervention terminée'); this.charger(); }, error: (e) => this.toast.erreurHttp(e),
    });
  }

  annuler(id: number): void {
    this.api.annulerIntervention(id).subscribe({
      next: () => { this.toast.succes('Intervention annulée'); this.charger(); }, error: (e) => this.toast.erreurHttp(e),
    });
  }

  supprimer(id: number): void {
    if (!window.confirm(`Supprimer l’intervention n° ${id} ?`)) { return; }
    this.api.supprimerIntervention(id).subscribe({
      next: () => { this.toast.succes('Intervention supprimée'); this.reinitialiser(); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  private vide(): InterventionSaisie {
    return { vehiculeId: 0, technicienId: 0, type: '', dateDebut: '', dateFin: '' };
  }
}
