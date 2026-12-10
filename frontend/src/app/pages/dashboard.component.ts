import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { StatsStock, StockEntrepot } from '../core/models';
import { AuthService } from '../core/auth.service';
import { StockService, messageErreur } from '../core/stock.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CurrencyPipe, RouterLink],
  template: `
    <div class="page-head">
      <div>
        <h1>Tableau de bord</h1>
        <p>État du stock en un coup d'œil.</p>
      </div>
      <a class="btn btn-primary" routerLink="/mouvements">Enregistrer un mouvement</a>
    </div>

    @if (erreur()) { <div class="alert alert-error" role="alert">{{ erreur() }}</div> }

    @if (stats(); as s) {
      <div class="kpis">
        <div class="panel kpi"><span class="kpi-label">Produits référencés</span><strong>{{ s.nbProduits }}</strong></div>
        <div class="panel kpi"><span class="kpi-label">Valeur du stock</span><strong>{{ s.valeurStock | currency: 'EUR' : 'symbol' : '1.0-0' : 'fr' }}</strong></div>
        <div class="panel kpi"><span class="kpi-label">Entrepôts</span><strong>{{ s.nbEntrepots }}</strong></div>
        <div class="panel kpi warn"><span class="kpi-label">Alertes de stock (produit × entrepôt)</span><strong>{{ s.nbAlertes }}</strong></div>
        <div class="panel kpi danger"><span class="kpi-label">Produits en rupture totale</span><strong>{{ s.nbRuptures }}</strong></div>
      </div>
    }

    <section class="panel" style="margin-top:1.5rem">
      <h2>À réapprovisionner</h2>
      <p class="sous-titre">Produits dont la quantité dans un entrepôt a atteint le seuil d'alerte du produit.</p>
      @if (alertes().length === 0) {
        <p class="empty">Aucun produit sous son seuil d'alerte dans un entrepôt.</p>
      } @else {
        <div class="table-wrap">
          <table>
            <thead><tr><th>Entrepôt</th><th>Produit</th><th>Référence</th><th>Stock / seuil</th><th></th></tr></thead>
            <tbody>
              @for (l of alertes(); track l.id) {
                <tr>
                  <td>{{ l.entrepot.nom }}</td>
                  <td>{{ l.produit.nom }}</td>
                  <td>{{ l.produit.reference }}</td>
                  <td>
                    <span class="tag" [class.tag-out]="l.quantite === 0" [class.tag-warn]="l.quantite > 0">
                      {{ l.quantite }} / {{ l.produit.seuilAlerte }}
                    </span>
                  </td>
                  <td class="num">
                    @if (auth.peutGererEntrepot(l.entrepot.id)) {
                      <a class="btn btn-small" routerLink="/mouvements"
                         [queryParams]="{ produit: l.produit.id, entrepot: l.entrepot.id }">Réapprovisionner</a>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </section>
  `,
  styles: [`
    .kpis { display: grid; gap: 1rem; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); }
    .kpi { display: flex; flex-direction: column; gap: .25rem; border-top: 4px solid var(--ink); }
    .kpi.warn { border-top-color: var(--warn); }
    .kpi.danger { border-top-color: var(--danger); }
    .kpi-label { color: var(--ink-soft); font-weight: 500; }
    .kpi strong { font-family: var(--font-title); font-size: 2.4rem; line-height: 1; }
    .sous-titre { color: var(--ink-soft); margin: .25rem 0 .75rem; }
  `],
})
export class DashboardComponent implements OnInit {
  private api = inject(StockService);
  auth = inject(AuthService);
  stats = signal<StatsStock | null>(null);
  alertes = signal<StockEntrepot[]>([]);
  erreur = signal('');

  ngOnInit(): void {
    this.api.stats().subscribe({ next: (s) => this.stats.set(s), error: (e) => this.erreur.set(messageErreur(e)) });
    this.api.alertesEntrepots().subscribe({ next: (a) => this.alertes.set(a), error: (e) => this.erreur.set(messageErreur(e)) });
  }
}
