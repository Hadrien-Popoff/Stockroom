import { Component, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="shell" [class.sans-menu]="!auth.utilisateur()">
      @if (auth.utilisateur(); as u) {
        <aside class="side">
          <div class="brand">Stock<span>room</span></div>
          <nav aria-label="Navigation principale">
            <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">Tableau de bord</a>
            <a routerLink="/produits" routerLinkActive="active">Produits</a>
            <a routerLink="/entrepots" routerLinkActive="active">Entrepôts</a>
            <a routerLink="/mouvements" routerLinkActive="active">Mouvements</a>
            @if (auth.estResponsable()) {
              <a routerLink="/utilisateurs" routerLinkActive="active">Utilisateurs</a>
            }
          </nav>
          <div class="compte">
            <strong>{{ u.pseudo }}</strong>
            <span>
              {{ u.role === 'RESPONSABLE' ? 'Responsable' : 'Magasinier' }}@if (u.entrepotNom) { · {{ u.entrepotNom }} }
            </span>
            <a routerLink="/compte" class="lien-compte">Mon compte</a>
            <button type="button" class="btn-deco" (click)="auth.deconnecter()">Se déconnecter</button>
          </div>
        </aside>
      }
      <main class="main"><router-outlet /></main>
    </div>
  `,
  styles: [`
    .shell { display: grid; grid-template-columns: 220px 1fr; min-height: 100vh; }
    .shell.sans-menu { grid-template-columns: 1fr; }
    .side { background: var(--sidebar); color: #fff; padding: 1.5rem 0 0; display: flex; flex-direction: column; }
    .brand { font-family: var(--font-title); font-weight: 700; font-size: 1.7rem; padding: 0 1.5rem 1.5rem; }
    .brand span { color: var(--signal); }
    nav a {
      display: block; padding: .7rem 1.5rem; color: #c5ced8; text-decoration: none; font-weight: 500;
      border-left: 4px solid transparent;
    }
    nav a:hover { color: #fff; background: rgba(255,255,255,.06); }
    nav a.active { color: #fff; border-left-color: var(--signal); background: rgba(255,255,255,.08); }
    .compte {
      margin-top: auto; padding: 1rem 1.5rem; border-top: 1px solid rgba(255,255,255,.14);
      display: flex; flex-direction: column; gap: .15rem; font-size: .85rem; color: #c5ced8;
    }
    .compte strong { color: #fff; font-size: .95rem; }
    .lien-compte { color: #c5ced8; text-decoration: underline; margin-top: .35rem; width: fit-content; }
    .lien-compte:hover { color: #fff; }
    .btn-deco {
      margin-top: .6rem; font: inherit; font-weight: 600; cursor: pointer; align-self: flex-start;
      padding: .3rem .8rem; border-radius: var(--radius);
      color: #fff; background: transparent; border: 1px solid rgba(255,255,255,.4);
    }
    .btn-deco:hover { background: rgba(255,255,255,.1); }
    .main { padding: 2rem clamp(1rem, 3vw, 2.5rem); max-width: 1200px; width: 100%; }
    .sans-menu .main { margin: 0 auto; }
    @media (max-width: 720px) {
      .shell { grid-template-columns: 1fr; }
      .side { padding: .75rem 0 0; }
      .brand { padding-bottom: .5rem; }
      nav { display: flex; overflow-x: auto; }
      nav a { border-left: 0; border-bottom: 4px solid transparent; white-space: nowrap; }
      nav a.active { border-bottom-color: var(--signal); }
      .compte { margin-top: 0; }
    }
  `],
})
export class AppComponent {
  auth = inject(AuthService);

  constructor() {
    // Si un responsable a modifié le rôle ou l'entrepôt de l'utilisateur connecté, le menu suit à la navigation suivante.
    inject(Router).events
      .pipe(filter((e) => e instanceof NavigationEnd), takeUntilDestroyed())
      .subscribe(() => this.auth.rafraichir());
  }
}
