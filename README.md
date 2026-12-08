# GILO – backend en micro-services (phase 1)

Conforme au cahier des charges V 2.1 et au dossier d'analyse technique V 2.0 : quatre micro-services
Spring Boot derrière une passerelle d'API, une base PostgreSQL par service, des événements RabbitMQ
et une authentification développée dans GILO (sans Keycloak).

## Démarrer

Prérequis : Docker (ou JDK 17+ et Maven 3.9 pour lancer les services un par un).

```bash
cp .env.exemple .env            # changer les secrets
docker compose up -d --build    # PostgreSQL, RabbitMQ, 4 services, passerelle, Nginx
docker compose logs -f svc-notifications   # codes SMS simulés en développement
```

- API : http://localhost/api/v1 (Nginx → passerelle)
- Console RabbitMQ : http://localhost:15672
- Boîte e-mail de développement (Mailpit) : http://localhost:8025
- Tests : `mvn test` ; scénario complet : `postman/GILO-API-v1.postman_collection.json`

Lancer un service seul pendant le développement :

```bash
docker compose up -d postgres rabbitmq
cd svc-logements && mvn spring-boot:run   # idem pour les autres services, la passerelle en dernier
```

`gilo-commun` n'est pas un artefact à télécharger ni à installer : chaque service compile directement les
sources du répertoire local `../gilo-commun` (build-helper-maven-plugin, voir le pom de chaque service), et
hérite de ses dépendances par le pom parent. Le dépôt doit donc garder sa structure (services et gilo-commun
côte à côte). Dans l'IDE, ouvrir le `pom.xml` racine.

## Lancement local (sans Docker pour les services)

Ports : passerelle 8880, utilisateurs 8881, logements 8882, facturation 8883, notifications 8884.
Base PostgreSQL `gilodb` (localhost:5433, utilisateur `gilouser`) : chaque service travaille dans **son propre
schéma** (`utilisateurs`, `logements`, `facturation`, `notifications`), créé par Flyway au premier démarrage.
L'utilisateur `gilouser` doit donc avoir le droit de créer des schémas dans `gilodb`.

1. Dans chaque dossier `svc-*`, copier `application-local.yml.exemple` en `application-local.yml` et y mettre le
   mot de passe de la base (et, pour svc-utilisateurs, les clés). Ce fichier n'est jamais versionné.
2. Démarrer RabbitMQ (et Mailpit pour les e-mails) : `docker compose up -d rabbitmq mailpit`.
3. Lancer svc-utilisateurs, puis les autres services, puis la passerelle.

Toutes les valeurs se surchargent aussi par variables d'environnement (`DB_URL`, `DB_USER`, `DB_PASSWORD`,
`RABBITMQ_*`, `GILO_AUTH_EMETTEUR`, `GILO_JWKS_URI`, `PORT`…). `GILO_AUTH_EMETTEUR` (défaut `http://localhost`)
doit avoir la même valeur pour tous les services et la passerelle.

## Organisation du dépôt

| Module | Port | Base | Rôle |
|---|---|---|---|
| `gilo-commun` | – | – | Sources partagées, compilées dans chaque service : erreurs, sécurité JWT, événements (outbox, réception idempotente), journal, contrats d'événements |
| `passerelle-api` | 8080 | – | Spring Cloud Gateway : vérification des jetons, routage, limites de débit, identifiant de corrélation |
| `svc-utilisateurs` | 8081 | gilo_utilisateurs | Inscription, connexion, jetons, MFA, mot de passe, profil, collaborateurs |
| `svc-logements` | 8082 | gilo_logements | Logements, photos, partage, locations |
| `svc-facturation` | 8083 | gilo_facturation | Factures, paiements partiels et d'avance, reçus, quittances, rappels et relances |
| `svc-notifications` | 8084 | gilo_notifications | Centre de notifications, push, SMS, e-mail, nouvelles tentatives |

Chaque service suit la même structure : `entite`, `repository`, `service`, `web` (et `domaine`, `pdf` pour la
facturation). La classe principale est dans le package `com.gilo` pour inclure `gilo-commun`.

## Échanges entre services

- **Aucun appel direct entre services en phase 1.** Chaque service garde une copie locale des informations des
  autres dont il a besoin (ex. la facturation connaît le loyer et les gestionnaires de chaque logement).
- **Publication fiable** : `PublicateurEvenements.publier(...)` écrit l'événement dans la table `evenement_sortant`
  de la même transaction ; `RelaisEvenements` l'envoie chaque seconde sur l'échange `gilo.evenements`.
- **Réception** : une méthode annotée `@EcouteEvenement` reçoit l'événement dans une transaction ; son identifiant
  est noté dans `evenement_traite`, un doublon est ignoré. Après 3 échecs, le message part dans la file
  `gilo.<service>.rejets`.
- Contrats : `gilo-commun/.../evenements/contrats` (on ajoute des champs, on n'en retire jamais).

| Événement | Émetteur | Consommateurs |
|---|---|---|
| UtilisateurInscrit, ContactModifie | utilisateurs | logements, facturation, notifications |
| CodeVerificationDemande, InvitationCollaborateur | utilisateurs | notifications |
| CollaborationActivee, CollaborationRetiree | utilisateurs | logements, facturation, notifications |
| LogementCree, LogementModifie, LogementSupprime | logements | utilisateurs, facturation, notifications |
| LocationDemarree, LocationTerminee | logements | facturation, notifications |
| FactureEmise, PaiementEnregistre | facturation | logements, notifications |
| PaiementAnnule, RappelEcheance, RelanceImpaye | facturation | notifications |

## Authentification

- `GET /api/v1/auth/pays?langue=fr` : pays proposés à l'inscription (code ISO, nom, indicatif).
- `POST /api/v1/auth/inscription` (champ `pays`, code ISO à 2 lettres, `CM` par défaut, qui donne l'indicatif du numéro saisi ; champ facultatif `canal` : `EMAIL` ou `SMS` pour le code) puis `/verification` (le compte est activé et connecté), `/connexion`,
  `/jetons/renouvellement`, `/deconnexion`, `/mot-de-passe/oubli`, `/mot-de-passe/reinitialisation`,
  `/mfa/verification` ; `GET /.well-known/jwks.json`.
- Compte connecté : `/api/v1/moi`, `/moi/photo`, `/moi/contact`, `/moi/mot-de-passe`, `/moi/mfa/activation`,
  `/moi/mfa/confirmation`, `/moi/mfa/desactivation`.
- Jeton d'accès JWT ES256 de 15 minutes (claims `sub`, `roles`, `sid`, `amr`), vérifié par la passerelle puis par
  chaque service avec la clé publique. Jeton de renouvellement opaque (empreinte SHA-256 en base), remplacé à
  chaque usage ; la réutilisation d'un jeton déjà remplacé ferme toute la session.
- Mots de passe Argon2id ; verrouillage 15 minutes après 5 échecs ; 5 codes SMS par contact et par heure ;
  10 requêtes par minute et par adresse IP sur `/api/v1/auth/**` (passerelle).
- MFA TOTP (RFC 6238) avec 10 codes de secours ; secret chiffré en AES-256-GCM.

Secrets à fournir en production (voir `.env.exemple`) : `GILO_AUTH_CLE_SIGNATURE` (JWK EC P-256 avec partie
privée), `GILO_AUTH_SECRET_CODES`, `GILO_AUTH_CLE_MFA`. Sans clé de signature, une clé temporaire est générée
au démarrage (développement seulement : les jetons deviennent invalides au redémarrage, et un seul exemplaire
de svc-utilisateurs est alors possible).

## Bases de données

Flyway crée au démarrage les tables manquantes de chaque service (scripts idempotents `if not exists`) :
`db/commun/V0_1__tables_communes.sql` (fourni par gilo-commun : outbox, événements traités, journal) puis
`db/migration/V1__schema_<service>.sql`.

## À brancher avant la production

- E-mail : envoi SMTP réel déjà en place (variables `SMTP_*` du `.env`).
- SMS et push (Firebase Cloud Messaging) : déclarer un bean `Expediteur` par canal dans svc-notifications ;
  il remplace automatiquement la simulation.
- TLS sur Nginx, secrets, sauvegardes de PostgreSQL et des volumes de fichiers.
- Limite de débit partagée (Redis) si plusieurs exemplaires de la passerelle tournent.
- Phase 2 : svc-administration (journal consolidé, console), recherche, signalements, paiement mobile.
