# Décisions ouvertes — pedagogical-monitoring-service

Ce fichier sépare les décisions à confirmer par l'école des propositions
de mise en œuvre. Rien ici n'est considéré comme une règle définitive.

## Propositions techniques de l'assistant

Ces choix sont proposés pour démarrer, mais doivent être validés par l'équipe.

| Sujet | Proposition | Statut |
|---|---|---|
| Port local du service | `8083` | **PROPOSITION — à confirmer** |
| Version API | `v1` | **PROPOSITION — à confirmer** |
| Version des événements | `schemaVersion: "1"` | **PROPOSITION — à confirmer** |
| Statut d'absence | `PRESENT`, `ABSENT` | **PROPOSITION — à confirmer** |
| Statut de justificatif | `PENDING`, `APPROVED`, `REJECTED` | **PROPOSITION — à confirmer** |
| Statut de volume | `ON_TRACK`, `AT_RISK`, `OVER_TARGET` | **PROPOSITION — à confirmer** |
| Types de notification | `SESSION_RESCHEDULED`, `CATCH_UP_APPROVED`, `ABSENCE`, `DOCUMENT_PUBLISHED`, `HOUR_THRESHOLD` | **PROPOSITION — à confirmer** |

## Règles à confirmer par l'école

### Calcul des heures réalisées

Questions :

- Une séance tenue compte-t-elle exactement de sa durée prévue ?
- Une séance annulée compte-t-elle zéro heure ?
- Une séance reportée conserve-t-elle ses heures sur l'ancien créneau ?
- Une séance de rattrapage compte-t-elle dans le volume cible ?
- Les séances partielles sont-elles arrondies, et à quelle unité ?
- Les heures sont-elles calculées par élément, enseignant, groupe ou
  combinaison de ces dimensions ?
- Une séance peut-elle être confirmée plusieurs fois ?

Valeur par défaut proposée, à confirmer :

- utiliser `durationHours` de `SessionHeld` ;
- compter uniquement les séances avec statut tenu/confirmé ;
- ajouter les heures au ledger une seule fois grâce à `eventId`.

### Seuils de dépassement et de retard

Questions :

- Quel pourcentage déclenche une alerte de retard ?
- Quel pourcentage déclenche une alerte de dépassement ?
- Les seuils sont-ils identiques pour CM, TD et TP ?
- Les seuils varient-ils selon l'élément, la période ou la filière ?
- À quel moment une alerte doit-elle être envoyée ?
- Une alerte est-elle envoyée une fois ou à chaque mise à jour ?

Valeurs par défaut proposées, à confirmer :

- retard : `réalisé < 80 %` du prévu à la date de contrôle ;
- dépassement : `réalisé > 100 %` du prévu ;
- état `AT_RISK` entre 80 % et 100 % ;
- une alerte par événement et par seuil franchi.

### Statuts d'absence

Questions :

- Les statuts sont-ils seulement `PRESENT`/`ABSENT` ?
- Existe-t-il un statut `JUSTIFIED`, `LATE`, `EXCUSED` ou `UNKNOWN` ?
- Le professeur peut-il saisir une absence avant la fin de séance ?
- Peut-on modifier une absence après clôture de la séance ?
- Une absence doit-elle être créée pour tous les étudiants ou seulement
  pour les absents ?

Valeur par défaut proposée, à confirmer :

- `PRESENT` ou `ABSENT` ;
- une ligne unique par `(sessionId, studentUserId)` ;
- toute modification conserve un historique.

### Statut et validation du justificatif

Questions :

- Qui peut déposer un justificatif ?
- Qui peut l'approuver ou le refuser ?
- Le justificatif transforme-t-il l'absence en « justifiée » ?
- Un justificatif peut-il être révisé après approbation ?
- Le document est-il stocké dans le content-service ou seulement référencé ?
- Quelle durée de conservation est requise ?

Valeur par défaut proposée, à confirmer :

- statuts `PENDING`, `APPROVED`, `REJECTED` ;
- l'étudiant soumet ;
- l'enseignant ou le chef de filière valide selon les droits à définir ;
- le justificatif est une référence, pas le stockage du fichier.

## Règles de périmètre à confirmer

### Décision temporaire pour l'étape absences

- Pour l'instant, `CHEF_DEPARTEMENT`, `CHEF_FILIERE` et `ADMIN`
  reçoivent `403` sur les endpoints d'absence.
- Cette restriction est temporaire : le périmètre exact de consultation
  et de modification doit être confirmé par l'école.
- `ENSEIGNANT` est autorisé uniquement pour ses séances.
- `ETUDIANT` est autorisé uniquement pour ses propres absences.

- Un enseignant peut-il consulter toutes les absences de sa filière ou
  uniquement celles de ses séances ?
- Un chef de filière peut-il modifier les absences ?
- Un étudiant peut-il voir les absences de ses camarades ?
- Un chef de département peut-il consulter les justifications ?
- La progression est-elle visible par tous les étudiants du groupe ?
- Les notifications sont-elles ciblées par utilisateur, groupe ou filière ?

## Contrats à confirmer avec les autres services

- Planning : noms exacts des événements, champs de séance, statut de tenue,
  politique de réémission et durée réelle.
- Content : payload exact de `DocumentPublished`, ACL courante et audience
  autorisée pour les alertes de publication.
- Administration-academic : réponse exacte des endpoints internes, droits
  des chefs de département/filière et informations de groupe.
- Équipe infrastructure : nom des exchanges/queues, DLQ, retry et
  stratégie de partitionnement.

## Décisions déjà imposées par le cahier

Ces règles ne sont pas proposées :

- exactement deux périodes par semestre ;
- élément relié à un module ;
- affectation élément/enseignant/groupe/période ;
- volumes réalisés calculés sur les séances effectivement tenues et validées ;
- absence de doublon étudiant-séance ;
- traçabilité des modifications ;
- notifications ciblées, statut lu/non lu ;
- dashboard filtré par droits et période ;
- aucun accès direct aux tables d'un autre service.
