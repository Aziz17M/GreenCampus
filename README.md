# GreenCampus — plateforme de plantation d'arbres

Architecture microservices Spring Boot 4 / Java 21 :

| Service | Port | Rôle |
|---|---|---|
| `eureka-server` | 8761 | Découverte des services |
| `config-server` | 8888 | Configuration centralisée (backend `native`, `config-repo/`) |
| `api-gateway` | 8080 | Routage `/api/**`, JWT, disjoncteur, CORS |
| `ms-volunteer` | 8081 | Bénévoles et inscriptions |
| `ms-campaign` | 8082 | Campagnes et plantations (publie `tree-planted` sur Kafka) |
| `ms-site` | 8083 | Référentiel des terrains |
| `ms-reward` | 8084 | Points, badges et classement (consomme `tree-planted`) |
| `ms-weather` | 8085 | Conseils saisonniers de plantation |
| `zipkin` | 9411 | Traçage distribué |
| `kafka` | 9092 / 29092 | Bus d'événements `tree-planted` |
| `frontend` | 3000 | Interface web React (Vite), thème « Forêt & Terre » |

## Démarrage complet

```bash
docker compose up --build -d
docker compose ps
```

Puis lancer le frontend React en local (Node.js ≥ 20) :

```bash
cd frontend
npm install
npm run dev
# http://localhost:3000
```

`npm run build` génère la version de production dans `frontend/dist/` (`npm run preview` pour la servir).
L'ancienne interface HTML/CSS/JS pur est conservée dans `frontend/legacy/` à titre de référence.

- Eureka : http://localhost:8761
- Gateway : http://localhost:8080/api (le frontend se connecte automatiquement avec `admin / admin123` ;
  autres comptes : `organisateur / organisateur123`, `benevole / benevole123`)
- Swagger : `http://localhost:<port>/swagger-ui.html` sur chaque microservice

Les services se découvrent par leur nom via Eureka (`lb://ms-reward`, etc.) et la Gateway applique
`StripPrefix=1` : `/api/rewards/1` → `ms-reward:/rewards/1`.

> **Machines modestes (≤ 8 Go de RAM)** : le `docker-compose.yml` plafonne le tas de chaque JVM à
> `-Xmx220m` avec une limite cgroup de `mem_limit: 512m` (marge pour le métaspace et la mémoire
> native, sinon les heartbeats Eureka sont retardés sous GC), et allonge les timeouts Gateway/Feign
> par variables d'environnement afin d'éviter les replis `503` au démarrage à froid. Sur une machine
> plus puissante, ces valeurs peuvent être augmentées sans reconstruire les images
> (`docker compose up -d`).

## Après une modification du code

- **Code Java d'un service** : il faut reconstruire son image puis recréer le conteneur :
  ```bash
  docker compose up -d --build ms-reward        # un seul service
  docker compose up --build -d                   # toute la pile
  ```
  Un simple `docker compose up -d` ne reconstruit pas les images : il ne prend en compte que les
  changements du `docker-compose.yml` (variables d'environnement, volumes, ports…).
- **Configuration partagée `ms reward/config-server/config-repo/`** : montée en lecture seule dans
  `config-server` (`./ms reward/config-server/config-repo:/app/config-repo:ro`), donc modifications
  appliquées après `docker compose restart config-server` puis `docker compose restart <services>`.
- **Frontend React** : hot-reload automatique avec `npm run dev` ; pour la version statique,
  `npm run build` régénère `frontend/dist/`.

## Lancement sans Docker (profils `local`)

Chaque microservice dispose d'un profil `local` (H2, Eureka/Config Server/Kafka désactivés) :
`mvn spring-boot:run -Dspring-boot.run.profiles=local`. Voir le `README.md` de chaque service pour
les paramètres de liaison entre services sur `localhost`.
