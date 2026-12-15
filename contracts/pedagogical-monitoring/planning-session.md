# Contrat de lecture d'une séance — planning

Ce fichier décrit la réponse attendue pour le client REST du
`pedagogical-monitoring-service`. Le planning-service n'existe pas encore ;
le contrat est utilisé par l'implémentation REST et par le profil
`local-stub`.

## Endpoint

```http
GET /internal/sessions/{sessionId}
X-Internal-Key: <INTERNAL_API_KEY>
```

L'URL de base est configurable avec `PLANNING_BASE_URL`.

## Réponse JSON

```json
{
  "id": "4adff962-c586-4dc7-8b4f-8c5e99db66a4",
  "groupId": "1d6e6de6-8103-4a18-bfcd-a7a7f82c6ec2",
  "teacherUserId": "857ffd73-996b-4bed-bf10-781446ca88db",
  "elementId": "90ee8673-b9cc-4e9f-b29a-a8919da2877f",
  "periodId": "bc857df3-75ee-4dd3-a4af-f9cf09b22537",
  "startAt": "2026-12-14T10:30:00Z",
  "endAt": "2026-12-14T12:30:00Z",
  "status": "CONFIRMED"
}
```

Tous les champs sont obligatoires dans le contrat de cette étape.

| Champ | Type | Sens |
|---|---|---|
| `id` | UUID | Identifiant de la séance |
| `groupId` | UUID | Groupe concerné |
| `teacherUserId` | UUID | Enseignant responsable |
| `elementId` | UUID | Élément enseigné |
| `periodId` | UUID | Période académique |
| `startAt` | ISO-8601 UTC | Début de séance |
| `endAt` | ISO-8601 UTC | Fin de séance |
| `status` | string | Statut planning ; valeur exacte à confirmer |

## Profil local-stub

Avec `SPRING_PROFILES_ACTIVE=local-stub`, aucune requête HTTP planning
n'est effectuée. Une séance factice est construite à partir des variables :

- `PLANNING_STUB_SESSION_ID`
- `PLANNING_STUB_GROUP_ID`
- `PLANNING_STUB_TEACHER_USER_ID`
- `PLANNING_STUB_ELEMENT_ID`
- `PLANNING_STUB_PERIOD_ID`
- `PLANNING_STUB_START_AT`
- `PLANNING_STUB_END_AT`
- `PLANNING_STUB_STATUS`

Une demande pour un autre `sessionId` retourne une séance introuvable.
