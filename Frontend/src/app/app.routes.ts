import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { ConnexionComponent } from './pages/connexion.component';
import { TableauBordComponent } from './pages/tableau-bord.component';
import { VehiculesComponent } from './pages/vehicules.component';
import { ReservationsComponent } from './pages/reservations.component';
import { ContratsComponent } from './pages/contrats.component';
import { FacturesComponent } from './pages/factures.component';
import { NotificationsComponent } from './pages/notifications.component';

/** Une route par microservice du parcours client. */
export const routes: Routes = [
  { path: 'connexion', component: ConnexionComponent },
  { path: '', component: TableauBordComponent, canActivate: [authGuard] },
  { path: 'vehicules', component: VehiculesComponent, canActivate: [authGuard] },
  { path: 'reservations', component: ReservationsComponent, canActivate: [authGuard] },
  { path: 'contrats', component: ContratsComponent, canActivate: [authGuard] },
  { path: 'factures', component: FacturesComponent, canActivate: [authGuard] },
  { path: 'notifications', component: NotificationsComponent, canActivate: [authGuard] },
  { path: '**', redirectTo: '' },
];
