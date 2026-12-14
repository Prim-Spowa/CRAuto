# Recueil du besoin

**Problème.** Préparer chaque mois le compte rendu d'activité d'une mission est long et répétitif.
**Utilisateur.** Un développeur freelance avec un ou plusieurs clients.
**Objectif.** Partir de l'historique Git, corriger, exporter un PDF à joindre à la facture.
**Contraintes.** Spring Boot, JGit, Angular, PostgreSQL, JUnit 5, Cypress.
**Succès.** Obtenir le PDF d'un mois en quelques minutes à partir de dépôts locaux.

Source : top 3 du Dojo quotidien du 10/12, idée notée « J'aime ».

## Hypothèses (non confirmées)
- Utilisation locale, un seul utilisateur, sans authentification.
- Un jour avec commit = 1 jour, ajustable à la main.
- Dépôts déjà clonés sur la machine.
- Unité : le jour (pas l'heure), sans montants.
- Le PDF n'a pas de modèle imposé.
