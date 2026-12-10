import { Routes } from '@angular/router';
import { authGuard, responsableGuard } from './core/auth.guard';
import { LoginComponent } from './pages/login.component';
import { DashboardComponent } from './pages/dashboard.component';
import { ProduitsComponent } from './pages/produits.component';
import { ProduitFormComponent } from './pages/produit-form.component';
import { EntrepotsComponent } from './pages/entrepots.component';
import { EntrepotFormComponent } from './pages/entrepot-form.component';
import { EntrepotStockComponent } from './pages/entrepot-stock.component';
import { MouvementsComponent } from './pages/mouvements.component';
import { UtilisateursComponent } from './pages/utilisateurs.component';
import { CompteComponent } from './pages/compte.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent, title: 'Connexion' },

  { path: '', component: DashboardComponent, canActivate: [authGuard], title: 'Tableau de bord' },
  { path: 'produits', component: ProduitsComponent, canActivate: [authGuard], title: 'Produits' },
  { path: 'produits/nouveau', component: ProduitFormComponent, canActivate: [authGuard, responsableGuard], title: 'Nouveau produit' },
  { path: 'produits/:id', component: ProduitFormComponent, canActivate: [authGuard, responsableGuard], title: 'Modifier le produit' },
  { path: 'entrepots', component: EntrepotsComponent, canActivate: [authGuard], title: 'Entrepôts' },
  { path: 'entrepots/nouveau', component: EntrepotFormComponent, canActivate: [authGuard, responsableGuard], title: 'Nouvel entrepôt' },
  { path: 'entrepots/:id/stock', component: EntrepotStockComponent, canActivate: [authGuard], title: "Stock de l'entrepôt" },
  { path: 'entrepots/:id', component: EntrepotFormComponent, canActivate: [authGuard, responsableGuard], title: "Modifier l'entrepôt" },
  { path: 'mouvements', component: MouvementsComponent, canActivate: [authGuard], title: 'Mouvements de stock' },
  { path: 'compte', component: CompteComponent, canActivate: [authGuard], title: 'Mon compte' },
  { path: 'utilisateurs', component: UtilisateursComponent, canActivate: [authGuard, responsableGuard], title: 'Utilisateurs' },

  { path: '**', redirectTo: '' },
];
