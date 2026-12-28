# ms-campaign (port 8082)

Lancer : `mvn spring-boot:run` (Java 21).

## Contrats avec les autres services
- ms-site : `GET /sites/{id}` renvoie `{id, capacity, status}` ; statut utilisable : `AVAILABLE`.
- ms-volunteer : `GET /campaigns/{id}` renvoie `status` (OPEN, CLOSED, COMPLETED) et `maxPlaces`.
- ms-reward : topic `tree-planted`, JSON `{volunteerId, campaignId, treesPlanted}`.

## Variables pour Docker Compose
EUREKA_URL, CONFIG_URL, KAFKA_SERVERS, ZIPKIN_URL,
SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD.
Sans base configurée, H2 en mémoire est utilisée.

## Limite
Si Kafka est arrêté, la plantation est enregistrée mais l'événement peut être perdu (seulement journalisé).
