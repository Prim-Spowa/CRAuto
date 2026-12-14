# User stories

## US1 (Must) Déclarer un client
En tant que freelance, je veux associer des dépôts à un client, afin de séparer les comptes rendus.
```gherkin
Étant donné un chemin hors du dossier autorisé
Quand j'enregistre le client
Alors l'enregistrement est refusé
```

## US2 (Must) Générer le brouillon
En tant que freelance, je veux un brouillon tiré de mes commits, afin de ne pas partir de zéro.
```gherkin
Étant donné trois commits sur trois tickets le même jour
Quand je génère le mois
Alors j'obtiens trois lignes dont le total fait 1,00 jour
```

## US3 (Must) Corriger
```gherkin
Étant donné une ligne corrigée
Quand je régénère
Alors ma correction est conservée et n'est pas doublée
```

## US4 (Must) Exporter
```gherkin
Étant donné un compte rendu en brouillon
Quand je demande le PDF
Alors il est refusé tant que je n'ai pas validé
```

## US5 (Should) Éviter les doubles comptes
```gherkin
Étant donné le même jour chez deux clients
Quand le total dépasse 1 jour
Alors il est signalé
```
