# Cahier des charges

## Périmètre inclus
- F1 Gestion des clients et de leurs dépôts.
- F2 Lecture des commits d'un mois et brouillon par jour et par ticket.
- F3 Correction, ajout et suppression de lignes ; conservation à la régénération.
- F4 Signalement des jours comptés plus d'une fois.
- F5 Validation et export PDF.

## Exclu
Authentification, hébergement en ligne, facturation, import GitHub/GitLab, reformulation par IA, envoi par e-mail.

## Contraintes
Dépôts en lecture seule, limités à `REPOS_ROOT` ; écoute sur la machine locale uniquement.

## Critères de succès
Le parcours générer → corriger → valider → PDF est couvert par un test d'intégration.
