# ELN Backend — Cahier de laboratoire électronique

API REST (Spring Boot 4, Java 25, PostgreSQL) pour gérer des échantillons, leurs étapes de procédé
et leurs résultats de caractérisation, avec authentification JWT et droits par rôle.

Le modèle de données est décrit dans [MODELE_DONNEES.md](MODELE_DONNEES.md).

## Sommaire

1. [Prérequis](#prérequis)
2. [Configuration](#configuration)
3. [Migrations de base de données (Flyway)](#migrations-de-base-de-données-flyway)
4. [Démarrage avec Docker Compose](#démarrage-avec-docker-compose)
5. [Démarrage en développement (IntelliJ / Maven)](#démarrage-en-développement-intellij--maven)
6. [Créer un compte ADMIN](#créer-un-compte-admin)
7. [Tester avec curl](#tester-avec-curl)
8. [Endpoints, rôles et droits](#endpoints-rôles-et-droits)
9. [Tests Postman](#tests-postman)
10. [Tests automatisés et couverture](#tests-automatisés-et-couverture)
11. [Intégration continue](#intégration-continue)
12. [Dépannage](#dépannage)
13. [Production](#production)
14. [Ce qui est fait](#ce-qui-est-fait)
15. [Prochaines étapes](#prochaines-étapes)

## Prérequis

- Java 25
- Maven : le wrapper `mvnw` / `mvnw.cmd` fourni dans le projet suffit
- Node.js 22.12+ et npm pour le frontend Angular
- Docker (PostgreSQL, tests d'intégration avec Testcontainers, déploiement)

## Configuration

L'application lit ses secrets dans des variables d'environnement. **Aucun secret n'est versionné.**

| Variable | Obligatoire | Description |
|---|---|---|
| `DB_PASSWORD` | oui | Mot de passe PostgreSQL de l'utilisateur `eln_user` |
| `JWT_SECRET` | oui | Clé de signature des tokens, **32 caractères minimum** |
| `CORS_ALLOWED_ORIGINS` | oui avec Docker/profil `prod` | Origines du frontend autorisées, séparées par des virgules |
| `DB_URL` | non | URL JDBC. Défaut : `jdbc:postgresql://127.0.0.1:5434/eln_db` |
| `DB_USER` | non | Utilisateur de la base. Défaut : `eln_user` |
| `SPRING_PROFILES_ACTIVE` | non | `prod` dans Docker Compose |

### Fichier `.env` (Docker Compose)

Copier le modèle, puis remplacer les valeurs d'exemple par des valeurs adaptées à l'environnement.
En production, `CORS_ALLOWED_ORIGINS` doit contenir l'origine HTTPS réelle du frontend ; l'API
refuse maintenant de démarrer avec une origine par défaut implicite.

```bash
cp .env.example .env
```

Pour restaurer le profil après un rechargement de page, envoyer le token stocké :

```bash
curl http://localhost:8081/api/auth/me -H "Authorization: Bearer $TOKEN"
```

Cette route renvoie `userId`, `email`, `nom` et le rôle courant (relu depuis la base). Un token
absent, invalide ou expiré reçoit `401`.

```
DB_PASSWORD=un-mot-de-passe-solide
JWT_SECRET=une-longue-chaine-aleatoire-de-48-caracteres-minimum
```

Le fichier `.env` est ignoré par Git. Ne jamais le commiter. Il est lu par Docker Compose,
**pas par IntelliJ** (voir la section développement).

Pour générer une clé JWT :

```bash
openssl rand -base64 48
```

PowerShell :

```powershell
[Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }) -as [byte[]])
```

## Migrations de base de données (Flyway)

Le schéma de la base est géré par Flyway. Hibernate ne modifie plus la base.

- Les scripts sont dans `src/main/resources/db/migration`.
- Le schéma initial est dans `V1__initial_schema.sql` (les 4 tables).
- Nom d'un nouveau script : `V2__description.sql`, `V3__description.sql`, etc.
- **Ne jamais modifier un script déjà appliqué.** Créer un nouveau script à la place.
- Au démarrage de l'application, Flyway applique les scripts manquants.
- Flyway crée lui-même la table `flyway_schema_history`. Elle ne doit **pas** apparaître dans
  les scripts.
- Les tests d'intégration (Testcontainers) appliquent aussi les migrations sur une base vide.
  Ils vérifient donc que les scripts sont corrects.

Dans les logs, une migration réussie ressemble à ceci :

```
Migrating schema "public" to version "1 - initial schema"
Successfully applied 1 migration to schema "public", now at version v1
```

## Démarrage avec Docker Compose

```bash
docker compose up --build -d
docker compose logs -f app
```

Attendre la ligne `Started ElnBackendApplication` (10 à 20 secondes). L'API répond sur
`http://localhost:8081`.

Vérification rapide : cette requête doit renvoyer `401` (aucun token fourni).

```bash
curl -i http://localhost:8081/api/echantillons/mine
```

Services démarrés :

| Service | Conteneur | Port hôte |
|---|---|---|
| API Spring Boot | `eln_backend` | `8081` |
| PostgreSQL 16 | `eln_postgres` | `127.0.0.1:5434` (développement local uniquement) |

Commandes utiles :

```bash
docker compose ps -a          # état des conteneurs
docker compose down           # arrêter (données conservées)
docker compose down -v        # arrêter ET effacer la base
```

> **Important** : si le volume PostgreSQL existe déjà avec un autre mot de passe, la connexion échoue
> (`password authentication failed`). PostgreSQL ne change jamais le mot de passe d'un volume existant.
> Après tout changement de `DB_PASSWORD`, faire `docker compose down -v`.

Le port PostgreSQL est publié uniquement sur `127.0.0.1` par `docker-compose.override.yml` pour
faciliter le développement local. En production, démarrer uniquement le fichier de base, sans l'override :

```bash
docker compose -f docker-compose.yml up --build -d
```

Le conteneur applicatif continuera à joindre PostgreSQL via le réseau Docker interne ; aucun port
PostgreSQL ne sera publié sur l'hôte.

## Démarrage en développement (IntelliJ / Maven)

Lancer uniquement la base dans Docker (le fichier `.env` doit exister, voir plus haut) :

```bash
docker compose up -d postgres
```

Définir ensuite les variables d'environnement pour l'application :

- **IntelliJ** : Run → Edit Configurations → Environment variables :
  `DB_PASSWORD=...;JWT_SECRET=...` (mêmes valeurs que dans `.env`)
- **Ligne de commande** (Linux/macOS) :

```bash
export DB_PASSWORD='votre-mot-de-passe'
export JWT_SECRET='votre-cle-secrete-longue-et-aleatoire'
./mvnw spring-boot:run
```

- **PowerShell** :

```powershell
$env:DB_PASSWORD = "votre-mot-de-passe"
$env:JWT_SECRET = "votre-cle-secrete-longue-et-aleatoire"
.\mvnw.cmd spring-boot:run
```

L'API démarre sur `http://localhost:8081` et se connecte à la base sur `127.0.0.1:5434`.
Flyway crée les tables au premier démarrage.

> Ne pas lancer en même temps le conteneur `app` et l'application depuis l'IDE : les deux utiliseraient
> le port 8081.

## Démarrage du frontend Angular

Démarrer l'API sur le port `8081`, puis dans un autre terminal :

```powershell
cd frontend
npm install
npm start
```

Le frontend est disponible sur `http://localhost:4200`. Son proxy de développement relaie les
requêtes `/api` vers Spring Boot. Le premier écran permet de s'inscrire ou se connecter, puis de
consulter les échantillons autorisés par son rôle et d'en créer. Chaque fiche affiche sa description,
son historique de procédé et ses résultats de caractérisation; les utilisateurs autorisés peuvent
ajouter des étapes et des mesures. Le champ de référence du fichier brut reste textuel : aucun fichier
n'est téléversé. Les administrateurs disposent d'un écran protégé pour lister les comptes et modifier
les rôles; le backend vérifie également les autorisations sur chaque requête.

## Créer un compte ADMIN

L'inscription crée toujours un `TECHNICIEN` : le rôle demandé par le client est ignoré. Seul un `ADMIN`
peut changer le rôle d'un utilisateur. Le **premier** ADMIN doit donc être promu directement en base :

1. Créer le compte via `POST /api/auth/register` (voir ci-dessous).
2. Le promouvoir :

```bash
docker compose exec postgres psql -U eln_user -d eln_db -c \
  "UPDATE utilisateurs SET role='ADMIN' WHERE email='admin@labo.fr';"
```

Un `down -v` efface la base : il faut alors refaire ces deux étapes.

Ensuite, cet ADMIN peut promouvoir les autres utilisateurs :

```
GET   /api/admin/utilisateurs              → liste paginée (id, email, nom, rôle)
PATCH /api/admin/utilisateurs/{id}/role     {"role": "CHERCHEUR"}     → 204
```

## Tester avec curl

Les exemples utilisent la syntaxe Bash (Linux, macOS, Git Bash). Sous PowerShell ou `cmd`, utiliser
Postman (voir plus bas).

### 1. Créer un compte

```bash
curl -X POST http://localhost:8081/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"moi@labo.fr","motDePasse":"motdepasse123","nom":"Mohamed"}'
```

La réponse (`201`) contient un `token` JWT, valable 24 h, et le rôle `TECHNICIEN`.
Elle inclut également `expiresAt`, l'instant d'expiration du token au format ISO-8601.

### 2. Se connecter

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"moi@labo.fr","motDePasse":"motdepasse123"}'
```

### 3. Créer un échantillon

```bash
TOKEN="collez_le_token_ici"

curl -X POST http://localhost:8081/api/echantillons \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"reference":"SIC-2026-001","materiau":"SiC","description":"Test decoupe laser"}'
```

### 4. Ajouter une étape de procédé

```bash
curl -X POST http://localhost:8081/api/echantillons/1/etapes \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"type":"GRAVURE_PLASMA","dateExecution":"2026-09-19T10:00:00","pressionMbar":0.05,"puissancePlasmaWatts":150,"dureeMinutes":12}'
```

### 5. Ajouter un résultat de caractérisation

```bash
curl -X POST http://localhost:8081/api/echantillons/1/resultats \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"type":"EPAISSEUR","dateMesure":"2026-09-19T14:00:00","valeur":250.5,"unite":"nm"}'
```

### 6. Consulter ses échantillons

```bash
curl http://localhost:8081/api/echantillons/mine -H "Authorization: Bearer $TOKEN"
```

### 7. Consulter le détail d'un échantillon

```bash
curl http://localhost:8081/api/echantillons/1 -H "Authorization: Bearer $TOKEN"
```

## Endpoints, rôles et droits

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| GET | `/api/auth/me` | Authentifié (profil et rôle actuels) |
| POST | `/api/echantillons` | Authentifié |
| GET | `/api/echantillons/mine` | Authentifié (ses propres échantillons) |
| GET | `/api/echantillons/{id}` | Propriétaire, CHERCHEUR ou ADMIN |
| POST | `/api/echantillons/{id}/etapes` | Propriétaire, CHERCHEUR ou ADMIN |
| POST | `/api/echantillons/{id}/resultats` | Propriétaire, CHERCHEUR ou ADMIN |
| GET | `/api/echantillons` | CHERCHEUR ou ADMIN |
| DELETE | `/api/echantillons/{id}` | ADMIN uniquement |
| GET | `/api/admin/utilisateurs` | ADMIN uniquement |
| PATCH | `/api/admin/utilisateurs/{id}/role` | ADMIN uniquement |

Les endpoints de liste `GET /api/echantillons`, `GET /api/echantillons/mine` et
`GET /api/admin/utilisateurs` sont paginés :
`page` commence à `0`, `size` vaut `20` par défaut et est plafonné à `100`. Les réponses suivent le
format stable Spring `PagedModel`, avec les éléments dans `content` et les métadonnées sous `page`
(`number`, `size`, `totalElements`, `totalPages`, etc.). Le tri par défaut est `dateCreation`
décroissant pour les échantillons et `id` croissant pour les utilisateurs. La liste admin expose
uniquement l'identifiant, l'email, le nom et le rôle de chaque utilisateur.

| Rôle | Droits |
|---|---|
| `TECHNICIEN` | Crée et consulte uniquement ses propres échantillons, y ajoute étapes et résultats |
| `CHERCHEUR` | Consulte tous les échantillons et peut y ajouter des étapes et des résultats. Ne peut pas supprimer |
| `ADMIN` | Consulte toutes les listes, accède aux échantillons, ajoute étapes et résultats, supprime les échantillons et gère les rôles |

### Périmètre fonctionnel du MVP

Le frontend peut inscrire et connecter les utilisateurs, créer des échantillons, consulter les
échantillons autorisés selon le rôle, puis ajouter des étapes de procédé et des résultats de
caractérisation. La suppression reste réservée à l'ADMIN.

Ne sont pas inclus dans le MVP : la modification d'un échantillon ou de ses données, la recherche
et les filtres, ainsi que l'envoi ou le téléchargement de fichiers. Le champ
`cheminFichierBrut` est une simple référence textuelle ; il ne stocke ni ne transmet de fichier.
Toute extension de ce périmètre nécessitera une évolution explicite de l'API.

Le contrôle d'accès est appliqué à deux niveaux : HTTP (`SecurityConfig`) et métier (`EchantillonService`).
Le rôle est **relu en base à chaque requête** : il n'est jamais lu dans le token, donc un changement de
rôle s'applique immédiatement, sans nouveau token.

### Codes de réponse d'erreur

| Code | Cas |
|---|---|
| 400 | Corps invalide, validation échouée (clé `erreurs`), paramètre de mauvais type |
| 401 | Token absent, invalide, expiré, falsifié ; mauvais identifiants |
| 403 | Rôle insuffisant ou échantillon d'un autre utilisateur |
| 404 | Ressource ou URL inexistante |
| 405 / 415 | Méthode HTTP ou type de contenu non supporté |
| 409 | Email ou référence d'échantillon déjà utilisé |

Toutes les erreurs partagent le même format JSON : `timestamp`, `status`, `error`, `message`.
Les champs stockés dans des colonnes `VARCHAR(255)` sont limités à 255 caractères et les valeurs
fournies pour `dureeMinutes` et `pressionMbar` doivent être strictement positives ; une valeur
invalide est rejetée avec un `400` et la clé `erreurs`.

## Tests Postman

Fichiers dans le dossier `Postman/` :

- `eln-collection.postman_collection.json` : 49 requêtes, 64 assertions
- `eln-docker.postman_environment.json` : environnement avec `baseUrl`

Procédure en local :

1. Importer les deux fichiers dans Postman et choisir l'environnement **ELN - Docker**.
2. Démarrer l'application (Docker Compose).
3. Lancer la collection une première fois avec le **Collection Runner**. Elle crée le compte
   `admin@labo.fr`. La requête `0b` échoue, car ce compte n'est pas encore ADMIN.
4. Promouvoir `admin@labo.fr` en ADMIN (voir [Créer un compte ADMIN](#créer-un-compte-admin)).
5. Relancer la collection en entier, dans l'ordre. Les requêtes dépendent les unes des autres.

La collection couvre : inscription et connexion, rôle forcé à l'inscription, droits par rôle et par
propriétaire, sécurité JWT (token absent, invalide, falsifié, schéma incorrect), gestion des erreurs
(404, 400, 405, 415), suppression réservée à l'ADMIN.

Ligne de commande (Newman) :

```bash
npm install -g newman
newman run Postman/eln-collection.postman_collection.json \
  -e Postman/eln-docker.postman_environment.json
```

Dans la CI, Newman est exécuté automatiquement. Le compte ADMIN est créé et promu sans action
manuelle (voir [Intégration continue](#intégration-continue)).

## Tests automatisés et couverture

```bash
./mvnw verify
```

Les tests d'intégration (JUnit 5 + Testcontainers PostgreSQL) **nécessitent Docker**. Un seul conteneur
PostgreSQL est démarré pour toute la série de tests. Le schéma est créé par les migrations Flyway.
Ils couvrent l'authentification, les rôles, le contrôle d'accès par propriétaire, les doublons (409) et
la gestion des erreurs, en plus des tests unitaires du filtre JWT, du service JWT, du service métier et
du gestionnaire d'exceptions.

Les tests utilisent le profil `test` et une base jetable : aucun secret réel n'est nécessaire.

### Couverture JaCoCo

Le rapport est généré par `mvn verify` :

```
target/site/jacoco/index.html
```

Le build **échoue** si la couverture passe sous **90 %** (instructions) ou **90 %** (branches).
Les DTO, les modèles et la classe principale sont exclus du calcul. Pour baisser un seuil, modifier
l'exécution `check` du plugin JaCoCo dans `pom.xml`, en connaissance de cause.

## Intégration continue

Le workflow `.github/workflows/backend-ci.yml` s'exécute à chaque push et pull request :

1. **`test`** : compilation, tests, seuil de couverture JaCoCo, rapport de tests, publication du rapport
   JaCoCo en artefact (onglet *Actions*, section *Artifacts*).
2. **`docker`** : construction de l'image Docker, uniquement si `test` est au vert.
3. **`newman`** : démarre l'application, crée le compte ADMIN automatiquement et exécute la collection
   Postman.

Les secrets de la CI sont des valeurs factices, déclarées dans le workflow.

## Dépannage

| Symptôme | Cause et solution |
|---|---|
| `curl: (52) Empty reply from server` ou `(7) Failed to connect` juste après `docker compose up` | L'application démarre encore (10 à 20 s). Attendre `Started ElnBackendApplication` dans `docker compose logs -f app`. |
| Conteneur `eln_backend` en `Restarting` | `docker compose logs app --tail 100` puis chercher `APPLICATION FAILED TO START` ou le dernier `Caused by:`. |
| `Unable to determine Dialect without JDBC metadata` | La base est injoignable. Chercher `password authentication failed` dans les logs plus haut : faire `docker compose down -v`. |
| `password authentication failed for user "eln_user"` | Le volume PostgreSQL date d'un autre mot de passe. `docker compose down -v` puis relancer. |
| `no main manifest attribute, in app.jar` | Le plugin `spring-boot-maven-plugin` manque dans `pom.xml`. |
| `Could not resolve placeholder 'JWT_SECRET'` | Variable absente : vérifier `.env` (Docker) ou la configuration d'exécution IntelliJ. |
| `WeakKeyException` | `JWT_SECRET` fait moins de 32 caractères. |
| `Port 8081 was already in use` | Une autre instance tourne (IDE ou conteneur). L'arrêter. |
| `Failed to configure a DataSource` | PostgreSQL n'est pas lancé ou le port est incorrect : `docker ps`, puis vérifier `DB_URL`. |
| `MalformedInputException` pendant le build Maven | Un fichier de `src/main/resources` n'est pas en UTF-8. Le convertir (IntelliJ : barre d'état → encodage → Convert → UTF-8). |
| Tests : `Could not find a valid Docker environment` | Docker n'est pas démarré. |
| Erreurs Lombok à la compilation | Vérifier que `pom.xml` déclare Lombok dans `annotationProcessorPaths` de `maven-compiler-plugin`. |
| `relation "flyway_schema_history" already exists` | Le script `V1` contient la table de Flyway. Supprimer de ce script le `CREATE TABLE`, le `ALTER TABLE` et le `CREATE INDEX` de `flyway_schema_history`. Pour un nouveau dump, ajouter `--exclude-table=flyway_schema_history` à `pg_dump`. |
| `No migrations found` dans les logs Flyway | Le dossier `src/main/resources/db/migration` est vide ou absent de l'image. Vérifier les scripts, puis reconstruire : `docker compose up --build -d`. |
| `Migration checksum mismatch` | Un script déjà appliqué a été modifié. Remettre le script d'origine et créer un nouveau script `V<n>`. En développement seulement : `docker compose down -v`. |

## Production

Points à traiter avant une mise en production réelle :

- Utiliser des secrets générés et stockés hors du dépôt (gestionnaire de secrets de l'hébergeur).
- Retirer la publication du port `5434` de PostgreSQL dans `docker-compose.yml`.
- Garder `spring.jpa.hibernate.ddl-auto=validate` (ou `none`). Seul Flyway modifie le schéma.
- Base de production déjà existante (créée avant Flyway) : ajouter
  `spring.flyway.baseline-on-migrate=true` et `spring.flyway.baseline-version=1`,
  pour que Flyway ne recrée pas les tables.
- Placer l'API derrière un proxy HTTPS (le token circule dans un header).
- Ne jamais créer de compte ADMIN avec un mot de passe par défaut.

## Ce qui est fait

- Modèle de données (4 entités JPA) : voir [MODELE_DONNEES.md](MODELE_DONNEES.md)
- Repositories Spring Data JPA
- DTO : les entités JPA ne sont jamais exposées directement dans l'API
- Service métier avec contrôle d'accès par rôle et propriétaire
- Contrôleur REST `EchantillonController` (création, consultation, suppression ADMIN et ajout de sous-ressources étapes/résultats)
- Gestion d'erreurs centralisée (`GlobalExceptionHandler`), réponses JSON homogènes
- Authentification JWT complète : inscription, connexion, filtre de vérification, endpoints protégés
- Secrets externalisés par variables d'environnement
- Migrations de base de données avec Flyway (`src/main/resources/db/migration`)
- Tests d'intégration et unitaires, couverture JaCoCo avec seuil à 90 %
- Collection Postman de bout en bout
- Frontend Angular initial : authentification, liste paginée des échantillons et création
- Dockerfile, Docker Compose et pipeline GitHub Actions
- Collection Postman exécutée dans la CI avec Newman, avec création automatique du compte ADMIN

## Prochaines étapes

- Améliorer le parcours frontend à partir des retours d'utilisation
