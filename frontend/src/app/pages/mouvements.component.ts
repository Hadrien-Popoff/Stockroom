import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { Entrepot, Mouvement, Produit, StockEntrepot, TypeMouvement } from '../core/models';
import { AuthService } from '../core/auth.service';
import { StockService, messageErreur } from '../core/stock.service';

type TypeSaisie = TypeMouvement | 'TRANSFERT';

@Component({
  selector: 'app-mouvements',
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule],
  template: `
    <div class="page-head">
      <div>
        <h1>Mouvements de stock</h1>
        <p>Entrées, sorties et transferts entre entrepôts, du plus récent au plus ancien.</p>
      </div>
    </div>

    @if (erreur()) { <div class="alert alert-error" role="alert">{{ erreur() }}</div> }
    @if (succes()) { <div class="alert alert-ok" role="status">{{ succes() }}</div> }

    <form class="panel" [formGroup]="form" (ngSubmit)="enregistrer()">
      <h2 style="margin-bottom:1rem">Nouveau mouvement</h2>
      <div class="grid-form">
        <div>
          <label for="type">Type</label>
          <select id="type" formControlName="type">
            <option value="ENTREE">Entrée (réception)</option>
            <option value="SORTIE">Sortie (expédition)</option>
            @if (auth.estResponsable()) {
              <option value="TRANSFERT">Transfert entre entrepôts</option>
            }
          </select>
        </div>
        <div>
          <label for="produit">Produit</label>
          <select id="produit" formControlName="produitId">
            <option [ngValue]="null" disabled>Choisir un produit</option>
            @for (p of produits(); track p.id) {
              <option [ngValue]="p.id">{{ p.reference }} — {{ p.nom }} ({{ p.quantite }} au total)</option>
            }
          </select>
        </div>
        <div>
          <label for="entrepot">{{ estTransfert ? 'Entrepôt source' : 'Entrepôt' }}</label>
          <select id="entrepot" formControlName="entrepotId">
            <option [ngValue]="null" disabled>Choisir un entrepôt</option>
            @for (e of entrepotsAutorises(); track e.id) {
              <option [ngValue]="e.id">{{ e.code }} — {{ e.nom }}</option>
            }
          </select>
          @if (stockDisponible() !== null) {
            <div class="hint">En stock dans cet entrepôt : <strong>{{ stockDisponible() }}</strong></div>
          }
        </div>
        @if (estTransfert) {
          <div>
            <label for="destination">Entrepôt de destination</label>
            <select id="destination" formControlName="entrepotDestinationId">
              <option [ngValue]="null" disabled>Choisir un entrepôt</option>
              @for (e of entrepots(); track e.id) {
                <option [ngValue]="e.id">{{ e.code }} — {{ e.nom }}</option>
              }
            </select>
            @if (memeEntrepot()) { <div class="field-error">La destination doit différer de la source.</div> }
          </div>
        }
        <div>
          <label for="quantite">Quantité</label>
          <input id="quantite" type="number" min="1" formControlName="quantite">
        </div>
        <div>
          <label for="commentaire">Commentaire</label>
          <input id="commentaire" formControlName="commentaire" placeholder="N° de commande, motif…">
        </div>
      </div>
      @if (entrepots().length === 0) {
        <div class="alert alert-error" style="margin-top:1rem">Aucun entrepôt n'existe encore : créez-en un dans la page Entrepôts.</div>
      }
      <div style="margin-top:1.25rem">
        <button class="btn btn-primary" type="submit" [disabled]="!peutEnvoyer() || envoi()">Enregistrer le mouvement</button>
      </div>
    </form>

    <section class="panel" style="margin-top:1.5rem">
      <div class="table-wrap">
        @if (mouvements().length === 0) {
          <p class="empty">Aucun mouvement pour l'instant. Enregistrez une première entrée ou sortie ci-dessus.</p>
        } @else {
          <table>
            <thead>
              <tr><th>Date</th><th>Produit</th><th>Entrepôt</th><th>Type</th><th class="num">Quantité</th><th>Commentaire</th></tr>
            </thead>
            <tbody>
              @for (m of mouvements(); track m.id) {
                <tr>
                  <td>{{ m.date | date: 'dd/MM/yyyy HH:mm' }}</td>
                  <td>{{ m.produit.nom }}</td>
                  <td>{{ m.entrepot?.nom ?? '—' }}</td>
                  <td><span class="tag" [class.tag-in]="m.type === 'ENTREE'" [class.tag-out]="m.type === 'SORTIE'">{{ m.type === 'ENTREE' ? 'Entrée' : 'Sortie' }}</span></td>
                  <td class="num">{{ m.type === 'ENTREE' ? '+' : '−' }}{{ m.quantite }}</td>
                  <td>{{ m.commentaire }}</td>
                </tr>
              }
            </tbody>
          </table>
        }
      </div>
    </section>
  `,
  styles: [`.hint { color: var(--ink-soft); font-size: .85rem; margin-top: .2rem; }`],
})
export class MouvementsComponent implements OnInit {
  private fb = inject(FormBuilder);
  private api = inject(StockService);
  private route = inject(ActivatedRoute);
  auth = inject(AuthService);

  produits = signal<Produit[]>([]);
  entrepots = signal<Entrepot[]>([]);

  /** Entrepôts sur lesquels l'utilisateur peut saisir un mouvement : tous pour un responsable, le sien pour un magasinier. */
  entrepotsAutorises = computed(() => {
    const u = this.auth.utilisateur();
    if (!u) return [];
    return u.role === 'RESPONSABLE' ? this.entrepots() : this.entrepots().filter((e) => e.id === u.entrepotId);
  });
  stocks = signal<StockEntrepot[]>([]);
  mouvements = signal<Mouvement[]>([]);
  erreur = signal('');
  succes = signal('');
  envoi = signal(false);

  form = this.fb.group({
    type: this.fb.nonNullable.control<TypeSaisie>('ENTREE'),
    produitId: this.fb.control<number | null>(null, Validators.required),
    entrepotId: this.fb.control<number | null>(null, Validators.required),
    entrepotDestinationId: this.fb.control<number | null>(null),
    quantite: this.fb.nonNullable.control(1, [Validators.required, Validators.min(1)]),
    commentaire: this.fb.nonNullable.control(''),
  });

  get estTransfert(): boolean { return this.form.controls.type.value === 'TRANSFERT'; }

  ngOnInit(): void {
    const preselection = this.route.snapshot.queryParamMap.get('produit');
    if (preselection) this.form.patchValue({ produitId: Number(preselection) });
    const entrepotPresel = this.route.snapshot.queryParamMap.get('entrepot');
    if (entrepotPresel) this.form.patchValue({ entrepotId: Number(entrepotPresel) });
    this.api.entrepots().subscribe({
      next: (e) => {
        this.entrepots.set(e);
        const autorises = this.entrepotsAutorises();
        if (autorises.length === 1) this.form.patchValue({ entrepotId: autorises[0].id });
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
    this.charger();
  }

  private charger(): void {
    this.api.produits().subscribe({ next: (p) => this.produits.set(p), error: (e) => this.erreur.set(messageErreur(e)) });
    this.api.stocks().subscribe({ next: (s) => this.stocks.set(s), error: (e) => this.erreur.set(messageErreur(e)) });
    this.api.mouvements().subscribe({ next: (m) => this.mouvements.set(m), error: (e) => this.erreur.set(messageErreur(e)) });
  }

  /** Quantité du produit choisi dans l'entrepôt choisi (null tant que l'un des deux manque). */
  stockDisponible(): number | null {
    const { produitId, entrepotId } = this.form.getRawValue();
    if (produitId == null || entrepotId == null) return null;
    return this.stocks().find((s) => s.produit.id === produitId && s.entrepot.id === entrepotId)?.quantite ?? 0;
  }

  memeEntrepot(): boolean {
    const { entrepotId, entrepotDestinationId } = this.form.getRawValue();
    return this.estTransfert && entrepotId != null && entrepotId === entrepotDestinationId;
  }

  peutEnvoyer(): boolean {
    if (this.form.invalid) return false;
    if (this.estTransfert) {
      return this.form.controls.entrepotDestinationId.value != null && !this.memeEntrepot();
    }
    return true;
  }

  enregistrer(): void {
    if (!this.peutEnvoyer()) return;
    const v = this.form.getRawValue();
    this.envoi.set(true);
    this.erreur.set('');
    this.succes.set('');

    const reussite = (message: string) => {
      this.envoi.set(false);
      this.succes.set(message);
      this.form.patchValue({ quantite: 1, commentaire: '' });
      this.charger();
    };
    const echec = (e: unknown) => {
      this.envoi.set(false);
      this.erreur.set(messageErreur(e));
    };

    if (v.type === 'TRANSFERT') {
      this.api.transferer({
        produitId: v.produitId!,
        entrepotSourceId: v.entrepotId!,
        entrepotDestinationId: v.entrepotDestinationId!,
        quantite: v.quantite,
        commentaire: v.commentaire,
      }).subscribe({
        next: () => reussite(`Transfert enregistré : ${v.quantite} unité(s) déplacée(s).`),
        error: echec,
      });
    } else {
      this.api.enregistrer({
        produitId: v.produitId!,
        entrepotId: v.entrepotId!,
        type: v.type,
        quantite: v.quantite,
        commentaire: v.commentaire,
      }).subscribe({
        next: (m) => reussite(`Mouvement enregistré : ${m.type === 'ENTREE' ? '+' : '−'}${m.quantite} × ${m.produit.nom}.`),
        error: echec,
      });
    }
  }
}
