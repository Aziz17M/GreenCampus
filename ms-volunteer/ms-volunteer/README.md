# ms-volunteer (GreenCampus)

## Lancer
- Avec Eureka (port 8761) : `mvn spring-boot:run`
- Sans Eureka : `mvn spring-boot:run -Dspring-boot.run.profiles=local`
- Tests : `mvn test`

Port 8081. Base H2 en mémoire `volunteer_db` (vidée à chaque arrêt). Exemples : `requests.http`.

## Outils
- Swagger : http://localhost:8081/swagger-ui.html
- Métriques Prometheus : http://localhost:8081/actuator/prometheus

## Bloc pour le docker-compose.yml commun
```yaml
  ms-volunteer:
    build: ./ms-volunteer
    ports: ["8081:8081"]
    environment:
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka
      SPRING_CONFIG_IMPORT: "optional:configserver:http://config-server:8888"
    depends_on: [eureka-server]
```
Adapter `eureka-server` et `config-server` aux noms de services de l'équipe.

## À vérifier avec l'équipe
1. `GET /campaigns/{id}` (ms-campaign) doit renvoyer `id`, `status` (ou `statut`) valant `OUVERTE`/`OPEN`, et `maxPlaces` (ou `placesMax`).
2. ms-campaign doit s'enregistrer dans Eureka sous le nom `ms-campaign`.
3. Gateway : `/api/volunteers/**` doit retirer `/api`. Ajouter aussi une route `/api/registrations/**`, sinon l'annulation est inaccessible.
