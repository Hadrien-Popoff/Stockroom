import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Entrepot } from '../core/models';
import { StockService, messageErreur } from '../core/stock.service';

@Component({
  selector: 'app-produit-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="page-head">
      <div>
        <h1>{{ id ? 'Modifier le produit' : 'Nouveau produit' }}</h1>
        @if (id) { <p>La quantité en stock évolue uniquement via les mouvements.</p> }
      </div>
    </div>

    @if (erreur()) { <div class="alert alert-error" role="alert">{{ erreur() }}</div> }

    <form class="panel" [formGroup]="form" (ngSubmit)="enregistrer()">
      <div class="grid-form">
        <div>
          <label for="reference">Référence</label>
          <input id="reference" formControlName="reference">
          @if (invalide('reference')) { <div class="field-error">{{ erreurs()['reference'] || 'La référence est obligatoire.' }}</div> }
        </div>
        <div>
          <label for="nom">Nom</label>
          <input id="nom" formControlName="nom">
          @if (invalide('nom')) { <div class="field-error">{{ erreurs()['nom'] || 'Le nom est obligatoire.' }}</div> }
        </div>
        <div>
          <label for="categorie">Catégorie</label>
          <input id="categorie" formControlName="categorie">
        </div>
        <div>
          <label for="prix">Prix unitaire (€)</label>
          <input id="prix" type="number" step="0.01" min="0" formControlName="prix">
          @if (invalide('prix')) { <div class="field-error">Indiquez un prix positif.</div> }
        </div>
        <div>
          <label for="seuil">Seuil d'alerte</label>
          <input id="seuil" type="number" min="0" formControlName="seuilAlerte">
          <div class="hint">Alerte dès que la quantité de ce produit dans un entrepôt est inférieure ou égale à ce seuil.</div>
        </div>
        @if (!id) {
          <div>
            <label for="quantite">Quantité initiale</label>
            <input id="quantite" type="number" min="0" formControlName="quantite">
          </div>
          <div>
            <label for="entrepot">Entrepôt qui reçoit le stock initial</label>
            <select id="entrepot" formControlName="entrepotId">
              <option [ngValue]="null">— Aucun —</option>
              @for (e of entrepots(); track e.id) {
                <option [ngValue]="e.id">{{ e.code }} — {{ e.nom }}</option>
              }
            </select>
            @if (entrepots().length === 0) {
              <div class="field-error">Aucun entrepôt : <a routerLink="/entrepots/nouveau">créez-en un</a> pour y placer du stock.</div>
            }
          </div>
        }
        <div class="full">
          <label for="description">Description</label>
          <textarea id="description" rows="3" formControlName="description"></textarea>
        </div>
      </div>

      <div style="margin-top:1.25rem; display:flex; gap:.6rem">
        <button class="btn btn-primary" type="submit" [disabled]="envoi()">Enregistrer</button>
        <a class="btn" routerLink="/produits">Annuler</a>
      </div>
    </form>
  `,
  styles: [`.hint { color: var(--ink-soft); font-size: .85rem; margin-top: .2rem; }`],
})
export class ProduitFormComponent implements OnInit {
  private fb = inject(FormBuilder);
  private api = inject(StockService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  id: number | null = null;
  envoi = signal(false);
  erreur = signal('');
  erreurs = signal<Record<string, string>>({});
  entrepots = signal<Entrepot[]>([]);

  form = this.fb.nonNullable.group({
    reference: ['', Validators.required],
    nom: ['', Validators.required],
    categorie: [''],
    description: [''],
    prix: [0, [Validators.required, Validators.min(0)]],
    quantite: [0, [Validators.required, Validators.min(0)]],
    seuilAlerte: [5, [Validators.required, Validators.min(0)]],
    entrepotId: this.fb.control<number | null>(null),
  });

  ngOnInit(): void {
    const param = this.route.snapshot.paramMap.get('id');
    if (param) {
      this.id = Number(param);
      this.api.produit(this.id).subscribe({
        next: (p) => this.form.patchValue(p),
        error: (e) => this.erreur.set(messageErreur(e)),
      });
    } else {
      this.api.entrepots().subscribe({
        next: (e) => {
          this.entrepots.set(e);
          if (e.length === 1) this.form.patchValue({ entrepotId: e[0].id });
        },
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

    const { entrepotId, ...produit } = this.form.getRawValue();
    if (!this.id && produit.quantite > 0 && entrepotId == null) {
      this.erreur.set("Choisissez l'entrepôt qui reçoit le stock initial.");
      return;
    }

    this.envoi.set(true);
    this.erreur.set('');
    this.erreurs.set({});

    const requete = this.id
      ? this.api.modifier(this.id, produit)
      : this.api.creer(produit, entrepotId ?? undefined);
    requete.subscribe({
      next: () => this.router.navigate(['/produits']),
      error: (e) => {
        this.envoi.set(false);
        this.erreur.set(messageErreur(e));
        if (e instanceof HttpErrorResponse && e.error?.erreurs) this.erreurs.set(e.error.erreurs);
      },
    });
  }
}
