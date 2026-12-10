import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Ajoute le jeton à chaque requête et renvoie vers l'écran de connexion si le serveur répond 401. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const estLogin = req.url.endsWith('/api/auth/login');
  const token = auth.token();

  const requete = token && !estLogin
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(requete).pipe(
    catchError((e: HttpErrorResponse) => {
      if (e.status === 401 && !estLogin) auth.deconnecter();
      return throwError(() => e);
    }),
  );
};
