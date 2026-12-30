# TP 25 : Conteneurisation des Microservices avec Docker + Découverte de services via Consul

**Cours :** Architecture Microservices (Pr. Lachgar, MLIAEdu), cours 7
**Projet :** `tp25-docker-consul/` (Spring Boot 3.3.5, Spring Cloud 2023.0.3, Java 17, Docker Compose)

## L'idée en une phrase

Au lieu de lancer chaque microservice à la main avec des adresses fixes, on met chacun dans une image Docker et on démarre toute l'architecture (MySQL, Consul, Gateway, Client, Voiture, phpMyAdmin) avec **une seule commande**. Consul sert d'annuaire : chaque service s'y inscrit et les autres le trouvent par son nom.

## Structure (étape "Structure de travail recommandée")

```
tp25-docker-consul/
├── docker-compose.yml
├── clientService/      service-client, port 8088, base Micro_ClientDB
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/...         Client (id, nom, age), GET/POST /api/client
├── voitureService/     service-voiture, port 8089, base Micro_VoitureDB
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/...         Voiture (marque, modele, matricule, clientId), GET/POST /api/voiture
└── gatewayService/     gateway, port 8888
    ├── Dockerfile
    ├── pom.xml
    └── src/...         routes créées depuis Consul : /service-client/**, /service-voiture/**
```

Le TP part de l'architecture Client / Voiture / Gateway déjà migrée vers Consul (TP 23). Je l'ai réécrite proprement pour que le dossier se lance seul : chaque service a `spring-cloud-starter-consul-discovery` et Actuator (Consul appelle `/actuator/health` pour savoir si le service va bien). `voitureService` appelle le client par son nom Consul, `http://service-client/api/client/{id}`, avec un `RestTemplate` `@LoadBalanced` : aucune IP en dur. Des données de test sont ajoutées au démarrage (3 clients, 3 voitures).

## Lancer le TP sur ton PC (CMD)

Docker Desktop doit être démarré. Les ports 8500, 3306, 8081, 8888, 8088 et 8089 doivent être libres (étape Prérequis). Si le TP 27 ou ton Jenkins tournent, arrête-les d'abord.

```bat
cd C:\Users\HP\Desktop\5eme-ANNEE\S1\microservice\tp-cours7\TP25\tp25-docker-consul
docker --version
docker compose version
docker build -t client-service:1.0 ./clientService
docker compose up -d --build
docker compose ps
```

Le premier build télécharge Maven et les dépendances dans Docker : compte quelques minutes. Attends ensuite environ 30 secondes que MySQL et les services démarrent.

## Les étapes, expliquées simplement

### Étape 1 : pourquoi Docker en microservices
Chaque service embarque sa propre JVM et sa configuration dans une image. Le même `docker compose up` marche sur n'importe quel PC, sans installer MySQL ni Consul.

### Étape 2 et 3 : le Dockerfile multi-stage
- **Image "builder"** (`maven:3.9.9-eclipse-temurin-17`) : elle contient Maven, copie `src` et `pom.xml`, et lance `mvn clean package`. Elle sert seulement à **compiler**.
- **Image "runtime"** (`eclipse-temurin:17-jre-jammy`) : une image Java légère, sans Maven, qui reçoit seulement le `.jar` et le **lance** avec `java -jar`.

Le même Dockerfile est copié dans les 3 dossiers, seul le nom du jar change (`client-service.jar`, `voiture-service.jar`, `gateway-service.jar`).

### Étape 4 : test rapide d'une image
`docker build -t client-service:1.0 ./clientService` doit finir sans erreur Maven. Si Docker dit "Cannot find pom.xml", c'est que la commande n'est pas lancée depuis le dossier racine.

### Étape 5 : docker-compose.yml
C'est le fichier de l'énoncé. Point clé : **dans Docker, `localhost` désigne le conteneur lui-même**. Pour joindre MySQL, un service utilise donc `jdbc:mysql://mysql:3306/...` (le nom du service dans le compose), et pour Consul `SPRING_CLOUD_CONSUL_HOST: consul`. Ces variables d'environnement remplacent les valeurs `localhost` de `application.yml`.

### Étape 6 et 7 : lancer et vérifier

1. **Consul :** ouvre http://localhost:8500, menu Services. On voit `gateway`, `service-client`, `service-voiture`, chacun avec un contrôle de santé vert ("passing").
2. **phpMyAdmin :** ouvre http://localhost:8081, serveur `mysql`, utilisateur `root`, mot de passe `root`. Les bases `Micro_ClientDB` et `Micro_VoitureDB` sont là.
3. **Ports :**

```bat
curl -s http://localhost:8088/api/client
curl -s http://localhost:8089/api/voiture/1
curl -s http://localhost:8888/service-client/api/client/2
curl -s http://localhost:8888/service-voiture/api/voiture
```

`/api/voiture/1` renvoie la voiture **avec son client** : voiture-service a trouvé service-client grâce à Consul. Les deux dernières passent par la Gateway, qui crée ses routes à partir de Consul.

### Étape 8 : mini défis

- **Défi 1 :** `docker compose restart client-service`. Pendant quelques secondes, service-client disparaît de Consul et la Gateway répond 404 sur `/service-client/...`. Environ 11 secondes plus tard, il revient "passing" et la route remarche.
- **Défi 2 :** `docker compose logs -f gateway-service`. On y lit le démarrage Spring Boot, `Netty started on port 8888`, puis `Registering service with consul: NewService{id='gateway-8888', name='gateway' ...}`.

## Deux corrections par rapport à l'énoncé

1. **Dockerfile.** L'énoncé copie le jar avec `COPY ${JAR_FILE} ...` : cette ligne cherche le jar sur ton PC, pas dans l'image "builder", donc le build échoue si tu n'as pas fait `mvn package` avant. J'ai mis `COPY --from=builder /app/target/*.jar ...`. Et l'image `openjdk:17-jdk-alpine` n'existe plus sur Docker Hub : je l'ai remplacée par `eclipse-temurin:17-jre-jammy`.
2. **Attente de MySQL.** MySQL met une vingtaine de secondes à démarrer. Avec un simple `depends_on`, Client et Voiture essaient de s'y connecter trop tôt et s'arrêtent. J'ai ajouté un `healthcheck` à MySQL et `condition: service_healthy` pour Client et Voiture (la "wait strategy" du TP 26).

Tout le reste du `docker-compose.yml` est celui de l'énoncé.

## Captures (dossier `captures/`)

Chaque capture existe en `.png` et en `.txt` (sortie réelle du terminal).

| Fichier | Ce qu'elle montre |
|---|---|
| `01-etape4-docker-build` | `docker build -t client-service:1.0` réussi |
| `02-etape6-docker-compose-ps` | les 6 conteneurs démarrés |
| `03-verif1-consul-services` | les 3 services inscrits dans Consul, santé "passing" |
| `04-verif2-bases-mysql` | phpMyAdmin répond, bases `Micro_ClientDB` et `Micro_VoitureDB` |
| `05-verif3-ports-et-gateway` | appels directs 8088 / 8089 et via la Gateway 8888 |
| `06-defi1-restart-client` | redémarrage de client-service vu depuis Consul |
| `07-defi2-logs-gateway` | logs de la Gateway : démarrage et inscription dans Consul |

| `08-consul-ui-services` | page web de Consul (http://localhost:8500) : consul, gateway, service-client, service-voiture en vert |
| `09-phpmyadmin-micro-clientdb` | phpMyAdmin (http://localhost:8081) : table `client` de `Micro_ClientDB` avec 3 clients |

### Consul : les services inscrits et en bonne santé

![Services dans Consul](captures/08-consul-ui-services.png)

### phpMyAdmin : la base Micro_ClientDB

![Table client dans phpMyAdmin](captures/09-phpmyadmin-micro-clientdb.png)

### Les autres étapes

![docker build](captures/01-etape4-docker-build.png)
![docker compose ps](captures/02-etape6-docker-compose-ps.png)
![Bases MySQL](captures/04-verif2-bases-mysql.png)
![Ports et Gateway](captures/05-verif3-ports-et-gateway.png)
![Défi 1 : restart client](captures/06-defi1-restart-client.png)
![Défi 2 : logs Gateway](captures/07-defi2-logs-gateway.png)

## Si Maven n'arrive pas à télécharger dans Docker

Derrière un proxy ou avec une connexion lente, `mvn` peut échouer à l'intérieur de Docker ("Could not transfer artifact"). On compile alors sur le PC (JDK 17 ou plus) et Docker copie seulement le JAR, grâce à `Dockerfile.jar` et `docker-compose.jar.yml` :

```powershell
cd clientService; mvn clean package -DskipTests; cd ..
cd voitureService; mvn clean package -DskipTests; cd ..
cd gatewayService; mvn clean package -DskipTests; cd ..
docker compose -f docker-compose.yml -f docker-compose.jar.yml up -d --build
```

## Pour arrêter

```bat
docker compose down
```
