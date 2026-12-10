import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { Entrepot, Produit, StockEntrepot } from '../core/models';
import { StockService, messageErreur } from '../core/stock.service';

/** Quantité d'un produit dans un entrepôt (0 si le produit n'y a jamais été stocké). */
interface LigneRepartition {
  entrepot: Entrepot;
  quantite: number;
  /** true si une ligne de stock existe réellement pour ce couple produit / entrepôt. */
  stocke: boolean;
  enAlerte: boolean;
}

@Component({
  selector: 'app-produits',
  standalone: true,
  imports: [CurrencyPipe, RouterLink],
  template: `
    <div class="page-head">
      <div>
        <h1>Produits</h1>
        <p>{{ produits().length }} référence(s) au catalogue.</p>
      </div>
      @if (auth.estResponsable()) {
        <a class="btn btn-primary" routerLink="/produits/nouveau">Ajouter un produit</a>
      }
    </div>

    @if (erreur()) { <div class="alert alert-error" role="alert">{{ erreur() }}</div> }

    <div class="panel">
      <label for="recherche">Rechercher par nom, référence ou catégorie</label>
      <input id="recherche" type="search" [value]="recherche()" (input)="recherche.set($any($event.target).value)">

      <div class="table-wrap" style="margin-top:1rem">
        @if (filtres().length === 0) {
          <p class="empty">Aucun produit ne correspond. Modifiez la recherche ou ajoutez un produit.</p>
        } @else {
          <table>
            <thead>
              <tr>
                <th>Référence</th><th>Produit</th><th>Catégorie</th><th class="num">Prix</th>
                <th>Répartition</th><th></th>
              </tr>
            </thead>
            <tbody>
              @for (p of filtres(); track p.id) {
                <tr>
                  <td>{{ p.reference }}</td>
                  <td>{{ p.nom }}</td>
                  <td>{{ p.categorie }}</td>
                  <td class="num">{{ p.prix | currency: 'EUR' : 'symbol' : '1.2-2' : 'fr' }}</td>
                  <td>
                    @for (r of repartition().get(p.id!) ?? []; track r.entrepot.id) {
                      <span class="chip" [class.chip-alert]="r.enAlerte" [class.chip-vide]="!r.stocke"
                            [title]="r.entrepot.nom + (r.enAlerte ? ' — sous le seuil' : '')">{{ r.entrepot.code }} · <strong>{{ r.quantite }}</strong></span>
                    } @empty {
                      <span class="muted">—</span>
                    }
                  </td>
                  <td class="num">
                    @if (auth.estResponsable()) {
                      <div class="actions">
                        <a class="btn btn-small" [routerLink]="['/produits', p.id]">Modifier</a>
                        <button class="btn btn-small btn-danger" type="button" (click)="supprimer(p)">Supprimer</button>
                      </div>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        }
      </div>
    </div>
  `,
  styles: [`
    .actions { display: flex; gap: .4rem; justify-content: flex-end; white-space: nowrap; }
    .muted { color: var(--ink-soft); }
  `],
})
export class ProduitsComponent implements OnInit {
  private api = inject(StockService);
  auth = inject(AuthService);
  produits = signal<Produit[]>([]);
  entrepots = signal<Entrepot[]>([]);
  stocks = signal<StockEntrepot[]>([]);
  recherche = signal('');
  erreur = signal('');

  filtres = computed(() => {
    const q = this.recherche().trim().toLowerCase();
    if (!q) return this.produits();
    return this.produits().filter((p) =>
      [p.nom, p.reference, p.categorie ?? ''].some((v) => v.toLowerCase().includes(q)));
  });

  /** Pour chaque produit : sa quantité dans chacun des entrepôts, y compris 0. */
  repartition = computed(() => {
    const lignes = new Map<string, StockEntrepot>();
    for (const s of this.stocks()) lignes.set(`${s.produit.id}-${s.entrepot.id}`, s);

    const m = new Map<number, LigneRepartition[]>();
    for (const p of this.produits()) {
      m.set(p.id!, this.entrepots().map((e) => {
        const ligne = lignes.get(`${p.id}-${e.id}`);
        const quantite = ligne?.quantite ?? 0;
        return { entrepot: e, quantite, stocke: !!ligne, enAlerte: !!ligne && quantite <= p.seuilAlerte };
      }));
    }
    return m;
  });

  ngOnInit(): void { this.charger(); }

  private charger(): void {
    this.api.produits().subscribe({ next: (p) => this.produits.set(p), error: (e) => this.erreur.set(messageErreur(e)) });
    this.api.entrepots().subscribe({ next: (e) => this.entrepots.set(e), error: (e) => this.erreur.set(messageErreur(e)) });
    this.api.stocks().subscribe({ next: (s) => this.stocks.set(s), error: (e) => this.erreur.set(messageErreur(e)) });
  }

  supprimer(p: Produit): void {
    if (!confirm(`Supprimer « ${p.nom} » ? Cette action est définitive.`)) return;
    this.erreur.set('');
    this.api.supprimer(p.id!).subscribe({
      next: () => this.charger(),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }
}
