# AKO Technologie: infrastructure and SOC readiness estimator

Angular 22, Spring Boot 3.3 (Java 21), PostgreSQL 16, Nginx, Docker Compose.

## Layout
- `ako-technologie/`: frontend
- `ako-technologie-backend/ako-technologie-backend/`: API
- `docker-compose.yml`: full stack
- `scripts/smoke-test.sh`: checks a running test stack

## Run
    cp .env.example .env        # fill in DB_PASSWORD, IP_HASH_SALT and SMTP settings
    docker compose up --build -d --wait
    # open http://localhost:8080

## Develop
    docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d db
    cd ako-technologie-backend/ako-technologie-backend && ./mvnw spring-boot:run
    cd ako-technologie && npm ci && npm start     # http://localhost:4200

When running the backend this way, set `DB_USER` and `DB_PASSWORD` to the values in `.env`.

## Test
    cd ako-technologie && npm test -- --watch=false
    cd ako-technologie-backend/ako-technologie-backend && CI=true ./mvnw verify   # needs Docker

## Before production
- Replace the placeholder rates under `ako.sizing` in `application.yml`.
- Set `ALLOWED_ORIGIN` to the public address and put HTTPS in front.
