# ms-reward — GreenCampus

Microservice de gamification du projet **GreenCampus** (Phase 1 : cahier des charges et architecture).
Il consomme l'événement Kafka `TreePlanted` publié par `ms-campaign`, calcule les points des bénévoles,
attribue les badges et expose les API de consultation et de classement.

| Élément | Valeur |
|---|---|
| Responsable | Membre 4 (ms-reward + intégration) |
| Spring Boot | 4.1.1 |
| Java | 21 |
| Spring Cloud | 2025.1.3 (Eureka client) |
| Base de données | `reward_db` (PostgreSQL en Docker, H2 en local/test) |
| Port | `8084` |
| Broker Kafka | `localhost:9092` (conteneur `kafka:9092`) |
| Topic consommé | `tree-planted` (groupe `ms-reward`) |

---

## 1. Rôle du service dans l'architecture

```
ms-campaign --(Kafka : TreePlanted)--> ms-reward --(JPA)--> reward_db
                                           ^
Client --> API Gateway --> Eureka --> ms-reward (GET /rewards/**, GET /badges/**)
```

- **Appels sortants** : aucun (aucun OpenFeign) — `ms-reward` ne dépend d'aucun autre microservice.
- **Entrée asynchrone** : événement `TreePlanted {volunteerId, campaignId, treesPlanted}`.
- **Entrées synchrones** : les 3 API REST ci-dessous (via l'API Gateway en intégration).
- **Si `ms-reward` est arrêté** : `ms-campaign` continue d'enregistrer les plantations et de publier les
  événements ; Kafka les conserve et `ms-reward` les rejoue à son redémarrage (grâce à `auto-offset-reset: earliest`
  et au groupe de consommateurs `ms-reward`).

---

## 2. Démarrage rapide

### Option A — Docker Compose (PostgreSQL + Kafka + ms-reward)

```bash
docker compose up --build -d
docker compose ps          # attendre que reward-db et kafka soient "healthy"
```

Tester le flux complet :

```bash
# Simule un événement publié par ms-campaign (5 arbres pour le bénévole 1, campagne 1)
./scripts/send-tree-planted.sh 1 1 5

curl http://localhost:8084/rewards/1
# {"volunteerId":1,"totalPoints":50,"totalTrees":5,"badges":[]}

# Encore 15 arbres => 20 arbres => badge Forest Starter
./scripts/send-tree-planted.sh 1 1 15
curl http://localhost:8084/rewards/1
# {"volunteerId":1,"totalPoints":200,"totalTrees":20,"badges":[{"code":"FOREST_STARTER","name":"Forest Starter","threshold":20,...}]}

curl http://localhost:8084/badges/1
curl http://localhost:8084/rewards/leaderboard
curl http://localhost:8084/actuator/health
curl http://localhost:8084/actuator/prometheus
```

Arrêt : `docker compose down` (ajouter `-v` pour repartir d'une base vide).

> Le `docker-compose.yml` fourni est autonome (PostgreSQL + Kafka + ms-reward). Le **Compose global**
> à la racine du projet (`docker-compose.yml`) reprend `reward-db`, `ms-reward`, Kafka, Eureka,
> Config Server, la Gateway et les autres microservices (`docker compose up --build -d`).

### Option B — En local avec Maven, sans Docker (profil `local`)

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

- Base H2 persistante dans `./data/reward_db` (console sur `http://localhost:8084/h2-console`).
- Le consommateur Kafka est désactivé (`spring.kafka.listener.auto-startup: false`) : les API REST
  fonctionnent, mais aucun événement n'est ingéré. Pratique pour développer l'UI ou tester les endpoints.

### Option C — En local avec Maven + Kafka/PostgreSQL via Docker

```bash
docker compose up -d reward-db kafka   # expose postgres:5432 et kafka:9092 (ainsi que 29092)
./mvnw spring-boot:run
```

### Tests

```bash
./mvnw test
```

- `RewardServiceTest` (6 tests unitaires) : points, badges, seuils, doublons, classement.
- `RewardIntegrationTest` (3 tests d'intégration) : Kafka embarqué → listener → H2 → API REST
  (points, badges, classement, idempotence, messages invalides, validation 400).
- `MsRewardApplicationTests` : chargement du contexte Spring.

---

## 3. API REST

Base : `http://localhost:8084` (en intégration, via la Gateway : `/api/rewards/**`, `/api/badges/**`).

| Méthode | URL | Description | Codes |
|---|---|---|---|
| GET | `/rewards/{volunteerId}` | Points, arbres et badges d'un bénévole | 200, 400 |
| GET | `/rewards/leaderboard?limit=10` | Classement (points décroissants, puis arbres, puis id) — `limit` entre 1 et 100 | 200, 400 |
| GET | `/badges/{volunteerId}` | Badges obtenus par un bénévole | 200, 400 |

Exemples de réponses :

```json
// GET /rewards/1
{
  "volunteerId": 1,
  "totalPoints": 200,
  "totalTrees": 20,
  "badges": [
    { "code": "FOREST_STARTER", "name": "Forest Starter", "threshold": 20, "awardedAt": "2026-12-25T16:00:00Z" }
  ]
}
```

```json
// GET /rewards/leaderboard?limit=2
[
  { "rank": 1, "volunteerId": 1, "totalPoints": 200, "totalTrees": 20 },
  { "rank": 2, "volunteerId": 2, "totalPoints": 50, "totalTrees": 5 }
]
```

```json
// GET /badges/1
[
  { "code": "FOREST_STARTER", "name": "Forest Starter", "threshold": 20, "awardedAt": "2026-12-25T16:00:00Z" }
]
```

Règles :

- Un bénévole sans aucune plantation renvoie un état à zéro (`totalPoints: 0`, `totalTrees: 0`, `badges: []`) — pas de 404.
- Un identifiant `<= 0`, un `limit` hors bornes ou non numérique renvoient `400` au format `ProblemDetail` (`application/problem+json`).
- `points` = `treesPlanted × greencampus.reward.points-per-tree` (10 par défaut).
- Un badge est attribué dès que le nombre **cumulé** d'arbres du bénévole atteint son seuil, une seule fois.

---

## 4. Événement Kafka `TreePlanted`

Publié par `ms-campaign` sur le topic `tree-planted` (configurable), consommé par le groupe `ms-reward`.

```json
{ "volunteerId": 1, "campaignId": 3, "treesPlanted": 5 }
```

| Champ | Obligatoire | Règle |
|---|---|---|
| `volunteerId` | oui | entier > 0 |
| `campaignId` | oui | entier > 0 (conservé dans l'historique des points) |
| `treesPlanted` | oui | entier > 0 |
| `eventId` | non | chaîne ; si fournie par l'émetteur, elle sert de clé d'idempotence |

**Robustesse :**

- **Idempotence** : chaque événement est identifié par `"id:" + eventId` si `eventId` est fourni, sinon par
  `topic:partition:offset` (position Kafka). La clé est enregistrée dans `processed_events` **dans la même
  transaction** que les points et les badges : un message rejoué (redémarrage, rééquilibrage) n'est jamais
  compté deux fois.
- **Messages illisibles ou invalides** (JSON cassé, champ manquant, `treesPlanted <= 0`…) : journalisés en
  `ERROR`, comptés dans la métrique `greencampus_reward_events_total{result="invalid"}`, puis ignorés sans
  bloquer la consommation.
- **Erreurs techniques** (base de données momentanément indisponible…) : l'exception remonte au
  `DefaultErrorHandler` qui retente 3 fois (backoff 1 s), journalise l'échec définitif, puis passe au message
  suivant. La transaction est annulée, rien n'est compté à moitié.

Exemple d'événement avec clé d'idempotence explicite :

```json
{ "volunteerId": 1, "campaignId": 3, "treesPlanted": 5, "eventId": "planting-42" }
```

---

## 5. Modèle de données (`reward_db`)

| Table | Rôle | Colonnes principales |
|---|---|---|
| `reward_accounts` | Compte de récompenses d'un bénévole (1 par bénévole) | `volunteer_id` (unique), `total_points`, `total_trees`, `version` (verrou optimiste), `created_at`, `updated_at` |
| `badges` | Badges attribués | `volunteer_id`, `code`, `name`, `threshold`, `awarded_at` — unique (`volunteer_id`, `code`) |
| `points_history` | Historique des points par événement | `volunteer_id`, `campaign_id`, `trees_planted`, `points`, `event_key` (unique), `created_at` |
| `processed_events` | Anti-doublon Kafka | `event_key` (PK), `processed_at` |

Le schéma est créé/mis à jour par Hibernate (`spring.jpa.hibernate.ddl-auto: update`).

---

## 6. Configuration

Toutes les valeurs sont dans `src/main/resources/application.yml` et surchargeables par variables
d'environnement (ou par le Config Server en Phase 3 : les clés `greencampus.*` sont déjà externalisées).

| Propriété | Variable d'env. | Défaut | Description |
|---|---|---|---|
| `server.port` | `SERVER_PORT` | `8084` | Port HTTP |
| `spring.datasource.url` | `REWARD_DB_URL` | `jdbc:postgresql://localhost:5432/reward_db` | URL JDBC |
| `spring.datasource.username` | `REWARD_DB_USERNAME` | `reward` | Utilisateur BD |
| `spring.datasource.password` | `REWARD_DB_PASSWORD` | `reward` | Mot de passe BD |
| `spring.kafka.bootstrap-servers` | `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Adresse du broker |
| `greencampus.kafka.tree-planted-topic` | `TREE_PLANTED_TOPIC` | `tree-planted` | Topic de l'événement |
| `greencampus.reward.points-per-tree` | `POINTS_PER_TREE` | `10` | Points par arbre planté |
| `greencampus.reward.badges[n].code/name/threshold` | — (Config Server / yml) | `FOREST_STARTER` / `Forest Starter` / `20` ; `GREEN_GUARDIAN` / `Green Guardian` / `100` | Règles de badges (seuil = arbres cumulés) |
| `eureka.client.enabled` | `EUREKA_ENABLED` | `true` | Active l'enregistrement Eureka (désactivé par le profil `local` et dans le compose autonome) |
| `eureka.client.service-url.defaultZone` | `EUREKA_URL` | `http://localhost:8761/eureka` | URL Eureka |

Configuration Kafka : désérialiseurs `String`, `auto-offset-reset: earliest`, `enable-auto-commit: false`,
`ack-mode: record` (l'offset n'est validé qu'après le retour de la méthode de traitement).

---

## 7. Observabilité

- `GET /actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`
- `GET /actuator/info`, `/actuator/metrics`, `/actuator/prometheus`
- Métriques métier Micrometer :
  - `greencampus_reward_events_total{result="processed|duplicate|invalid"}`
  - `greencampus_reward_trees_recorded_total`
  - `greencampus_reward_points_awarded_total`
  - `greencampus_reward_badges_awarded_total{code="..."}`
  - `greencampus_reward_leaderboard_requests_total`

---

## 8. Structure du code

```
ms-reward/
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── scripts/send-tree-planted.sh
└── src/
    ├── main/java/com/greencampus/reward/
    │   ├── MsRewardApplication.java
    │   ├── config/        RewardProperties, KafkaConsumerConfig (DefaultErrorHandler)
    │   ├── domain/        RewardAccount, Badge, PointsHistory, ProcessedEvent
    │   ├── repository/    4 repositories Spring Data JPA
    │   ├── messaging/     TreePlantedEvent, TreePlantedListener (@KafkaListener)
    │   ├── service/       RewardService (points, badges, classement, idempotence)
    │   └── web/           RewardController, BadgeController, ApiExceptionHandler, dto/
    ├── main/resources/    application.yml, application-local.yml
    └── test/              RewardServiceTest, RewardIntegrationTest, MsRewardApplicationTests, application-test.yml
```

---

## 9. Choix et points d'attention pour l'intégration

- **Routes Gateway** : `/api/rewards/**` et `/api/badges/**` sont routées vers `lb://ms-reward`
  avec `StripPrefix=1` dans `api-gateway/src/main/resources/application.yml`.
- **Eureka** : activé par défaut (`EUREKA_ENABLED=true`) pour le compose global à la racine du projet ;
  le profil `local` et le `docker-compose.yml` autonome de `ms-reward` le désactivent.
- **Config Server** : `ms-reward` lit déjà `greencampus.reward.*` et `greencampus.kafka.tree-planted-topic` ;
  ces clés peuvent être servies par le Config Server (elles remplacent les valeurs locales).
- **Kafka** : nom de topic et groupe (`ms-reward`) à harmoniser avec `ms-campaign` (même topic `tree-planted`).
- **Base** : une seule base par service (`reward_db`), aucun accès à la base d'un autre service.
- **Pas de sécurité / rôles** : hors périmètre des phases 1 à 4 du cahier des charges.
