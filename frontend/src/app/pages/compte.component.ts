import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../core/auth.service';
import { messageErreur } from '../core/stock.service';

@Component({
  selector: 'app-compte',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="page-head">
      <div>
        <h1>Mon compte</h1>
        @if (auth.utilisateur(); as u) {
          <p>
            {{ u.pseudo }} · {{ u.role === 'RESPONSABLE' ? 'Responsable' : 'Magasinier' }}@if (u.entrepotNom) { · {{ u.entrepotNom }} }
          </p>
        }
      </div>
    </div>

    @if (erreur()) { <div class="alert alert-error" role="alert">{{ erreur() }}</div> }
    @if (succes()) { <div class="alert alert-ok" role="status">{{ succes() }}</div> }

    <form class="panel formulaire" [formGroup]="form" (ngSubmit)="changer()">
      <h2 style="margin-bottom:1rem">Changer mon mot de passe</h2>
      <div class="champ">
        <label for="actuel">Mot de passe actuel</label>
        <input id="actuel" type="password" formControlName="actuel" autocomplete="current-password">
      </div>
      <div class="champ">
        <label for="nouveau">Nouveau mot de passe</label>
        <input id="nouveau" type="password" formControlName="nouveau" autocomplete="new-password">
        @if (form.controls.nouveau.touched && form.controls.nouveau.invalid) {
          <div class="field-error">6 caractères minimum.</div>
        }
      </div>
      <div class="champ">
        <label for="confirmation">Confirmer le nouveau mot de passe</label>
        <input id="confirmation" type="password" formControlName="confirmation" autocomplete="new-password">
        @if (confirmationDifferente()) { <div class="field-error">Les deux mots de passe ne correspondent pas.</div> }
      </div>
      <button class="btn btn-primary" type="submit" [disabled]="!peutEnvoyer() || envoi()">Changer le mot de passe</button>
    </form>
  `,
  styles: [`
    .formulaire { max-width: 460px; }
    .champ { margin-bottom: 1rem; }
  `],
})
export class CompteComponent {
  private fb = inject(FormBuilder);
  auth = inject(AuthService);

  erreur = signal('');
  succes = signal('');
  envoi = signal(false);

  form = this.fb.nonNullable.group({
    actuel: ['', Validators.required],
    nouveau: ['', [Validators.required, Validators.minLength(6)]],
    confirmation: ['', Validators.required],
  });

  confirmationDifferente(): boolean {
    const v = this.form.getRawValue();
    return v.confirmation !== '' && v.nouveau !== v.confirmation;
  }

  peutEnvoyer(): boolean {
    return this.form.valid && !this.confirmationDifferente();
  }

  changer(): void {
    if (!this.peutEnvoyer()) return;
    const v = this.form.getRawValue();
    this.envoi.set(true);
    this.erreur.set('');
    this.succes.set('');

    this.auth.changerMotDePasse(v.actuel, v.nouveau).subscribe({
      next: () => {
        this.envoi.set(false);
        this.succes.set('Mot de passe modifié. Vos autres sessions ouvertes ont été fermées.');
        this.form.reset();
      },
      error: (e) => {
        this.envoi.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }
}
