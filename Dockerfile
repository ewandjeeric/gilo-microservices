# syntax=docker/dockerfile:1
# Image d'un service GILO : docker build --build-arg SERVICE=svc-logements -t gilo/svc-logements .
ARG SERVICE

# ---- Construction ----
# Le service est construit avec ses modules frères (-am : gilo-commun) dans le même réacteur Maven.
# Le dépôt Maven local est gardé en cache entre deux constructions (BuildKit).
FROM maven:3.9-eclipse-temurin-21 AS construction
ARG SERVICE
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl ${SERVICE} -am package -DskipTests

# ---- Exécution ----
FROM eclipse-temurin:21-jre
ARG SERVICE
RUN useradd --system --uid 10001 gilo && mkdir -p /donnees/fichiers && chown -R gilo /donnees
USER gilo
WORKDIR /app
COPY --from=construction /src/${SERVICE}/target/${SERVICE}.jar app.jar
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -Duser.timezone=Africa/Douala" \
    STOCKAGE_RACINE=/donnees/fichiers
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s \
  CMD wget -qO- http://localhost:${PORT:-8080}/actuator/health || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
