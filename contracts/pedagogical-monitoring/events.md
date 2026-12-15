# Contrats d'événements consommés — pedagogical-monitoring-service

Ce document décrit les événements que le service n°3 doit consommateur.
Le `planning-service` n'existe pas encore : les événements sont donc
contractés maintenant, puis testés avec des stubs.

## Principe d'intégration

- Transport : RabbitMQ, selon l'architecture cible.
- Chaque message est enveloppé dans un objet JSON contenant `eventId`,
  `eventType`, `occurredAt`, `correlationId`, `schemaVersion` et `payload`.
- `eventId` est l'identifiant d'idempotence. Un consommateur doit traiter
  une même valeur une seule fois.
- `correlationId` est propagé de bout en bout pour le suivi.
- Le service doit conserver les identifiants d'événements déjà traités
  avant de modifier les tables métier ou les projections.
- En cas de panne du broker, les actions validées restent enregistrées
  côté producteur et les événements sont réémis.

## Stub avant disponibilité du planning-service

Pour développer sans attendre le planning-service :

1. WireMock peut exposer les API de lecture nécessaires au planning
   (séance, groupe, enseignant, période).
2. Un faux publisher d'événements peut produire les quatre types ci-dessous
   dans une file RabbitMQ ou dans un fichier JSON de test.
3. Les tests doivent injecter des `eventId` différents et répéter un même
   `eventId` pour vérifier l'idempotence.

La mise en place réelle de RabbitMQ reste une étape ultérieure.

## Enveloppe commune

```json
{
  "eventId": "8f5aa09c-5737-4af8-8ce7-99983697cbf7",
  "eventType": "SessionHeld",
  "occurredAt": "2026-12-14T10:30:00Z",
  "correlationId": "7bbca231-4897-4d58-a0e8-a5c92d8ca328",
  "schemaVersion": "1",
  "payload": {}
}
```

## SessionHeld

Déclencheur prévu : le planning-service confirme qu'une séance a été tenue.

Payload proposé :

```json
{
  "sessionId": "4adff962-c586-4dc7-8b4f-8c5e99db66a4",
  "elementId": "90ee8673-b9cc-4e9f-b29a-a8919da2877f",
  "teacherUserId": "857ffd73-996b-4bed-bf10-781446ca88db",
  "groupId": "1d6e6de6-8103-4a18-bfcd-a7a7f82c6ec2",
  "periodId": "bc857df3-75ee-4dd3-a4af-f9cf09b22537",
  "heldAt": "2026-12-14T10:30:00Z",
  "durationHours": 2.0
}
```

Effets attendus :

- créer ou mettre à jour le ledger horaire ;
- recalculer les volumes ;
- mettre à jour `dashboard_projection` ;
- déclencher une alerte si le seuil est dépassé, une fois confirmé.

## SessionRescheduled

Déclencheur prévu : le planning-service valide un report de séance.

Payload proposé :

```json
{
  "sessionId": "4adff962-c586-4dc7-8b4f-8c5e99db66a4",
  "elementId": "90ee8673-b9cc-4e9f-b29a-a8919da2877f",
  "teacherUserId": "857ffd73-996b-4bed-bf10-781446ca88db",
  "groupId": "1d6e6de6-8103-4a18-bfcd-a7a7f82c6ec2",
  "periodId": "bc857df3-75ee-4dd3-a4af-f9cf09b22537",
  "oldStartAt": "2026-12-14T10:30:00Z",
  "newStartAt": "2026-12-15T10:30:00Z",
  "reason": "Indisponibilité de la salle"
}
```

Effets attendus :

- créer une notification ciblée ;
- mettre à jour `dashboard_projection` ;
- conserver l'identifiant source pour éviter les doublons.

## CatchUpApproved

Déclencheur prévu : le planning-service valide un rattrapage.

Payload proposé :

```json
{
  "sessionId": "4adff962-c586-4dc7-8b4f-8c5e99db66a4",
  "catchUpProposalId": "ebc4bbd5-05dd-4a37-a9fc-7c9145354577",
  "elementId": "90ee8673-b9cc-4e9f-b29a-a8919da2877f",
  "teacherUserId": "857ffd73-996b-4bed-bf10-781446ca88db",
  "groupId": "1d6e6de6-8103-4a18-bfcd-a7a7f82c6ec2",
  "periodId": "bc857df3-75ee-4dd3-a4af-f9cf09b22537",
  "startAt": "2026-12-16T10:30:00Z",
  "endAt": "2026-12-16T12:30:00Z"
}
```

Effets attendus :

- créer une notification pour l'enseignant et les étudiants du groupe ;
- mettre à jour `dashboard_projection` si elle contient des indicateurs
  de rattrapage ;
- préserver l'idempotence par `eventId`.

## DocumentPublished

Déclencheur prévu : le content-service publie un document.

Payload proposé :

```json
{
  "documentId": "67c40e5e-5154-4abe-a5c9-cf9af1f79cdb",
  "documentVersionId": "a476cd56-535f-4e95-bf42-0da3a0ca5353",
  "elementId": "90ee8673-b9cc-4e9f-b29a-a8919da2877f",
  "groupId": "1d6e6de6-8103-4a18-bfcd-a7a7f82c6ec2",
  "periodId": "bc857df3-75ee-4dd3-a4af-f9cf09b22537",
  "title": "Cours Microservices - chapitre 1",
  "publishedAt": "2026-12-14T11:00:00Z"
}
```

Effets attendus :

- créer une alerte de publication pour les étudiants autorisés ;
- mettre à jour `dashboard_projection` si elle contient un compteur
  de publications ;
- ne pas créer de notification pour un étudiant hors ACL ;
- conserver l'idempotence par `eventId`.

## Contrat des stubs

Un stub doit pouvoir produire les quatre types ci-dessous. Chaque message
doit respecter l'enveloppe commune.

| Stub | Entrée minimale | Sortie |
|---|---|---|
| WireMock planning | URL/params de la séance | JSON de référence de la séance |
| Faux publisher SessionHeld | `eventId`, `correlationId`, payload | Message `SessionHeld` |
| Faux publisher SessionRescheduled | `eventId`, `correlationId`, payload | Message `SessionRescheduled` |
| Faux publisher CatchUpApproved | `eventId`, `correlationId`, payload | Message `CatchUpApproved` |
| Faux publisher DocumentPublished | `eventId`, `correlationId`, payload | Message `DocumentPublished` |

Les stubs sont provisoires : ils ne remplacent pas les contrats
d'intégration définitifs avec planning/content.
