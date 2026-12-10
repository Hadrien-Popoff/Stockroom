import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { LoginResponse, Utilisateur } from './models';

const CLE_SESSION = 'gestion-stock.session';

interface Session {
  token: string;
  utilisateur: Utilisateur;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  private session = signal<Session | null>(this.lireSession());

  readonly utilisateur = computed(() => this.session()?.utilisateur ?? null);
  readonly estResponsable = computed(() => this.utilisateur()?.role === 'RESPONSABLE');

  token(): string | null {
    return this.session()?.token ?? null;
  }

  login(pseudo: string, motDePasse: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>('/api/auth/login', { pseudo, motDePasse }).pipe(
      tap((r) => this.definirSession({ token: r.token, utilisateur: r.utilisateur })),
    );
  }

  /** Change son propre mot de passe. Le serveur ferme les anciennes sessions et renvoie un nouveau jeton. */
  changerMotDePasse(motDePasseActuel: string, nouveauMotDePasse: string): Observable<LoginResponse> {
    return this.http.put<LoginResponse>('/api/auth/mot-de-passe', { motDePasseActuel, nouveauMotDePasse }).pipe(
      tap((r) => this.definirSession({ token: r.token, utilisateur: r.utilisateur })),
    );
  }

  /**
   * Relit le compte connecté : si son rôle ou son entrepôt a été modifié par un responsable,
   * le menu et les boutons suivent sans qu'il ait à se reconnecter.
   */
  rafraichir(): void {
    const session = this.session();
    if (!session) return;
    this.http.get<Utilisateur>('/api/auth/me').subscribe({
      next: (utilisateur) => this.definirSession({ token: session.token, utilisateur }),
      error: () => { /* un 401 est géré par l'intercepteur */ },
    });
  }

  /** Efface la session et revient à l'écran de connexion. */
  deconnecter(): void {
    this.session.set(null);
    try { localStorage.removeItem(CLE_SESSION); } catch { /* stockage indisponible */ }
    this.router.navigate(['/login']);
  }

  /** Un responsable gère tous les entrepôts ; un magasinier uniquement le sien. */
  peutGererEntrepot(entrepotId: number | undefined): boolean {
    const u = this.utilisateur();
    if (!u || entrepotId == null) return false;
    return u.role === 'RESPONSABLE' || u.entrepotId === entrepotId;
  }

  private definirSession(session: Session): void {
    this.session.set(session);
    try { localStorage.setItem(CLE_SESSION, JSON.stringify(session)); } catch { /* stockage indisponible */ }
  }

  private lireSession(): Session | null {
    try {
      const brut = localStorage.getItem(CLE_SESSION);
      return brut ? (JSON.parse(brut) as Session) : null;
    } catch {
      return null;
    }
  }
}
