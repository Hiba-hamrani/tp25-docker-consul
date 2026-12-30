@echo off
rem Compile les 3 services sur le PC, puis lance tout avec Docker
cd /d "%~dp0clientService" && call mvn clean package -DskipTests || goto :erreur
cd /d "%~dp0voitureService" && call mvn clean package -DskipTests || goto :erreur
cd /d "%~dp0gatewayService" && call mvn clean package -DskipTests || goto :erreur
cd /d "%~dp0"
docker compose -f docker-compose.yml -f docker-compose.jar.yml up -d --build
docker compose ps
goto :eof
:erreur
echo Echec de la compilation Maven, envoie le message d'erreur.
