import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Entrepot, StockEntrepot } from '../core/models';
import { AuthService } from '../core/auth.service';
import { StockService, messageErreur } from '../core/stock.service';

@Component({
  selector: 'app-entrepots',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="page-head">
      <div>
        <h1>Entrepôts</h1>
        <p>{{ entrepots().length }} site(s) de stockage.</p>
      </div>
      @if (auth.estResponsable()) {
        <a class="btn btn-primary" routerLink="/entrepots/nouveau">Ajouter un entrepôt</a>
      }
    </div>

    @if (erreur()) { <div class="alert alert-error" role="alert">{{ erreur() }}</div> }

    <div class="panel">
      <div class="table-wrap">
        @if (entrepots().length === 0) {
          <p class="empty">Aucun entrepôt pour l'instant. Créez le premier pour pouvoir y stocker des produits.</p>
        } @else {
          <table>
            <thead>
              <tr>
                <th>Code</th><th>Nom</th><th>Ville</th>
                <th class="num">Références</th><th class="num">Unités</th>
                <th class="num">En alerte</th><th></th>
              </tr>
            </thead>
            <tbody>
              @for (e of entrepots(); track e.id) {
                <tr>
                  <td>{{ e.code }}</td>
                  <td>{{ e.nom }}</td>
                  <td>{{ e.ville }}</td>
                  <td class="num">{{ resumes().get(e.id!)?.refs ?? 0 }}</td>
                  <td class="num">{{ resumes().get(e.id!)?.unites ?? 0 }}</td>
                  <td class="num">
                    @if ((resumes().get(e.id!)?.alertes ?? 0) > 0) {
                      <span class="tag tag-warn">{{ resumes().get(e.id!)?.alertes }}</span>
                    } @else {
                      0
                    }
                  </td>
                  <td class="num">
                    <div class="actions">
                      <a class="btn btn-small" [routerLink]="['/entrepots', e.id, 'stock']">Voir le stock</a>
                      @if (auth.estResponsable()) {
                        <a class="btn btn-small" [routerLink]="['/entrepots', e.id]">Modifier</a>
                        <button class="btn btn-small btn-danger" type="button" (click)="supprimer(e)">Supprimer</button>
                      }
                    </div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        }
      </div>
    </div>
  `,
  styles: [`.actions { display: flex; gap: .4rem; justify-content: flex-end; white-space: nowrap; }`],
})
export class EntrepotsComponent implements OnInit {
  private api = inject(StockService);
  auth = inject(AuthService);
  entrepots = signal<Entrepot[]>([]);
  stocks = signal<StockEntrepot[]>([]);
  erreur = signal('');

  /** Par entrepôt : références en stock, unités, et produits au seuil d'alerte (propre à chaque produit) ou en dessous. */
  resumes = computed(() => {
    const m = new Map<number, { refs: number; unites: number; alertes: number }>();
    for (const s of this.stocks()) {
      const id = s.entrepot.id!;
      const r = m.get(id) ?? { refs: 0, unites: 0, alertes: 0 };
      if (s.quantite > 0) {
        r.refs++;
        r.unites += s.quantite;
      }
      if (s.quantite <= s.produit.seuilAlerte) r.alertes++;
      m.set(id, r);
    }
    return m;
  });

  ngOnInit(): void { this.charger(); }

  private charger(): void {
    this.api.entrepots().subscribe({ next: (e) => this.entrepots.set(e), error: (e) => this.erreur.set(messageErreur(e)) });
    this.api.stocks().subscribe({ next: (s) => this.stocks.set(s), error: (e) => this.erreur.set(messageErreur(e)) });
  }

  supprimer(e: Entrepot): void {
    if (!confirm(`Supprimer l'entrepôt « ${e.nom} » ? Cette action est définitive.`)) return;
    this.erreur.set('');
    this.api.supprimerEntrepot(e.id!).subscribe({
      next: () => this.charger(),
      error: (err) => this.erreur.set(messageErreur(err)),
    });
  }
}
