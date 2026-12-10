# Gestion de stock

Application de gestion de stock : **API REST Java (Spring Boot 3)** + **interface Angular 18**.

```
gestion-stock/
├── backend/    Spring Boot 3.3 · Java 17 · Spring Data JPA · H2 (remplaçable par PostgreSQL)
└── frontend/   Angular 18 (composants standalone, signals, formulaires réactifs)
```

## Fonctionnalités

- **Authentification** (JWT) avec deux rôles : magasinier et responsable
- Catalogue de produits : création, modification, suppression, recherche
- **Multi-entrepôts** : création / modification / suppression d'entrepôts, stock réparti par entrepôt
- Mouvements de stock par entrepôt : entrées, sorties et **transferts entre entrepôts**, avec refus d'une sortie supérieure au stock de l'entrepôt concerné
- **Seuil d'alerte propre à chaque produit** (défini à la création du produit) et appliqué entrepôt par entrepôt : un produit est signalé dans un entrepôt dès que sa quantité y atteint ce seuil
- Tableau de bord : nombre de produits et d'entrepôts, valeur du stock, alertes, ruptures
- Jeu de données de démonstration inséré au premier lancement

## Prérequis

- JDK 17+
- Maven 3.9+ (ou ajoutez le wrapper avec `mvn wrapper:wrapper`)
- Node.js 18.19+ ou 20+ et npm

## Lancer le projet

Dans deux terminaux :

```bash
# 1) API — http://localhost:8080
cd backend
mvn spring-boot:run

# 2) Interface — http://localhost:4200
cd frontend
npm install
npm start
```

Le serveur de développement Angular redirige `/api` vers `localhost:8080` (voir `frontend/proxy.conf.json`).
Console H2 : http://localhost:8080/h2-console (JDBC URL `jdbc:h2:file:./data/stock`, utilisateur `sa`, sans mot de passe).

Tests : `cd backend && mvn test`

## Authentification et rôles

Toutes les routes de l'API, sauf la connexion, exigent un jeton JWT (`Authorization: Bearer …`), valable 8 heures.

| Action | Magasinier | Responsable |
|---|---|---|
| Consulter produits, entrepôts, stocks, mouvements, tableau de bord | oui | oui |
| Entrée / sortie de stock | **son entrepôt uniquement** | tous les entrepôts |
| Transfert entre entrepôts | non | oui |
| Créer / modifier / supprimer produits et entrepôts | non | oui |
| Créer et supprimer des comptes | non | oui |
| Changer le rôle ou l'entrepôt d'un compte (sans le supprimer) | non | oui (pas son propre rôle) |
| Changer son propre mot de passe (« Mon compte ») | oui | oui |
| Réinitialiser le mot de passe d'un magasinier (oubli) | non | oui (magasiniers uniquement) |

- Un magasinier est affecté à **un** entrepôt à la création de son compte.
- Au premier démarrage, si la base ne contient aucun compte, un responsable est créé : pseudo `admin`, mot de passe `admin123`
  (réglable dans `application.properties`, clés `app.admin.*`). **Créez vos propres comptes puis supprimez celui-ci.**
- Les mots de passe sont stockés sous forme d'empreinte BCrypt. Le rôle et l'entrepôt sont relus en base à chaque requête :
  supprimer un compte ou changer son rôle ou son affectation prend effet immédiatement.
- Changer ou réinitialiser un mot de passe ferme les sessions ouvertes du compte concerné.
- En production, fournir la clé de signature par la variable d'environnement `APP_JWT_SECRET` (32 caractères minimum).
- La console H2 est désactivée (`spring.h2.console.enabled=false`) car elle contournerait l'authentification.

## API

| Méthode | URL | Description |
|---|---|---|
| GET | `/api/produits` | Liste des produits |
| GET | `/api/produits/{id}` | Détail d'un produit |
| POST | `/api/produits` | Créer un produit |
| PUT | `/api/produits/{id}` | Modifier un produit (hors quantité) |
| DELETE | `/api/produits/{id}` | Supprimer un produit |
| POST | `/api/produits?entrepotId=` | Créer un produit (le stock initial est reçu dans cet entrepôt) |
| GET | `/api/entrepots` | Liste des entrepôts |
| GET | `/api/entrepots/{id}` | Détail d'un entrepôt |
| POST | `/api/entrepots` | Créer un entrepôt |
| PUT | `/api/entrepots/{id}` | Modifier un entrepôt |
| DELETE | `/api/entrepots/{id}` | Supprimer un entrepôt (vide et sans historique) |
| GET | `/api/stocks?entrepotId=` | Stock par entrepôt (filtre optionnel) |
| GET | `/api/stocks/alertes` | Produits au seuil d'alerte (celui du produit) dans un entrepôt |
| GET | `/api/mouvements` | 100 derniers mouvements |
| POST | `/api/mouvements` | Enregistrer une entrée ou une sortie dans un entrepôt |
| POST | `/api/mouvements/transfert` | Transférer du stock d'un entrepôt à un autre |
| GET | `/api/stats` | Indicateurs du tableau de bord |
| POST | `/api/auth/login` | Connexion : renvoie un jeton et l'utilisateur (seule route publique) |
| GET | `/api/auth/me` | Utilisateur connecté |
| GET | `/api/utilisateurs` | Liste des comptes (responsable) |
| POST | `/api/utilisateurs` | Créer un compte : pseudo, mot de passe, rôle, entrepôt si magasinier (responsable) |
| PUT | `/api/utilisateurs/{id}/role` | Changer le rôle (et l'entrepôt d'un magasinier) d'un compte, hors le sien (responsable) |
| PUT | `/api/utilisateurs/{id}/mot-de-passe` | Réinitialiser le mot de passe d'un magasinier (responsable) |
| PUT | `/api/auth/mot-de-passe` | Changer son propre mot de passe (ancien mot de passe exigé) ; renvoie un nouveau jeton |
| DELETE | `/api/utilisateurs/{id}` | Supprimer un compte, hors le sien (responsable) |

Exemples :

```json
// POST /api/mouvements
{ "produitId": 1, "entrepotId": 1, "type": "SORTIE", "quantite": 20, "commentaire": "Commande 2024-118" }

// POST /api/mouvements/transfert
{ "produitId": 1, "entrepotSourceId": 1, "entrepotDestinationId": 2, "quantite": 30 }
```

## Migration depuis la version mono-entrepôt

Au premier lancement sur une base existante, `DataLoader` crée un « Entrepôt principal » (code `PRINC`) et y rattache le stock et l'historique des mouvements existants. Rien à faire manuellement.

## Pistes d'évolution

- Verrouillage après plusieurs échecs de connexion, historique des connexions
- PostgreSQL + migrations Flyway
- Fournisseurs, bons de commande, seuils d'alerte différents selon l'entrepôt pour un même produit
- Pagination côté serveur, export CSV
- Dockerfile + docker-compose
