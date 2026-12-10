import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Page réservée aux utilisateurs connectés. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.utilisateur() ? true : router.createUrlTree(['/login']);
};

/** Page réservée aux responsables (le serveur applique de toute façon les mêmes règles). */
export const responsableGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.estResponsable() ? true : router.createUrlTree(['/']);
};
