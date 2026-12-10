import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CreationUtilisateur, Entrepot, Mouvement, MouvementRequest, Produit, StatsStock, StockEntrepot,
  Role, TransfertRequest, Utilisateur,
} from './models';

const API = '/api';

@Injectable({ providedIn: 'root' })
export class StockService {
  private http = inject(HttpClient);

  // Produits
  produits(): Observable<Produit[]> { return this.http.get<Produit[]>(`${API}/produits`); }
  produit(id: number): Observable<Produit> { return this.http.get<Produit>(`${API}/produits/${id}`); }
  /** entrepotId : entrepôt qui reçoit la quantité initiale (requis si quantite > 0). */
  creer(p: Produit, entrepotId?: number): Observable<Produit> {
    let params = new HttpParams();
    if (entrepotId != null) params = params.set('entrepotId', entrepotId);
    return this.http.post<Produit>(`${API}/produits`, p, { params });
  }
  modifier(id: number, p: Produit): Observable<Produit> { return this.http.put<Produit>(`${API}/produits/${id}`, p); }
  supprimer(id: number): Observable<void> { return this.http.delete<void>(`${API}/produits/${id}`); }
  stats(): Observable<StatsStock> { return this.http.get<StatsStock>(`${API}/stats`); }

  // Entrepôts
  entrepots(): Observable<Entrepot[]> { return this.http.get<Entrepot[]>(`${API}/entrepots`); }
  entrepot(id: number): Observable<Entrepot> { return this.http.get<Entrepot>(`${API}/entrepots/${id}`); }
  creerEntrepot(e: Entrepot): Observable<Entrepot> { return this.http.post<Entrepot>(`${API}/entrepots`, e); }
  modifierEntrepot(id: number, e: Entrepot): Observable<Entrepot> { return this.http.put<Entrepot>(`${API}/entrepots/${id}`, e); }
  supprimerEntrepot(id: number): Observable<void> { return this.http.delete<void>(`${API}/entrepots/${id}`); }

  // Stock par entrepôt
  stocks(entrepotId?: number): Observable<StockEntrepot[]> {
    let params = new HttpParams();
    if (entrepotId != null) params = params.set('entrepotId', entrepotId);
    return this.http.get<StockEntrepot[]>(`${API}/stocks`, { params });
  }

  alertesEntrepots(): Observable<StockEntrepot[]> { return this.http.get<StockEntrepot[]>(`${API}/stocks/alertes`); }

  // Comptes utilisateurs (responsable uniquement)
  utilisateurs(): Observable<Utilisateur[]> { return this.http.get<Utilisateur[]>(`${API}/utilisateurs`); }
  creerUtilisateur(u: CreationUtilisateur): Observable<Utilisateur> { return this.http.post<Utilisateur>(`${API}/utilisateurs`, u); }
  modifierUtilisateur(id: number, role: Role, entrepotId: number | null): Observable<Utilisateur> {
    return this.http.put<Utilisateur>(`${API}/utilisateurs/${id}/role`, { role, entrepotId });
  }
  reinitialiserMotDePasse(id: number, nouveauMotDePasse: string): Observable<void> {
    return this.http.put<void>(`${API}/utilisateurs/${id}/mot-de-passe`, { nouveauMotDePasse });
  }
  supprimerUtilisateur(id: number): Observable<void> { return this.http.delete<void>(`${API}/utilisateurs/${id}`); }

  // Mouvements
  mouvements(): Observable<Mouvement[]> { return this.http.get<Mouvement[]>(`${API}/mouvements`); }
  enregistrer(m: MouvementRequest): Observable<Mouvement> { return this.http.post<Mouvement>(`${API}/mouvements`, m); }
  transferer(t: TransfertRequest): Observable<Mouvement[]> { return this.http.post<Mouvement[]>(`${API}/mouvements/transfert`, t); }
}

/** Extrait un message lisible d'une erreur renvoyée par l'API. */
export function messageErreur(e: unknown): string {
  if (e instanceof HttpErrorResponse) {
    if (e.status === 0) return "Impossible de joindre l'API. Vérifiez que le backend est démarré sur le port 8080.";
    if (e.status === 403) return e.error?.message ?? "Vous n'avez pas les droits nécessaires pour cette action.";
    return e.error?.message ?? `Erreur ${e.status}`;
  }
  return 'Une erreur inattendue est survenue.';
}
