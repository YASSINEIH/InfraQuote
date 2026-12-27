InfraQuote

InfraQuote est une application web full-stack qui permet aux entreprises de décrire leur environnement informatique et d'obtenir une estimation automatique de leur besoin en infrastructure, en sauvegarde et en supervision SOC.

Le projet couvre l'expérience utilisateur, le calcul métier, la persistance des demandes, les notifications par e-mail, la sécurité applicative, les tests et le déploiement avec Docker.

Projet développé avec Angular 22, Spring Boot 3.3, Java 21 et PostgreSQL 16.



Fonctionnement du produit

L'utilisateur parcourt un configurateur en plusieurs étapes :

Réseau : nombre de sites, segmentation VLAN, tunnels VPN, niveau de pare-feu et Wi-Fi géré.
Systèmes : serveurs Linux et Windows, Active Directory, virtualisation et stratégie de sauvegarde.
Sécurité : postes de travail, SIEM, durée de conservation des logs, niveau SOC et fréquence des scans de vulnérabilités.
Synthèse : estimation actualisée en temps réel des volumes de logs, jours/homme, coût initial et coût mensuel.
Contact : informations du demandeur, contexte du besoin, niveau d'urgence et description du projet.

Lors de la soumission, le backend valide les données, conserve la demande avec une référence unique, calcule l'estimation finale et envoie des notifications à l'administrateur et au client.

Estimation technique

Le moteur de dimensionnement est déterministe : une configuration et des tarifs identiques donnent toujours le même résultat.

Il produit notamment :

une estimation du volume quotidien de logs ;
une estimation en jours/homme à partir d'une nomenclature de tâches ;
un coût initial basé sur le tarif journalier configuré ;
un coût mensuel tenant compte du SOC, des endpoints, des serveurs, du SIEM et de la rétention ;
des indicateurs de risque, tels que l'absence de pare-feu, de sauvegarde ou de segmentation réseau.

Les taux et tarifs sont centralisés dans application.yml afin de pouvoir les adapter sans modifier le code métier.



Architecture
```mermaid
flowchart LR
    U[Navigateur] --> N[Nginx / Angular]
    N -->|REST JSON| A[API Spring Boot]
    A -->|JPA| P[(PostgreSQL)]
    A -->|SMTP| M[Serveur mail]
    N -->|SPA / reverse proxy| U
```

Frontend

Angular 22 avec composants standalone et chargement différé des routes.
Formulaires réactifs et validation côté interface.
Interface bilingue français/arabe avec gestion des préférences.
Prévisualisation en temps réel grâce à RxJS, avec délai d'attente, annulation des réponses obsolètes et gestion des états de chargement/erreur.
Interface responsive avec synthèse latérale des estimations.

Backend

Spring Boot 3.3 avec Java 21.
API REST exposant des endpoints de santé, de prévisualisation et de soumission.
Validation Jakarta avec messages adaptés à l'interface.
Spring Data JPA pour la persistance.
Flyway pour les migrations de base de données.
Spring Mail et templates Thymeleaf HTML pour les e-mails.
Spring Security avec API stateless et CORS configurable.
Actuator pour les contrôles de santé.

Base de données

PostgreSQL 16.
Modèle relationnel avec entités JPA.
Migrations versionnées par Flyway.
Estimation technique, périmètre réseau/systèmes/sécurité et statut de livraison conservés avec la demande.

Livraison et infrastructure

Conteneurs Docker séparés pour le frontend, le backend et PostgreSQL.
Nginx pour servir la SPA, sécuriser les réponses HTTP et relayer les appels /api.
Réseaux Docker isolés : PostgreSQL n'est pas exposé sur Internet.
Docker Compose avec profil de développement permettant d'exécuter uniquement PostgreSQL localement.
GitHub Actions pour les builds, tests, sécurité et construction des images Docker.



Sécurité et fiabilité

Les principaux mécanismes présents dans le projet sont :

validation stricte des bornes numériques et des champs obligatoires ;
CORS limité à l'origine configurée ;
CSRF désactivé de manière explicite pour une API JSON stateless ;
limitation du débit côté Nginx pour les prévisualisations et les soumissions ;
honeypot contre les soumissions automatisées ;
hachage d'adresse IP avec un sel dédié, sans conservation de l'adresse en clair ;
en-têtes de sécurité HTTP ;
body JSON limité côté reverse proxy ;
journalisation d'identifiants d'incident pour les erreurs serveur ;
réponses d'erreur ne révélant ni stacktrace ni détail interne ;
tests avec base PostgreSQL éphémère via Testcontainers ;
analyse Gitleaks et Trivy dans la chaîne CI ;
vérification OWASP des dépendances configurée dans Maven.



Structure du dépôt

.
├── ako-technologie/
│   ├── src/app/core/       # modèles, services API, formulaires et préférences
│   ├── src/app/pages/      # accueil et configurateur
│   └── nginx.conf          # reverse proxy et sécurité HTTP
├── ako-technologie-backend/
│   └── ako-technologie-backend/
│       ├── src/main/java/  # API, services métier, entités et sécurité
│       └── src/test/java/  # tests unitaires et intégration
├── scripts/
│   └── smoke-test.sh       # vérification de la stack en fonctionnement
├── docker-compose.yml      # environnement complet
├── docker-compose.dev.yml  # exposition locale de PostgreSQL
└── .github/workflows/ci.yml



Prérequis

Docker Desktop ou Docker Engine avec Docker Compose.
Pour le développement hors conteneur :
Node.js 22 et npm ;
JDK 21 ;
Maven Wrapper fourni dans le dépôt.



Installation et lancement

1. Configurer l'environnement

cp .env.example .env

Renseigner au minimum :

DB_PASSWORD : mot de passe PostgreSQL ;
IP_HASH_SALT : secret aléatoire utilisé pour hacher les adresses IP ;
les paramètres SMTP si l'envoi d'e-mails doit être activé ;
ALLOWED_ORIGIN : adresse publique autorisée par CORS.

Ne jamais versionner le fichier .env contenant les vrais secrets.

2. Lancer toute la stack

docker compose up --build -d --wait

Application disponible sur :

Interface : http://localhost:8080
Santé de l'application : http://localhost:8080/api/health
Santé Nginx : http://localhost:8080/healthz

3. Arrêter la stack

docker compose down

Ajouter -v uniquement si les données PostgreSQL doivent être supprimées :

docker compose down -v



Développement local

PostgreSQL seul

docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d db

PostgreSQL est alors exposé uniquement sur 127.0.0.1:5432.

Backend Spring Boot

cd ako-technologie-backend/ako-technologie-backend
./mvnw spring-boot:run

L'API écoute par défaut sur http://localhost:3000.

Frontend Angular

cd ako-technologie
npm ci
npm start

Le frontend est disponible sur http://localhost:4200.



API principale

Méthode
Route
Rôle
GET
/api/health
Vérification de l'état de l'API
POST
/api/devis/preview
Calcul live d'une estimation, sans persistance
POST
/api/devis
Validation, sauvegarde et notification d'une demande
GET
/actuator/health
Health check Spring Boot

Exemple simplifié d'appel de prévisualisation :

{
  "network": {
    "branchCount": 3,
    "vlanSegmentation": true,
    "vpnTunnelCount": 2,
    "firewallTier": "NGFW",
    "managedWifi": true
  },
  "systems": {
    "linuxServerCount": 4,
    "windowsServerCount": 6,
    "activeDirectoryRequired": true,
    "virtualizationCluster": true,
    "backupTier": "OFFSITE"
  },
  "security": {
    "endpointCount": 120,
    "siemMonitoring": true,
    "logRetentionDays": 90,
    "socSla": "BUSINESS_HOURS",
    "vulnScanFrequency": "MONTHLY"
  }
}



Tests et qualité

Frontend

cd ako-technologie
npm test -- --watch=false
npm run build -- --configuration=production

Backend

cd ako-technologie-backend/ako-technologie-backend
CI=true ./mvnw verify

Les tests backend utilisent Testcontainers et nécessitent donc Docker.

Test de la stack complète

docker compose up --build -d --wait
bash scripts/smoke-test.sh

La CI GitHub Actions exécute séparément :

les tests unitaires Angular ;
les tests Maven avec Java 21 ;
la compilation de production frontend ;
la construction des images Docker ;
un smoke test de la stack complète ;
Gitleaks, Trivy et vérification de dépendances.



Mise en production

Avant un déploiement réel :

remplacer les tarifs indicatifs situés sous ako.sizing dans application.yml ;
définir un ALLOWED_ORIGIN correspondant exactement au domaine public ;
remplacer tous les secrets présents dans les fichiers par des variables sécurisées ;
configurer les identifiants SMTP réels ;
placer HTTPS devant Nginx via un proxy ou un load balancer ;
sauvegarder régulièrement le volume PostgreSQL pgdata.



Compétences démontrées

Ce projet illustre :

la conception d'une application Angular moderne ;
la création d'une API REST avec Spring Boot ;
l'utilisation de Java 21 et des bonnes pratiques de validation ;
la modélisation JPA, les migrations Flyway et PostgreSQL ;
l'implémentation d'un moteur de calcul métier déterministe ;
l'intégration d'e-mails transactionnels ;
la prise en compte de la sécurité dès l'architecture ;
la conteneurisation avec Docker et Docker Compose ;
l'automatisation des tests et contrôles dans GitHub Actions ;
la séparation claire entre interface, domaine métier, persistance et infrastructure.
