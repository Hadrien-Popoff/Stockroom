export interface Produit {
  id?: number;
  reference: string;
  nom: string;
  description?: string;
  categorie?: string;
  prix: number;
  quantite: number;
  seuilAlerte: number;
}

export interface Entrepot {
  id?: number;
  code: string;
  nom: string;
  ville?: string;
  adresse?: string;
}

/** Quantité d'un produit dans un entrepôt. */
export interface StockEntrepot {
  id: number;
  produit: Produit;
  entrepot: Entrepot;
  quantite: number;
}

export type TypeMouvement = 'ENTREE' | 'SORTIE';

export interface Mouvement {
  id: number;
  produit: Produit;
  entrepot?: Entrepot;
  type: TypeMouvement;
  quantite: number;
  date: string;
  commentaire?: string;
}

export interface MouvementRequest {
  produitId: number;
  entrepotId: number;
  type: TypeMouvement;
  quantite: number;
  commentaire?: string;
}

export interface TransfertRequest {
  produitId: number;
  entrepotSourceId: number;
  entrepotDestinationId: number;
  quantite: number;
  commentaire?: string;
}

export interface StatsStock {
  nbProduits: number;
  valeurStock: number;
  nbAlertes: number;
  nbRuptures: number;
  nbEntrepots: number;
}

export type Role = 'MAGASINIER' | 'RESPONSABLE';

export interface Utilisateur {
  id: number;
  pseudo: string;
  role: Role;
  /** Entrepôt d'affectation (magasinier uniquement). */
  entrepotId?: number;
  entrepotNom?: string;
}

export interface LoginResponse {
  token: string;
  utilisateur: Utilisateur;
}

export interface CreationUtilisateur {
  pseudo: string;
  motDePasse: string;
  role: Role;
  entrepotId?: number | null;
}
