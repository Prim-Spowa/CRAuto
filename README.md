<p align="center">
  <img src="assets/logo.svg" alt="Logo CRAuto" width="96" height="96">
</p>

# CRAuto

Le **compte rendu d'activité mensuel** d'un freelance, préparé à partir de l'historique Git de ses dépôts clients : jours travaillés, commits regroupés par ticket, brouillon à corriger, puis PDF à joindre à la facture.

> Statut : MVP (v0.1.0). Application locale mono-utilisateur, sans authentification : elle n'écoute que sur `127.0.0.1` et ne doit pas être exposée sur un réseau.

## Pourquoi

Reconstituer en fin de mois ce qu'on a fait chaque jour est une corvée, alors que Git en a déjà la trace.

## Ce que fait CRAuto

1. **Déclarer un client** : son nom, vos adresses d'auteur Git, le format de ses tickets et un ou plusieurs dépôts locaux.
2. **Lire l'historique**, sans jamais modifier les dépôts : toutes les branches, seulement vos commits (adresse insensible à la casse), sans les commits de fusion. La date retenue est celle d'écriture du commit (un rebase ne déplace pas le travail), dans le fuseau `Europe/Paris`. Un même commit présent dans deux clones est compté une fois.
3. **Proposer un brouillon** du mois : une ligne par jour et par ticket. Un jour avec au moins un commit compte pour **1 jour**, réparti entre les tickets selon leur nombre de commits (le total d'une journée reste exactement 1,00). Le texte reprend les titres de commits, sans préfixe `feat:`/`fix:` ni répétition du ticket.
4. **Corriger** : date, ticket, texte et durée de chaque ligne ; retirer une ligne ; ajouter une réunion ou une analyse sans commit. Une régénération conserve les lignes corrigées ou ajoutées.
5. **Signaler les doubles comptes** : un jour qui dépasse 1 jour, tous clients confondus, est mis en évidence.
6. **Valider puis exporter en PDF** : tableau, total en jours et zone de signature. Un compte rendu validé est verrouillé tant qu'il n'est pas repassé en brouillon.

## Ce que CRAuto ne fait pas

Git ne dit pas combien de temps a duré un travail : la proposition est un **point de départ à relire**, pas un relevé d'heures. Les jours sans commit n'apparaissent pas tant que vous ne les ajoutez pas. Pas de facturation, pas de montants.

Une ligne retirée réapparaît à la régénération suivante : retirez après avoir généré pour la dernière fois.

## Architecture

```
frontend/  Angular 22         clients, tableau du mois, validation, export
backend/   Spring Boot 3.5    API REST /api, Flyway
           ├─ domain/         répartition des jours, tickets, brouillon (Java pur)
           ├─ git/            lecture des dépôts (JGit)
           └─ pdf/            mise en page (PDFBox)
db         PostgreSQL 16
```

## Prérequis

Java 21, Maven 3.9+, Node.js 22+, Docker (pour PostgreSQL).

## Installation et lancement

### Avec RepoLaunch

Il faut un **JDK 21** ou plus (`winget install --id EclipseAdoptium.Temurin.21.JDK -e`), en plus de Node.js et Docker.
Maven n'est pas à installer : le wrapper du projet (`backend/mvnw`) le télécharge au premier lancement.
Clique sur « Lancer » : RepoLaunch démarre la base, installe le front, puis lance `dev` (interface) et `worker` (API).
L'interface s'ouvre sur http://localhost:4202. L'API peut mettre un peu plus de temps à répondre au premier lancement.

L'API lit les dépôts Git situés sous le dossier qui contient CRAuto. Pour en choisir un autre, renseigne `REPOS_ROOT` dans `.env`.

### À la main

```bash
git clone https://github.com/Prim-Spowa/CRAuto.git
cd CRAuto
docker compose up -d                              # base de données

cd backend
REPOS_ROOT=$HOME/projets mvn spring-boot:run      # API sur http://127.0.0.1:8082

# dans un second terminal
cd frontend
npm ci
npm start                                         # interface sur http://localhost:4202
```

Sous PowerShell : `$env:REPOS_ROOT="C:\projets"; mvn spring-boot:run`.

| Variable | Rôle | Défaut |
|---|---|---|
| `REPOS_ROOT` | dossier contenant vos dépôts ; rien en dehors n'est lu | dossier personnel |
| `CRAUTO_ZONE` | fuseau horaire des journées | `Europe/Paris` |
| `PORT` | port de l'API | `8082` |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | base PostgreSQL | valeurs de `docker-compose.yml` |

Les chemins de dépôts sont relatifs à `REPOS_ROOT` (ou absolus, mais situés dessous).

## Utilisation

1. **+ Nouveau client** : nom, adresses Git (`git config user.email` dans le dépôt donne la vôtre), chemins des dépôts.
2. Choisir le mois (le mois précédent est proposé), puis **Générer le brouillon**.
3. Relire, corriger et **Enregistrer** chaque ligne modifiée.
4. **Valider**, puis **Exporter en PDF**.

Format de ticket par défaut : `ABC-12` ou `#34`.

## API

| Méthode | Route | Rôle |
|---|---|---|
| GET, POST | `/api/clients` | lister, créer |
| PUT, DELETE | `/api/clients/{id}` | modifier, supprimer |
| GET | `/api/reports?clientId=1&month=2026-11` | lire un compte rendu |
| POST | `/api/reports` | générer ou régénérer |
| POST | `/api/reports/{id}/lines` | ajouter une ligne |
| PUT, DELETE | `/api/reports/{id}/lines/{lineId}` | corriger, retirer |
| PUT | `/api/reports/{id}/status` | valider ou repasser en brouillon |
| GET | `/api/reports/{id}/pdf` | PDF (compte rendu validé) |

## Tests

```bash
docker compose up -d && mvn -f backend/pom.xml verify   # JUnit, dont un parcours complet sur PostgreSQL
cd frontend && npx ng test --watch=false                # tests unitaires Angular
npm run e2e                                             # Cypress (API simulée)
```

Documentation du projet : [`docs/`](docs/).
