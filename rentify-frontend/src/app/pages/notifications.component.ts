import { Component, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Notification } from '../core/models';
import { ToastService } from '../core/toast.service';

/** Historique des emails envoyés par le service Notification, avec renvoi en cas d'échec. */
@Component({
  selector: 'app-notifications',
  template: `
    <h1>Historique des emails</h1>
    <p class="sous-titre">Messages envoyés par Rentify.</p>
    <div class="carte">
      <button class="secondaire" (click)="charger()">Actualiser</button>
      @if (liste().length === 0) { <p class="vide">Aucun email.</p> }
      @else {
        <table>
          <thead><tr><th>N°</th><th>Type</th><th>Destinataire</th><th>Sujet</th><th>Statut</th><th></th></tr></thead>
          <tbody>
            @for (n of liste(); track n.id) {
              <tr><td>{{ n.id }}</td><td>{{ n.type }}</td><td>{{ n.destinataire ?? '-' }}</td><td>{{ n.sujet }}</td>
                  <td><span class="badge" [class.ok]="n.statut === 'ENVOYEE'" [class.ko]="n.statut === 'ECHEC'">{{ n.statut }}</span></td>
                  <td>@if (n.statut === 'ECHEC' && auth.estPersonnel()) { <button class="petit" (click)="renvoyer(n.id)">Renvoyer</button> }</td></tr>
            }
          </tbody>
        </table>
      }
    </div>
  `,
})
export class NotificationsComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  auth = inject(AuthService);
  liste = signal<Notification[]>([]);

  ngOnInit(): void { this.charger(); }

  charger(): void {
    this.api.listerNotifications().subscribe({
      // Les plus récents d'abord
      next: (l) => this.liste.set([...l].sort((a, b) => b.id - a.id)),
      error: (e) => this.toast.erreurHttp(e),
    });
  }

  renvoyer(id: number): void {
    this.api.renvoyerNotification(id).subscribe({
      next: () => { this.toast.succes('Email renvoyé'); this.charger(); },
      error: (e) => this.toast.erreurHttp(e),
    });
  }
}
