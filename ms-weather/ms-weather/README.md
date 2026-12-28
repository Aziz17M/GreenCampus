# ms-weather (GreenCampus)

Conseille les dates de plantation à partir d'un historique météo réel.
Port 8085. Base `weather_db` : H2 en mémoire par défaut, PostgreSQL avec Docker.
Aucune modification n'est nécessaire dans ms-volunteer et ms-campaign.

## API

| Endpoint | Rôle | Service appelé |
|---|---|---|
| `GET /weather/days?from=2026-04-01&to=2026-04-07` | Historique par jour | Aucun |
| `GET /weather/best-months` | Classement des mois | Aucun |
| `GET /weather/advice?date=2027-04-10` | Conseil pour une date | Aucun |
| `GET /weather/campaigns/{id}/advice` | Conseil pour une campagne | ms-campaign |
| `GET /weather/volunteers/{id}/advice` | Conseils pour les inscriptions actives d'un bénévole | ms-volunteer, ms-campaign |
| `GET /weather/rules`, `PUT /weather/rules` | Lire ou modifier les seuils | Aucun |

Erreurs : 400 paramètre invalide, 404 campagne ou bénévole introuvable, 503 service en panne.
Swagger : http://localhost:8085/swagger-ui.html

## Règle de calcul
Le service prend les jours de l'historique situés à 7 jours près de la même date, toutes années confondues.
Un jour est favorable s'il ne présente aucun risque :

| Risque | Seuil par défaut |
|---|---|
| GEL | minimum sous 0 °C |
| CHALEUR | maximum au-dessus de 30 °C |
| PLUIE | plus de 10 mm |
| NEIGE | plus de 0 cm |
| VENT | plus de 40 km/h |

Taux de jours favorables : 75 % ou plus = FAVORABLE, 50 % ou plus = MOYEN, sinon DEFAVORABLE.

## Résilience
- Timeout de 2 s, 2 tentatives, puis Circuit Breaker sur chaque service appelé.
- Si ms-campaign est en panne, le dernier conseil enregistré est renvoyé avec `fromHistory: true`. Sans conseil enregistré : 503.
- Pour un bénévole, une campagne en erreur n'empêche pas de recevoir les autres conseils.

## Lancer sans Eureka (un terminal par service)
```
python tools/fake_site.py
```
Dans ms-campaign :
```
mvn spring-boot:run "-Dspring-boot.run.arguments=--eureka.client.enabled=false --spring.cloud.openfeign.client.config.ms-site.url=http://localhost:8083"
```
Dans ms-volunteer, puis dans ms-weather :
```
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```
Exécuter ensuite `requests.http` dans l'ordre. Tests : `mvn test`.
`fake_site.py` remplace ms-site uniquement pendant le développement.

## Pour les autres membres

### Membre 3 (ms-site)
ms-campaign attend `GET /sites/{id}` avec `{id, capacity, status}` et `status = AVAILABLE`. ms-weather n'appelle pas ms-site.

### Membre 4 (Gateway et Docker Compose)
Route à ajouter à la liste des routes :
```yaml
- id: ms-weather
  uri: lb://ms-weather
  predicates:
    - Path=/api/weather/**
  filters:
    - StripPrefix=1
```
Reprendre `weather-db` et `ms-weather` depuis `docker-compose.yml`, avec `build: ./ms-weather`, puis adapter les noms `eureka-server`, `config-server` et `zipkin`.
ms-weather ne produit et ne consomme aucun événement Kafka.

## À ajouter au cahier des charges

| Rubrique | Contenu |
|---|---|
| Responsabilité | Conseiller les dates de plantation à partir de l'historique météo. |
| Données gérées | DailyWeather, WeatherRule, CampaignAdvice ; base `weather_db`. |
| API exposées | Voir le tableau ci-dessus. |
| Services appelés | ms-campaign et ms-volunteer par OpenFeign. |

**C5 : Obtenir un conseil météo pour une campagne.**
Client → Gateway : `GET /api/weather/campaigns/3/advice` ; Gateway → Eureka puis → ms-weather ; ms-weather → Eureka puis → ms-campaign : `GET /campaigns/3` (OpenFeign) ; ms-campaign → ms-weather : 200, date de la campagne ; ms-weather interroge `weather_db`, calcule et enregistre le conseil → Client : 200.
Erreurs : campagne introuvable → 404 ; ms-campaign ne répond pas → dernier conseil enregistré, sinon 503 « Service campagnes momentanément indisponible ».

## Données et limites
- Source : meteoblue, Bâle (Suisse), mesures horaires du 2025-01-01 au 2026-12-18, soit 717 jours.
- C'est un indice saisonnier, pas une prévision. Avec moins de deux ans de données, il reste indicatif.
- Les données ne décrivent pas le climat tunisien. Pour changer de ville : remplacer `src/main/resources/data/weather.csv` par un export meteoblue de même format et modifier `app.weather.location`.
- Vérifier les conditions d'utilisation de meteoblue avant toute publication du fichier.
