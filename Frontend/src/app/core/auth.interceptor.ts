import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Ajoute le token JWT à chaque appel vers le Gateway et déconnecte si le token a expiré (401). */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token();
  // La connexion et l'inscription sont publiques : pas de token (un vieux token donnerait 401)
  const publique = req.url.endsWith('/auth/login') || req.url.endsWith('/inscription');
  const requete = token && !publique ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
  return next(requete).pipe(catchError((e: HttpErrorResponse) => {
    if (e.status === 401 && !publique) { auth.deconnexion(); }
    return throwError(() => e);
  }));
};
