import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Entrepot } from '../core/models';
import { StockService, messageErreur } from '../core/stock.service';

@Component({
  selector: 'app-entrepot-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="page-head">
      <h1>{{ id ? "Modifier l'entrepôt" : 'Nouvel entrepôt' }}</h1>
    </div>

    @if (erreur()) { <div class="alert alert-error" role="alert">{{ erreur() }}</div> }

    <form class="panel" [formGroup]="form" (ngSubmit)="enregistrer()">
      <div class="grid-form">
        <div>
          <label for="code">Code</label>
          <input id="code" formControlName="code" placeholder="LYO">
          @if (invalide('code')) { <div class="field-error">{{ erreurs()['code'] || 'Le code est obligatoire.' }}</div> }
        </div>
        <div>
          <label for="nom">Nom</label>
          <input id="nom" formControlName="nom" placeholder="Entrepôt de Lyon">
          @if (invalide('nom')) { <div class="field-error">{{ erreurs()['nom'] || 'Le nom est obligatoire.' }}</div> }
        </div>
        <div>
          <label for="ville">Ville</label>
          <input id="ville" formControlName="ville">
        </div>
        <div>
          <label for="adresse">Adresse</label>
          <input id="adresse" formControlName="adresse">
        </div>
      </div>

      <div style="margin-top:1.25rem; display:flex; gap:.6rem">
        <button class="btn btn-primary" type="submit" [disabled]="envoi()">Enregistrer</button>
        <a class="btn" routerLink="/entrepots">Annuler</a>
      </div>
    </form>
  `,
})
export class EntrepotFormComponent implements OnInit {
  private fb = inject(FormBuilder);
  private api = inject(StockService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  id: number | null = null;
  envoi = signal(false);
  erreur = signal('');
  erreurs = signal<Record<string, string>>({});

  form = this.fb.nonNullable.group({
    code: ['', Validators.required],
    nom: ['', Validators.required],
    ville: [''],
    adresse: [''],
  });

  ngOnInit(): void {
    const param = this.route.snapshot.paramMap.get('id');
    if (param) {
      this.id = Number(param);
      this.api.entrepot(this.id).subscribe({
        next: (e) => this.form.patchValue(e),
        error: (e) => this.erreur.set(messageErreur(e)),
      });
    }
  }

  invalide(champ: keyof typeof this.form.controls): boolean {
    const c = this.form.controls[champ];
    return (c.invalid && (c.touched || c.dirty)) || !!this.erreurs()[champ];
  }

  enregistrer(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    this.envoi.set(true);
    this.erreur.set('');
    this.erreurs.set({});

    const valeur: Entrepot = this.form.getRawValue();
    const requete = this.id ? this.api.modifierEntrepot(this.id, valeur) : this.api.creerEntrepot(valeur);
    requete.subscribe({
      next: () => this.router.navigate(['/entrepots']),
      error: (e) => {
        this.envoi.set(false);
        this.erreur.set(messageErreur(e));
        if (e instanceof HttpErrorResponse && e.error?.erreurs) this.erreurs.set(e.error.erreurs);
      },
    });
  }
}
