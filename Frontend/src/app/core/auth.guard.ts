import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Les pages de l'application ne sont accessibles qu'après connexion. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.connecte() ? true : inject(Router).createUrlTree(['/connexion']);
};

/** Pages réservées au personnel (ADMIN ou AGENT) : un client est renvoyé à l'accueil. */
export const personnelGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.estPersonnel() ? true : inject(Router).createUrlTree(['/']);
};
