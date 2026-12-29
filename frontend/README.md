# Frontend GreenCampus (React + Vite)

Interface web React 19 construite avec Vite, au thème **« Forêt de brume »** (vert sapin profond,
sauge pâle, ivoire, accents or et terre cuite) posé sur une photo de conifères brumeuse. Aucun
WebGL : le fond et les animations sont composités en CSS/GSAP pour rester fluides. Elle consomme
les 5 microservices du projet : **ms-site**, **ms-campaign**, **ms-volunteer**, **ms-weather**
et **ms-reward**.

## Lancer

Node.js ≥ 20 requis :

```bash
cd frontend
npm install
npm run dev
```

Puis ouvrir **http://localhost:3000**. Pour la version de production :

```bash
npm run build      # génère dist/
npm run preview    # sert dist/ sur http://localhost:3000
```

## Organisation

```
index.html
vite.config.js
public/
  hero-forest.jpg       # photo de forêt brumeuse (Unsplash, licence libre) : fond du hero et du site
src/
  main.jsx              # point d'entrée React
  App.jsx               # coque : en-tête à pilules, onglets, dock flottant, mode API, connexion JWT
  api.jsx               # contexte ApiProvider : URL des services, JWT, toasts
  forest.jsx            # fond photo statique (voiles, halo, brume), barre de progression, défilement doux natif
  styles.css            # thème « Forêt de brume » + responsive
  components/
    Icon.jsx            # icônes SVG
    ui.jsx              # Card, Button, Badge, Field, StatCard, ProgressBar, AdviceBox, toasts
  views/
    Overview.jsx        # hero (photo de forêt), chiffres clés, état des 5 services, parcours guidé
    Sites.jsx           # création / fermeture / ouverture de sites
    Campaigns.jsx       # campagnes + enregistrement de plantations (Kafka)
    Volunteers.jsx      # comptes bénévoles et inscriptions
    Weather.jsx         # conseils météo, meilleurs mois, seuils
    Rewards.jsx         # points, badges et classement
```

## Deux modes d'accès aux API

Le sélecteur **« Accès aux API »** en haut de page choisit comment les appels sont routés :
- **API Gateway (`/api/...`, par défaut)** : toutes les requêtes passent par `http://localhost:8080/api`,
  avec le champ d'URL modifiable si la Gateway est ailleurs. Les routes `/api/sites/**`,
  `/api/campaigns/**`, `/api/volunteers/**`, `/api/registrations/**`, `/api/weather/**`,
  `/api/rewards/**` et `/api/badges/**` sont définies dans
  `ms reward/api-gateway/src/main/resources/application.yml` (`StripPrefix=1`).
  La Gateway exige un JWT : le frontend se connecte automatiquement avec `admin / admin123`
  (bouton utilisateur en haut à droite pour changer de compte ; autres comptes :
  `organisateur / organisateur123`, `benevole / benevole123`).
- **Direct (ports 8081–8085)** : le navigateur appelle chaque service sur `localhost` (pratique pour
  tester les services individuellement).
  - `ms-volunteer` → `http://localhost:8081`
  - `ms-campaign` → `http://localhost:8082`
  - `ms-site` → `http://localhost:8083`
  - `ms-reward` → `http://localhost:8084`
  - `ms-weather` → `http://localhost:8085`

### CORS

En mode Direct, chaque service doit autoriser l'origine `http://localhost:3000`. Un `CorsConfig`
a été ajouté dans `ms-site`, `ms-volunteer`, `ms-campaign`, `ms-weather` et `ms-reward`
(`allowedOriginPatterns("*")`, méthodes GET/POST/PUT/DELETE/OPTIONS) ; la Gateway configure aussi
le CORS global pour le mode `/api/...`.

## Fonctionnalités par vue

| Vue | Appels utilisés |
|---|---|
| Vue d'ensemble | état UP/DOWN des 5 services (`/sites`, `/campaigns`, `/volunteers/1`, `/weather/best-months`, `/rewards/leaderboard`) |
| Sites (`ms-site`) | `GET /sites`, `GET /sites?available=true`, `POST /sites`, `PUT /sites/{id}/status` |
| Campagnes (`ms-campaign`) | `GET /campaigns`, `POST /campaigns`, `POST /campaigns/{id}/plantings`, `PUT /campaigns/{id}/status` |
| Bénévoles (`ms-volunteer`) | `POST /volunteers`, `GET /volunteers/{id}`, `GET/POST /volunteers/{id}/registrations`, `DELETE /registrations/{id}` |
| Météo (`ms-weather`) | `GET /weather/best-months`, `GET /weather/advice?date=`, `GET /weather/campaigns/{id}/advice`, `GET/PUT /weather/rules` |
| Récompenses (`ms-reward`) | `GET /rewards/{volunteerId}`, `GET /rewards/leaderboard`, `GET /badges/{volunteerId}` |

`ms-reward` consomme l'événement Kafka `tree-planted` publié par `ms-campaign` pour alimenter les
points et les badges. Sans Kafka, l'enregistrement d'une plantation fonctionne toujours (l'événement
`TreePlanted` n'est simplement pas publié), mais peut mettre quelques secondes à répondre ; les
points/badges ne se mettent pas à jour.

## Démarrage complet (recommandé)

À la racine du projet (`GreenCampus/`) :

```bash
docker compose up --build -d
```

Cela lance Eureka (8761), Config Server (8888), Gateway (8080), Zipkin (9411), Kafka (9092),
les bases PostgreSQL et les 5 microservices. Le frontend peut alors utiliser le mode **API Gateway**
(avec connexion JWT automatique).

## Test en local sans Eureka ni Gateway

Lancer chaque service avec les propriétés suivantes pour les relier entre eux sur `localhost` :
- `ms-site` : `--eureka.client.enabled=false`
- `ms-campaign` : `--eureka.client.enabled=false --ms-site.url=http://localhost:8083`
- `ms-volunteer` : `--eureka.client.enabled=false --ms-campaign.url=http://localhost:8082`
- `ms-weather` : `--eureka.client.enabled=false --ms-campaign.url=http://localhost:8082 --ms-volunteer.url=http://localhost:8081`
- `ms-reward` : `./mvnw spring-boot:run -Dspring-boot.run.profiles=local` (H2 + consommateur Kafka désactivé)

Sans ces propriétés (et avec Eureka), les services se découvrent normalement par leur nom.

## Parcours de démonstration

1. Démarrer `ms-site` (le site #1 « Campus Central », capacité 1000, `AVAILABLE`, est créé au premier démarrage)
   ainsi que `ms-volunteer`, `ms-campaign` et `ms-weather` (et `ms-reward` une fois disponible).
2. **Météo** : saisir une date pour voir le conseil saisonnier, ajuster les seuils si besoin.
3. **Sites** : lister les sites disponibles, créer un site, fermer un site (vérifier qu'il disparaît de
   `Disponibles` et qu'une campagne dessus renvoie 409).
4. **Campagnes** : créer une campagne sur un site disponible (elle vérifie la capacité via `ms-site`),
   enregistrer des arbres plantés (publie l'événement Kafka `TreePlanted`).
5. **Bénévoles** : créer un compte, s'inscrire à une campagne ouverte, annuler une inscription.
6. **Récompenses** : consulter les points et le classement alimentés par Kafka.

## Service statique via Docker (optionnel)

```dockerfile
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
```

## Intégration dans le docker-compose commun (Membre 4)

Le frontend peut être servi par un conteneur nginx :

```yaml
  frontend:
    build: ./frontend
    ports: ["3000:80"]
    depends_on: [api-gateway]
```
