import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../core/auth.service';
import { Entrepot, Role, Utilisateur } from '../core/models';
import { StockService, messageErreur } from '../core/stock.service';

type ModeEdition = 'role' | 'mdp';

@Component({
  selector: 'app-utilisateurs',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="page-head">
      <div>
        <h1>Utilisateurs</h1>
        <p>Comptes des magasiniers et des responsables.</p>
      </div>
    </div>

    @if (erreur()) { <div class="alert alert-error" role="alert">{{ erreur() }}</div> }
    @if (succes()) { <div class="alert alert-ok" role="status">{{ succes() }}</div> }

    <form class="panel" [formGroup]="form" (ngSubmit)="creer()">
      <h2 style="margin-bottom:1rem">Créer un compte</h2>
      <div class="grid-form">
        <div>
          <label for="pseudo">Pseudo</label>
          <input id="pseudo" formControlName="pseudo" autocomplete="off">
        </div>
        <div>
          <label for="mdp">Mot de passe</label>
          <input id="mdp" type="password" formControlName="motDePasse" autocomplete="new-password">
          @if (form.controls.motDePasse.touched && form.controls.motDePasse.invalid) {
            <div class="field-error">6 caractères minimum.</div>
          }
        </div>
        <div>
          <label for="role">Rôle</label>
          <select id="role" formControlName="role">
            <option value="MAGASINIER">Magasinier</option>
            <option value="RESPONSABLE">Responsable</option>
          </select>
        </div>
        @if (estMagasinier) {
          <div>
            <label for="entrepot">Entrepôt d'affectation</label>
            <select id="entrepot" formControlName="entrepotId">
              <option [ngValue]="null" disabled>Choisir un entrepôt</option>
              @for (e of entrepots(); track e.id) {
                <option [ngValue]="e.id">{{ e.code }} — {{ e.nom }}</option>
              }
            </select>
            @if (entrepots().length === 0) {
              <div class="field-error">Aucun entrepôt : créez-en un avant d'ajouter un magasinier.</div>
            }
          </div>
        }
      </div>
      <div style="margin-top:1.25rem">
        <button class="btn btn-primary" type="submit" [disabled]="!peutEnvoyer() || envoi()">Créer le compte</button>
      </div>
    </form>

    <section class="panel" style="margin-top:1.5rem">
      <div class="table-wrap">
        <table>
          <thead><tr><th>Pseudo</th><th>Rôle</th><th>Entrepôt</th><th></th></tr></thead>
          <tbody>
            @for (u of utilisateurs(); track u.id) {
              <tr>
                <td>{{ u.pseudo }}@if (u.id === auth.utilisateur()?.id) { <span class="vous"> (vous)</span> }</td>
                <td><span class="tag">{{ u.role === 'RESPONSABLE' ? 'Responsable' : 'Magasinier' }}</span></td>
                <td>{{ u.entrepotNom ?? '—' }}</td>
                <td class="num">
                  <div class="actions">
                    @if (u.id !== auth.utilisateur()?.id) {
                      <button class="btn btn-small" type="button" (click)="ouvrir(u, 'role')">Rôle / entrepôt</button>
                      @if (u.role === 'MAGASINIER') {
                        <button class="btn btn-small" type="button" (click)="ouvrir(u, 'mdp')">Mot de passe</button>
                      }
                      <button class="btn btn-small btn-danger" type="button" (click)="supprimer(u)">Supprimer</button>
                    }
                  </div>
                </td>
              </tr>

              @if (edition()?.id === u.id) {
                <tr class="edition">
                  <td colspan="4">
                    @if (edition()?.mode === 'role') {
                      <form class="editeur" [formGroup]="formRole" (ngSubmit)="enregistrerRole(u)">
                        <div>
                          <label for="edit-role">Rôle de {{ u.pseudo }}</label>
                          <select id="edit-role" formControlName="role">
                            <option value="MAGASINIER">Magasinier</option>
                            <option value="RESPONSABLE">Responsable</option>
                          </select>
                        </div>
                        @if (roleEdite === 'MAGASINIER') {
                          <div>
                            <label for="edit-entrepot">Entrepôt d'affectation</label>
                            <select id="edit-entrepot" formControlName="entrepotId">
                              <option [ngValue]="null" disabled>Choisir un entrepôt</option>
                              @for (e of entrepots(); track e.id) {
                                <option [ngValue]="e.id">{{ e.code }} — {{ e.nom }}</option>
                              }
                            </select>
                          </div>
                        }
                        <div class="boutons">
                          <button class="btn btn-primary btn-small" type="submit" [disabled]="!peutEnregistrerRole() || envoi()">Enregistrer</button>
                          <button class="btn btn-small" type="button" (click)="fermer()">Annuler</button>
                        </div>
                      </form>
                    } @else {
                      <form class="editeur" [formGroup]="formMdp" (ngSubmit)="reinitialiser(u)">
                        <div>
                          <label for="edit-mdp">Nouveau mot de passe de {{ u.pseudo }}</label>
                          <input id="edit-mdp" type="password" formControlName="nouveauMotDePasse" autocomplete="new-password">
                          <div class="aide">6 caractères minimum. Ses sessions ouvertes seront fermées ; il pourra ensuite le changer dans « Mon compte ».</div>
                        </div>
                        <div class="boutons">
                          <button class="btn btn-primary btn-small" type="submit" [disabled]="formMdp.invalid || envoi()">Réinitialiser</button>
                          <button class="btn btn-small" type="button" (click)="fermer()">Annuler</button>
                        </div>
                      </form>
                    }
                  </td>
                </tr>
              }
            }
          </tbody>
        </table>
      </div>
    </section>
  `,
  styles: [`
    .vous { color: var(--ink-soft); }
    .actions { display: flex; gap: .4rem; justify-content: flex-end; flex-wrap: wrap; }
    tr.edition td { background: #f7f9fb; }
    .editeur { display: flex; gap: 1rem; flex-wrap: wrap; align-items: flex-end; }
    .editeur > div:not(.boutons) { min-width: 240px; flex: 1 1 240px; max-width: 360px; }
    .boutons { display: flex; gap: .5rem; }
    .aide { color: var(--ink-soft); font-size: .85rem; margin-top: .25rem; }
  `],
})
export class UtilisateursComponent implements OnInit {
  private fb = inject(FormBuilder);
  private api = inject(StockService);
  auth = inject(AuthService);

  utilisateurs = signal<Utilisateur[]>([]);
  entrepots = signal<Entrepot[]>([]);
  erreur = signal('');
  succes = signal('');
  envoi = signal(false);

  /** Compte en cours de modification et type de modification (un seul éditeur ouvert à la fois). */
  edition = signal<{ id: number; mode: ModeEdition } | null>(null);

  form = this.fb.group({
    pseudo: this.fb.nonNullable.control('', Validators.required),
    motDePasse: this.fb.nonNullable.control('', [Validators.required, Validators.minLength(6)]),
    role: this.fb.nonNullable.control<Role>('MAGASINIER'),
    entrepotId: this.fb.control<number | null>(null),
  });

  formRole = this.fb.group({
    role: this.fb.nonNullable.control<Role>('MAGASINIER'),
    entrepotId: this.fb.control<number | null>(null),
  });

  formMdp = this.fb.nonNullable.group({
    nouveauMotDePasse: ['', [Validators.required, Validators.minLength(6)]],
  });

  get estMagasinier(): boolean { return this.form.controls.role.value === 'MAGASINIER'; }
  get roleEdite(): Role { return this.formRole.controls.role.value; }

  ngOnInit(): void {
    this.api.entrepots().subscribe({ next: (e) => this.entrepots.set(e), error: (e) => this.erreur.set(messageErreur(e)) });
    this.charger();
  }

  private charger(): void {
    this.api.utilisateurs().subscribe({ next: (u) => this.utilisateurs.set(u), error: (e) => this.erreur.set(messageErreur(e)) });
  }

  // ----- Création -----

  peutEnvoyer(): boolean {
    if (this.form.invalid) return false;
    return !this.estMagasinier || this.form.controls.entrepotId.value != null;
  }

  creer(): void {
    if (!this.peutEnvoyer()) return;
    const v = this.form.getRawValue();
    this.envoi.set(true);
    this.erreur.set('');
    this.succes.set('');

    this.api.creerUtilisateur({
      pseudo: v.pseudo.trim(),
      motDePasse: v.motDePasse,
      role: v.role,
      entrepotId: v.role === 'MAGASINIER' ? v.entrepotId : null,
    }).subscribe({
      next: (u) => {
        this.envoi.set(false);
        this.succes.set(`Compte « ${u.pseudo} » créé.`);
        this.form.reset({ pseudo: '', motDePasse: '', role: v.role, entrepotId: v.entrepotId });
        this.charger();
      },
      error: (e) => {
        this.envoi.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }

  // ----- Modification d'un compte existant -----

  ouvrir(u: Utilisateur, mode: ModeEdition): void {
    this.erreur.set('');
    this.succes.set('');
    const courante = this.edition();
    if (courante?.id === u.id && courante.mode === mode) {
      this.fermer();
      return;
    }
    this.formRole.reset({ role: u.role, entrepotId: u.entrepotId ?? null });
    this.formMdp.reset({ nouveauMotDePasse: '' });
    this.edition.set({ id: u.id, mode });
  }

  fermer(): void {
    this.edition.set(null);
  }

  peutEnregistrerRole(): boolean {
    return this.roleEdite === 'RESPONSABLE' || this.formRole.controls.entrepotId.value != null;
  }

  enregistrerRole(u: Utilisateur): void {
    if (!this.peutEnregistrerRole()) return;
    const v = this.formRole.getRawValue();
    this.envoi.set(true);
    this.erreur.set('');
    this.succes.set('');

    this.api.modifierUtilisateur(u.id, v.role, v.role === 'MAGASINIER' ? v.entrepotId : null).subscribe({
      next: (maj) => {
        this.envoi.set(false);
        this.succes.set(`Compte « ${maj.pseudo} » mis à jour.`);
        this.fermer();
        this.charger();
      },
      error: (e) => {
        this.envoi.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }

  reinitialiser(u: Utilisateur): void {
    if (this.formMdp.invalid) return;
    this.envoi.set(true);
    this.erreur.set('');
    this.succes.set('');

    this.api.reinitialiserMotDePasse(u.id, this.formMdp.getRawValue().nouveauMotDePasse).subscribe({
      next: () => {
        this.envoi.set(false);
        this.succes.set(`Mot de passe de « ${u.pseudo} » réinitialisé. Communiquez-le-lui.`);
        this.fermer();
      },
      error: (e) => {
        this.envoi.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }

  supprimer(u: Utilisateur): void {
    if (!confirm(`Supprimer le compte « ${u.pseudo} » ? Cette action est définitive.`)) return;
    this.erreur.set('');
    this.succes.set('');
    this.api.supprimerUtilisateur(u.id).subscribe({
      next: () => this.charger(),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }
}
