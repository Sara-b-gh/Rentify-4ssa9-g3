import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Categorie, Vehicule, VehiculeDisponible } from '../core/models';
import { ToastService } from '../core/toast.service';

/** Flotte : catalogue, recherche de véhicules disponibles (point d'excellence) et ajout. */
@Component({
  selector: 'app-vehicules',
  imports: [FormsModule],
  template: `
    <h1>Véhicules</h1>
    <p class="sous-titre">Catalogue et disponibilités.</p>

    <div class="carte">
      <h2>Rechercher les véhicules disponibles</h2>
      <form (ngSubmit)="rechercher()">
        <label>Du <input name="debut" type="date" [(ngModel)]="debut" required></label>
        <label>Au <input name="fin" type="date" [(ngModel)]="fin" required></label>
        <label>Catégorie
          <select name="cat" [(ngModel)]="categorieId">
            <option [ngValue]="null">Toutes</option>
            @for (c of categories(); track c.id) { <option [ngValue]="c.id">{{ c.nom }}</option> }
          </select>
        </label>
        <button type="submit">Rechercher</button>
      </form>
      @if (resultats() !== null) {
        @if (resultats()!.length === 0) { <p class="vide">Aucun véhicule disponible sur cette période.</p> }
        @else {
          <table>
            <thead><tr><th>Véhicule</th><th>Immatriculation</th><th>Catégorie</th><th>Prix / jour</th><th>Total ({{ resultats()![0].nombreJours }} j)</th></tr></thead>
            <tbody>
              @for (v of resultats(); track v.id) {
                <tr><td>{{ v.marque }} {{ v.modele }}</td><td>{{ v.immatriculation }}</td><td>{{ v.categorie }}</td>
                    <td>{{ v.prixJournalier }} TND</td><td><strong>{{ v.prixTotal }} TND</strong></td></tr>
              }
            </tbody>
          </table>
        }
      }
    </div>

    <div class="carte">
      <h2>Tout le parc ({{ vehicules().length }})</h2>
      @if (vehicules().length === 0) { <p class="vide">Aucun véhicule.</p> }
      @else {
        <table>
          <thead><tr><th>N°</th><th>Véhicule</th><th>Immatriculation</th><th>Kilométrage</th><th>Statut</th></tr></thead>
          <tbody>
            @for (v of vehicules(); track v.id) {
              <tr><td>{{ v.id }}</td><td>{{ v.marque }} {{ v.modele }}</td><td>{{ v.immatriculation }}</td>
                  <td>{{ v.kilometrage }} km</td>
                  <td><span class="badge" [class.ok]="v.statut === 'DISPONIBLE'" [class.attente]="v.statut === 'EN_MAINTENANCE'">{{ v.statut }}</span></td></tr>
            }
          </tbody>
        </table>
      }
    </div>

    <!-- Gestion du catalogue : administrateur uniquement -->
    @if (auth.estAdmin()) {
    <div class="grille">
      <div class="carte">
        <h2>Ajouter une catégorie</h2>
        <form (ngSubmit)="ajouterCategorie()">
          <label>Nom <input name="cnom" [(ngModel)]="cNom" required></label>
          <label>Tarif / jour (TND) <input name="ctarif" type="number" min="1" [(ngModel)]="cTarif" required></label>
          <button type="submit">Ajouter</button>
        </form>
      </div>
      <div class="carte">
        <h2>Ajouter un véhicule</h2>
        <form (ngSubmit)="ajouterVehicule()">
          <label>Catégorie
            <select name="vcat" [(ngModel)]="v.categorieId" required>
              @for (c of categories(); track c.id) { <option [ngValue]="c.id">{{ c.nom }}</option> }
            </select>
          </label>
          <label>Immatriculation <input name="vimm" [(ngModel)]="v.immatriculation" required></label>
          <label>Marque <input name="vmarque" [(ngModel)]="v.marque" required></label>
          <label>Modèle <input name="vmodele" [(ngModel)]="v.modele" required></label>
          <label>Kilométrage <input name="vkm" type="number" min="0" [(ngModel)]="v.kilometrage" required></label>
          <button type="submit">Ajouter</button>
        </form>
        <p class="astuce">Un email est envoyé à l'administrateur à chaque ajout.</p>
      </div>
    </div>
    }
  `,
})
export class VehiculesComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  auth = inject(AuthService);

  vehicules = signal<Vehicule[]>([]);
  categories = signal<Categorie[]>([]);
  resultats = signal<VehiculeDisponible[] | null>(null);

  debut = '';
  fin = '';
  categorieId: number | null = null;
  cNom = '';
  cTarif = 50;
  v: Omit<Vehicule, 'id'> = { categorieId: 0, immatriculation: '', kilometrage: 0, marque: '', modele: '', statut: 'DISPONIBLE' };

  ngOnInit(): void { this.charger(); }

  charger(): void {
    this.api.vehicules().subscribe({ next: (l) => this.vehicules.set(l), error: (e) => this.toast.erreurHttp(e) });
    this.api.categories().subscribe({
      next: (l) => { this.categories.set(l); if (!this.v.categorieId && l.length) { this.v.categorieId = l[0].id; } },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  rechercher(): void {
    this.api.vehiculesDisponibles(this.debut, this.fin, this.categorieId).subscribe({
      next: (l) => this.resultats.set(l),
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  ajouterCategorie(): void {
    this.api.creerCategorie(this.cNom, this.cTarif).subscribe({
      next: () => { this.toast.succes('Catégorie ajoutée'); this.cNom = ''; this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  ajouterVehicule(): void {
    this.api.creerVehicule(this.v).subscribe({
      next: () => { this.toast.succes('Véhicule ajouté : un email est envoyé à l\'administrateur'); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }
}
