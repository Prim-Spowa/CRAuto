# Documentation

Le guide utilisateur est dans le [README](../README.md).

## Maintenance
- **Règle de calcul** : `ReportGenerator` (domaine), seule à modifier pour changer la répartition des jours.
- **Schéma** : ajouter une migration `V2__…sql` ; Hibernate ne fait que valider le schéma.
- **Verrouillage** : toutes les écritures passent par `ReportService.requireDraft`.
- **Sécurité** : `GitHistoryReader.resolve` confine la lecture à `REPOS_ROOT` ; `LocalHostFilter` refuse un autre nom d'hôte ; les changements d'état utilisent PUT/DELETE/JSON, donc soumis à CORS (aucune origine n'est autorisée).
- **PDF** : polices standard PDF (Latin-1) ; les autres caractères deviennent `?`.

## Limites connues
- Au-delà du dossier autorisé, aucun contrôle d'accès : ne pas exposer l'API.
- Les lignes modifiées s'enregistrent une par une ; une ligne non enregistrée n'est pas dans le PDF.
- Une ligne retirée revient à la régénération.
