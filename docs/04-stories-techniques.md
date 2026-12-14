# Stories techniques

**Stack** : celle du top 3 (Spring Boot 3.5 / Java 21, JGit, Angular 22, PostgreSQL 16), PDFBox pour le PDF.

| Story | Modules | Definition of Done |
|---|---|---|
| T1 Domaine (US2, US5) | `domain/` | Java pur, testé : répartition exacte, fuseau, doublons |
| T2 Git (US1, US2) | `git/` | toutes les branches, confinement à la racine, test sur un dépôt temporaire |
| T3 API et base (US1 à US5) | `model/`, `repo/`, `service/`, `web/` | migration Flyway, parcours testé sur PostgreSQL |
| T4 PDF (US4) | `pdf/` | plusieurs pages, caractères non pris en charge remplacés |
| T5 Interface | `frontend/` | Vitest et un test Cypress |
