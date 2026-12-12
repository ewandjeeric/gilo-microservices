package com.gilo.notifications.service.envoi;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import com.gilo.notifications.entite.Canal;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Notifications natives Android et iOS par Firebase Cloud Messaging (API HTTP v1). iOS passe aussi par FCM : la clé
 * APNs d'Apple est déposée dans le projet Firebase. Actif dès que gilo.notifications.fcm.compte-service donne le
 * chemin du fichier JSON du compte de service Firebase ; il remplace alors l'expéditeur de simulation du canal PUSH.
 *
 * <p>Le jeton d'accès Google est obtenu en signant un JWT avec la clé du compte de service (RS256), sans
 * bibliothèque Google, puis gardé jusqu'à une minute avant son expiration.
 */
@Component
@ConditionalOnExpression("!'${gilo.notifications.fcm.compte-service:}'.isBlank()")
public class ExpediteurPushFcm implements Expediteur {

    private static final String PORTEE = "https://www.googleapis.com/auth/firebase.messaging";
    private static final Duration DELAI = Duration.ofSeconds(10);

    private final JsonMapper json = JsonMapper.shared();
    private final HttpClient http;
    private final Clock horloge;
    private final String urlFcm;
    private final String projet;
    private final String compte;
    private final String urlJeton;
    private final PrivateKey cle;

    private String jetonAcces;
    private Instant expiration = Instant.EPOCH;

    @org.springframework.beans.factory.annotation.Autowired
    ExpediteurPushFcm(@Value("${gilo.notifications.fcm.compte-service}") String fichier,
                      @Value("${gilo.notifications.fcm.url:https://fcm.googleapis.com}") String urlFcm,
                      Clock horloge) throws IOException {
        this(Files.readString(Path.of(fichier)), urlFcm, horloge,
                HttpClient.newBuilder().connectTimeout(DELAI).build());
    }

    /** Pour les tests : contenu du compte de service, adresse FCM et client HTTP fournis. */
    ExpediteurPushFcm(String compteService, String urlFcm, Clock horloge, HttpClient http) {
        JsonNode c = json.readTree(compteService);
        this.projet = texte(c, "project_id");
        this.compte = texte(c, "client_email");
        this.urlJeton = c.hasNonNull("token_uri") ? c.get("token_uri").asString() : "https://oauth2.googleapis.com/token";
        this.cle = lireCle(texte(c, "private_key"));
        this.urlFcm = urlFcm.replaceAll("/+$", "");
        this.horloge = horloge;
        this.http = http;
    }

    @Override
    public Canal canal() {
        return Canal.PUSH;
    }

    @Override
    public void envoyer(String destination, String titre, String message) {
        envoyer(destination, titre, message, null);
    }

    /** Le lien (ex. « facture:… ») part dans les données : l'appli ouvre la bonne page au toucher. */
    @Override
    public void envoyer(String jeton, String titre, String message, String lien) {
        Map<String, Object> donnees = new LinkedHashMap<>();
        if (lien != null) {
            donnees.put("lien", lien);
        }
        Map<String, Object> corps = Map.of("message", Map.of(
                "token", jeton,
                "notification", Map.of("title", titre, "body", message),
                "data", donnees,
                "android", Map.of("priority", "HIGH", "notification", Map.of("sound", "default")),
                "apns", Map.of("payload", Map.of("aps", Map.of("sound", "default")))));
        HttpResponse<String> r = appeler(HttpRequest.newBuilder(URI.create(urlFcm + "/v1/projects/" + projet + "/messages:send"))
                .timeout(DELAI)
                .header("Authorization", "Bearer " + jetonAcces())
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(corps)))
                .build());
        if (r.statusCode() / 100 == 2) {
            return;
        }
        String erreur = "FCM " + r.statusCode() + " : " + court(r.body());
        // Jeton périmé ou inconnu : réessayer ne servirait à rien
        if (r.statusCode() == 404 || r.body().contains("UNREGISTERED")
                || (r.statusCode() == 400 && r.body().contains("registration token"))) {
            throw new JetonPushInvalideException(erreur);
        }
        if (r.statusCode() == 401) {
            expiration = Instant.EPOCH; // jeton d'accès refusé : on en redemandera un à la prochaine tentative
        }
        throw new IllegalStateException(erreur);
    }

    private synchronized String jetonAcces() {
        Instant maintenant = Instant.now(horloge);
        if (jetonAcces != null && maintenant.isBefore(expiration.minusSeconds(60))) {
            return jetonAcces;
        }
        String assertion = jwt(maintenant);
        String formulaire = "grant_type=" + URLEncoder.encode("urn:ietf:params:oauth:grant-type:jwt-bearer", StandardCharsets.UTF_8)
                + "&assertion=" + assertion;
        HttpResponse<String> r = appeler(HttpRequest.newBuilder(URI.create(urlJeton))
                .timeout(DELAI)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formulaire))
                .build());
        if (r.statusCode() / 100 != 2) {
            throw new IllegalStateException("Jeton d'accès Google refusé (" + r.statusCode() + ") : " + court(r.body()));
        }
        JsonNode reponse = json.readTree(r.body());
        jetonAcces = reponse.get("access_token").asString();
        expiration = maintenant.plusSeconds(reponse.hasNonNull("expires_in") ? reponse.get("expires_in").asLong() : 3600);
        return jetonAcces;
    }

    /** JWT signé RS256 demandant l'accès à FCM pour une heure. */
    String jwt(Instant maintenant) {
        Base64.Encoder b64 = Base64.getUrlEncoder().withoutPadding();
        String entete = b64.encodeToString(json.writeValueAsBytes(Map.of("alg", "RS256", "typ", "JWT")));
        Map<String, Object> revendications = new LinkedHashMap<>();
        revendications.put("iss", compte);
        revendications.put("scope", PORTEE);
        revendications.put("aud", urlJeton);
        revendications.put("iat", maintenant.getEpochSecond());
        revendications.put("exp", maintenant.getEpochSecond() + 3600);
        String contenu = b64.encodeToString(json.writeValueAsBytes(revendications));
        try {
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initSign(cle);
            s.update((entete + "." + contenu).getBytes(StandardCharsets.US_ASCII));
            return entete + "." + contenu + "." + b64.encodeToString(s.sign());
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("Signature du jeton Google impossible", e);
        }
    }

    private HttpResponse<String> appeler(HttpRequest requete) {
        try {
            return http.send(requete, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("FCM injoignable : " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Envoi FCM interrompu", e);
        }
    }

    private static PrivateKey lireCle(String pem) {
        String base64 = pem.replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        try {
            return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
        } catch (java.security.GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Clé privée du compte de service Firebase illisible", e);
        }
    }

    private static String texte(JsonNode n, String champ) {
        if (!n.hasNonNull(champ)) {
            throw new IllegalStateException("Compte de service Firebase incomplet : « " + champ + " » manquant");
        }
        return n.get(champ).asString();
    }

    private static String court(String s) {
        return s == null ? "" : s.substring(0, Math.min(s.length(), 300));
    }
}
