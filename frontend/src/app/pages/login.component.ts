import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { messageErreur } from '../core/stock.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="carte">
      <div class="marque">Stock<span>room</span></div>
      <form class="panel" [formGroup]="form" (ngSubmit)="connexion()">
        <h1>Connexion</h1>

        @if (erreur()) { <div class="alert alert-error" role="alert">{{ erreur() }}</div> }

        <div class="champ">
          <label for="pseudo">Pseudo</label>
          <input id="pseudo" formControlName="pseudo" autocomplete="username">
        </div>
        <div class="champ">
          <label for="mdp">Mot de passe</label>
          <input id="mdp" type="password" formControlName="motDePasse" autocomplete="current-password">
        </div>
        <button class="btn btn-primary" type="submit" [disabled]="form.invalid || envoi()">Se connecter</button>
      </form>
    </div>
  `,
  styles: [`
    .carte { max-width: 380px; margin: 12vh auto 0; }
    .marque { font-family: var(--font-title); font-weight: 700; font-size: 2.2rem; margin-bottom: 1rem; }
    .marque span { color: #b88a00; }
    h1 { margin-bottom: 1.25rem; }
    .champ { margin-bottom: 1rem; }
    button { width: 100%; justify-content: center; }
  `],
})
export class LoginComponent {
  private fb = inject(FormBuilder);
  private auth = inject(AuthService);
  private router = inject(Router);

  erreur = signal('');
  envoi = signal(false);

  form = this.fb.nonNullable.group({
    pseudo: ['', Validators.required],
    motDePasse: ['', Validators.required],
  });

  constructor() {
    if (this.auth.utilisateur()) this.router.navigate(['/']);
  }

  connexion(): void {
    if (this.form.invalid) return;
    const { pseudo, motDePasse } = this.form.getRawValue();
    this.envoi.set(true);
    this.erreur.set('');
    this.auth.login(pseudo.trim(), motDePasse).subscribe({
      next: () => this.router.navigate(['/']),
      error: (e) => {
        this.envoi.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }
}
