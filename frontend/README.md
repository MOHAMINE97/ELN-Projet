# ELN Frontend

Application Angular 21 pour le cahier de laboratoire électronique.

## Démarrage local

Prérequis : Node.js 22.12+ et npm. Démarrez d'abord l'API Spring Boot sur `http://localhost:8081`,
puis depuis ce dossier :

```powershell
npm install
npm start
```

Le frontend est disponible sur `http://localhost:4200`. Le serveur de développement relaie les
requêtes `/api` vers l'API locale via `proxy.conf.json`.

## Fonctionnalités initiales

- Inscription et connexion avec l'API Spring Boot.
- Session JWT envoyée automatiquement dans l'en-tête `Authorization`.
- Liste paginée des échantillons autorisés selon le rôle.
- Création d'un échantillon.
- Fiche détaillée avec historique, ajout d'étapes et de résultats de caractérisation.
- Gestion ADMIN : liste paginée des utilisateurs et modification de leurs rôles.

Le token est conservé dans le stockage local du navigateur pour restaurer la session après
rechargement. L'écran admin est protégé par le rôle `ADMIN`, et l'API vérifie aussi le rôle sur
chaque requête. Le compte connecté ne peut pas modifier son propre rôle depuis l'écran.
Le champ de référence de fichier reste textuel : l'API ne téléverse pas de fichiers.

```powershell
npm run build
npm test
```
