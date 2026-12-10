import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Entrepot, Produit, StockEntrepot } from '../core/models';
import { StockService, messageErreur } from '../core/stock.service';

/** Quantité d'un produit dans cet entrepôt (0 si le produit n'y a jamais été stocké). */
interface Ligne {
  produit: Produit;
  quantite: number;
  /** true si une ligne de stock existe réellement pour ce produit dans l'entrepôt. */
  stocke: boolean;
}

@Component({
  selector: 'app-entrepot-stock',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="page-head">
      <div>
        <h1>{{ entrepot()?.nom ?? 'Entrepôt' }}</h1>
        <p>
          {{ entrepot()?.code }}@if (entrepot()?.ville) { · {{ entrepot()?.ville }} }
          — {{ total() }} unité(s) en stock
        </p>
      </div>
      <div style="display:flex; gap:.6rem">
        <a class="btn" routerLink="/entrepots">Retour aux entrepôts</a>
        <a class="btn btn-primary" routerLink="/mouvements">Enregistrer un mouvement</a>
      </div>
    </div>

    @if (erreur()) { <div class="alert alert-error" role="alert">{{ erreur() }}</div> }

    <div class="panel">
      <div class="table-wrap">
        @if (lignes().length === 0) {
          <p class="empty">Aucun produit au catalogue pour l'instant.</p>
        } @else {
          <table>
            <thead>
              <tr><th>Référence</th><th>Produit</th><th>Catégorie</th><th class="num">Quantité</th><th class="num">Seuil</th><th>État</th></tr>
            </thead>
            <tbody>
              @for (l of lignes(); track l.produit.id) {
                <tr>
                  <td>{{ l.produit.reference }}</td>
                  <td>{{ l.produit.nom }}</td>
                  <td>{{ l.produit.categorie }}</td>
                  <td class="num">{{ l.quantite }}</td>
                  <td class="num">{{ l.produit.seuilAlerte }}</td>
                  <td>
                    <span class="tag"
                          [class.tag-out]="etat(l) === 'rupture'"
                          [class.tag-warn]="etat(l) === 'alerte'"
                          [class.tag-in]="etat(l) === 'ok'">{{ libelle(l) }}</span>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        }
      </div>
    </div>
  `,
})
export class EntrepotStockComponent implements OnInit {
  private api = inject(StockService);
  private route = inject(ActivatedRoute);

  entrepot = signal<Entrepot | null>(null);
  produits = signal<Produit[]>([]);
  stocks = signal<StockEntrepot[]>([]);
  erreur = signal('');

  /** Tous les produits du catalogue, avec leur quantité dans cet entrepôt (0 s'ils n'y ont pas de stock). */
  lignes = computed<Ligne[]>(() => {
    const quantites = new Map(this.stocks().map((s) => [s.produit.id!, s.quantite]));
    return this.produits()
      .map((p) => ({ produit: p, quantite: quantites.get(p.id!) ?? 0, stocke: quantites.has(p.id!) }))
      .sort((a, b) => a.produit.nom.localeCompare(b.produit.nom, 'fr'));
  });

  total = computed(() => this.lignes().reduce((t, l) => t + l.quantite, 0));

  /** Les alertes ne concernent que les produits déjà stockés dans cet entrepôt. */
  etat(l: Ligne): 'vide' | 'rupture' | 'alerte' | 'ok' {
    if (!l.stocke) return 'vide';
    if (l.quantite === 0) return 'rupture';
    return l.quantite <= l.produit.seuilAlerte ? 'alerte' : 'ok';
  }

  libelle(l: Ligne): string {
    switch (this.etat(l)) {
      case 'vide': return 'Non stocké';
      case 'rupture': return 'Rupture';
      case 'alerte': return 'Sous le seuil';
      default: return 'OK';
    }
  }

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.api.entrepot(id).subscribe({ next: (e) => this.entrepot.set(e), error: (e) => this.erreur.set(messageErreur(e)) });
    this.api.produits().subscribe({ next: (p) => this.produits.set(p), error: (e) => this.erreur.set(messageErreur(e)) });
    this.api.stocks(id).subscribe({ next: (s) => this.stocks.set(s), error: (e) => this.erreur.set(messageErreur(e)) });
  }
}
