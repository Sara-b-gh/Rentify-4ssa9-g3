import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Identification, Infraction, InfractionSaisie, Vehicule } from '../core/models';
import { ToastService } from '../core/toast.service';

/** Infractions : enregistrer, modifier, supprimer et identifier le conducteur. */
@Component({
  selector: 'app-infractions',
  imports: [FormsModule],
  template: `
    <h1>{{ auth.estPersonnel() ? 'Infractions' : 'Mes infractions' }}</h1>
    <p class="sous-titre">{{ auth.estPersonnel()
      ? 'Le conducteur est retrouvé grâce au contrat actif à la date de l’infraction.'
      : 'Les infractions relevées pendant vos locations.' }}</p>

    <!-- Formulaire : personnel uniquement -->
    @if (auth.estPersonnel()) {
    <div class="carte">
      <h2>{{ edition() ? 'Modifier l’infraction n° ' + edition() : 'Enregistrer une infraction' }}</h2>
      <form (ngSubmit)="enregistrer()">
        <label>Véhicule
          <select name="imm" [(ngModel)]="saisie.immatriculation" required>
            @for (v of vehicules(); track v.id) { <option [ngValue]="v.immatriculation">{{ v.immatriculation }} ({{ v.marque }} {{ v.modele }})</option> }
          </select>
        </label>
        <label>Date et heure <input name="dh" type="datetime-local" [(ngModel)]="saisie.dateHeure" required></label>
        <label>Lieu <input name="lieu" [(ngModel)]="saisie.lieu" required></label>
        <label>Montant (TND) <input name="montant" type="number" min="1" [(ngModel)]="saisie.montant" required></label>
        <button type="submit" [disabled]="!saisie.immatriculation">{{ edition() ? 'Enregistrer' : 'Ajouter' }}</button>
        @if (edition()) { <button type="button" class="secondaire" (click)="reinitialiser()">Abandonner</button> }
      </form>
    </div>
    }

    <div class="carte">
      <h2>Infractions ({{ liste().length }})</h2>
      @if (liste().length === 0) { <p class="vide">Aucune infraction.</p> }
      @else {
        <table>
          <thead><tr><th>N°</th><th>Véhicule</th><th>Date</th><th>Lieu</th><th>Montant</th><th>Statut</th>@if (auth.estPersonnel()) { <th>Actions</th> }</tr></thead>
          <tbody>
            @for (i of liste(); track i.id) {
              <tr><td>{{ i.id }}</td><td>{{ i.immatriculation }}</td><td>{{ i.dateHeure.replace('T', ' ') }}</td>
                <td>{{ i.lieu }}</td><td>{{ i.montant }} TND</td>
                <td><span class="badge" [class.ok]="i.statut === 'IDENTIFIEE'" [class.attente]="i.statut === 'NOUVELLE'">{{ i.statut }}</span>
                  @if (identification(i.id); as x) { <div class="libelle">client n° {{ x.conducteurId }}, contrat n° {{ x.contratId }}</div> }
                </td>
                @if (auth.estPersonnel()) { <td>
                  @if (i.statut === 'NOUVELLE') {
                    <button class="petit" (click)="identifier(i.id)">Identifier</button>
                    <button class="secondaire petit" (click)="modifier(i)">Modifier</button>
                  }
                  @if (auth.estAdmin()) { <button class="danger petit" (click)="supprimer(i.id)">Supprimer</button> }
                </td> }</tr>
            }
          </tbody>
        </table>
      }
    </div>
  `,
})
export class InfractionsComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  auth = inject(AuthService);

  liste = signal<Infraction[]>([]);
  identifications = signal<Identification[]>([]);
  vehicules = signal<Vehicule[]>([]);
  edition = signal<number | null>(null);      // id en cours de modification
  saisie: InfractionSaisie = this.vide();

  ngOnInit(): void {
    this.api.vehicules().subscribe({ next: (l) => this.vehicules.set(l), error: (e) => this.toast.erreurHttp(e) });
    this.charger();
  }

  charger(): void {
    this.api.listerInfractions().subscribe({ next: (l) => this.liste.set(l), error: (e) => this.toast.erreurHttp(e) });
    if (!this.auth.estPersonnel()) { return; }   // identifications : réservées au personnel
    this.api.listerIdentifications().subscribe({ next: (l) => this.identifications.set(l), error: (e) => this.toast.erreurHttp(e) });
  }

  identification(infractionId: number): Identification | undefined {
    return this.identifications().find((x) => x.infractionId === infractionId);
  }

  enregistrer(): void {
    const id = this.edition();
    const appel = id ? this.api.modifierInfraction(id, this.saisie) : this.api.creerInfraction(this.saisie);
    appel.subscribe({
      next: () => { this.toast.succes(id ? 'Infraction modifiée' : 'Infraction enregistrée'); this.reinitialiser(); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  modifier(i: Infraction): void {
    this.edition.set(i.id);
    this.saisie = { immatriculation: i.immatriculation, dateHeure: i.dateHeure, lieu: i.lieu, montant: i.montant };
  }

  reinitialiser(): void { this.edition.set(null); this.saisie = this.vide(); }

  identifier(id: number): void {
    this.api.identifierConducteur(id).subscribe({
      next: () => { this.toast.succes('Conducteur identifié : un email lui est envoyé'); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  supprimer(id: number): void {
    if (!window.confirm(`Supprimer l’infraction n° ${id} ?`)) { return; }
    this.api.supprimerInfraction(id).subscribe({
      next: () => { this.toast.succes('Infraction supprimée'); this.reinitialiser(); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  private vide(): InfractionSaisie {
    return { immatriculation: '', dateHeure: '', lieu: '', montant: 0 };
  }
}
