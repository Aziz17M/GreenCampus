# ms-site (GreenCampus)

Référentiel des terrains de plantation : nom, coordonnées GPS, surface, capacité en arbres,
type de sol et statut. Port **8083**, base **site_db** (H2 en mémoire par défaut, PostgreSQL avec Docker).

ms-site n'appelle aucun autre service : il fonctionne de façon autonome (pas d'OpenFeign,
pas de Circuit Breaker, pas de Kafka).

## Lancer
- Avec Eureka et Config Server : `mvn spring-boot:run`
- Sans Eureka : `mvn spring-boot:run -Dspring-boot.run.profiles=local`
- Tests : `mvn test`
- Swagger : http://localhost:8083/swagger-ui.html
- Métriques Prometheus : http://localhost:8083/actuator/prometheus

## API

| Endpoint | Rôle | Réponse |
|---|---|---|
| `POST /sites` | Ajouter un site (administrateur) | 201 |
| `GET /sites` | Lister les sites | 200 |
| `GET /sites?available=true` | Lister les sites disponibles | 200, sites `CLOSED` absents |
| `GET /sites/{id}` | Consulter un site | 200 ou 404 « Site introuvable » |
| `PUT /sites/{id}/status` | Ouvrir ou fermer un site | 200 ou 404 |

Statuts : `AVAILABLE` (utilisable) et `CLOSED`. Donnée invalide → 400.

## Contrat avec ms-campaign
`GET /sites/{id}` renvoie au minimum `{id, capacity, status}` avec `status = "AVAILABLE"`
pour un site utilisable et `capacity` en nombre d'arbres. ms-campaign compare la somme des
objectifs des campagnes `OPEN` à cette capacité. Si ms-site est arrêté :
- consultation directe → 503 renvoyé par la Gateway ;
- création d'une campagne → 503 renvoyé par `SiteGateway` de ms-campaign.

Trois sites sont insérés au premier démarrage uniquement (si la base est vide) :
id 1 « Campus Central » (1000 arbres, `AVAILABLE`), id 2 « Parc Nord » (600, `AVAILABLE`),
id 3 « Terrain Ouest » (400, `CLOSED`). Le site 1 remplace `ms-weather/tools/fake_site.py`
et correspond au `siteId: 1` de `ms-weather/requests.http`.

## Bloc pour le docker-compose.yml commun (Membre 4)
```yaml
  site-db:
    image: postgres:17
    environment:
      POSTGRES_DB: site_db
      POSTGRES_USER: ${SITE_DB_USER:-site}
      POSTGRES_PASSWORD: ${SITE_DB_PASSWORD:-site}
    volumes: ["site-data:/var/lib/postgresql/data"]
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U $$POSTGRES_USER -d site_db"]
      interval: 5s
      timeout: 3s
      retries: 10

  ms-site:
    build: ./ms-site
    ports: ["8083:8083"]
    environment:
      EUREKA_URL: http://eureka-server:8761/eureka
      CONFIG_URL: http://config-server:8888
      ZIPKIN_URL: http://zipkin:9411/api/v2/spans
      SPRING_DATASOURCE_URL: jdbc:postgresql://site-db:5432/site_db
      SPRING_DATASOURCE_USERNAME: ${SITE_DB_USER:-site}
      SPRING_DATASOURCE_PASSWORD: ${SITE_DB_PASSWORD:-site}
    depends_on:
      site-db:
        condition: service_healthy
```
À ajouter au volume `site-data` et aux routes de la Gateway :
```yaml
- id: ms-site
  uri: lb://ms-site
  predicates:
    - Path=/api/sites/**
  filters:
    - StripPrefix=1
```

## Variables d'environnement
`EUREKA_URL`, `CONFIG_URL`, `ZIPKIN_URL`, `SPRING_DATASOURCE_URL`,
`SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `APP_SITE_SEED_ENABLED`.

## Validation (C3 et §7.1)
1. `GET /api/sites?available=true` → 200, le site `CLOSED` est absent.
2. `GET /api/sites/999` → 404.
3. `GET /api/sites/1` → `{id: 1, capacity: 1000, status: "AVAILABLE", ...}` ; créer une campagne
   depuis ms-campaign sans `fake_site.py`.
4. Fermer le site 2 puis vérifier qu'il disparaît de la liste et qu'une campagne dessus renvoie 409.
5. Arrêter ms-site → 503 via la Gateway et 503 depuis ms-campaign.

## À décider en équipe
Spring Cloud `2025.1.3` utilisé ici (comme ms-volunteer et ms-weather) ; ms-campaign utilise
`2025.1.5` (§7.4 du cahier). La règle « seul l'administrateur ajoute ou ferme un site » est
documentée par convention, aucun service d'authentification n'étant prévu dans le projet.
