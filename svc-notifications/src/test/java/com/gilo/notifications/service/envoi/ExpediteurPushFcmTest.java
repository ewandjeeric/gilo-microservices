package com.gilo.notifications.service.envoi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Flow;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Envoi FCM avec un faux client HTTP (Google et FCM simulés) : jeton d'accès signé, contenu du message, jeton périmé. */
class ExpediteurPushFcmTest {

    private static final Instant T0 = Instant.parse("2026-12-12T10:00:00Z");
    private final JsonMapper json = JsonMapper.shared();

    private static final String URL = "https://faux-google.test";
    private KeyPair cles;
    private final List<String> appelsJeton = new ArrayList<>();
    private final List<String> messages = new ArrayList<>();
    /** Réponse de FCM au prochain envoi : statut et corps. */
    private int statutFcm = 200;
    private String corpsFcm = "{\"name\":\"projects/gilo-essai/messages/1\"}";

    @BeforeEach
    void preparer() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        cles = g.generateKeyPair();
    }

    private ExpediteurPushFcm expediteur() {
        String pem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(cles.getPrivate().getEncoded()) + "\n-----END PRIVATE KEY-----\n";
        String compte = json.writeValueAsString(Map.of("type", "service_account", "project_id", "gilo-essai",
                "client_email", "gilo@gilo-essai.iam.gserviceaccount.com", "private_key", pem, "token_uri", URL + "/token"));
        return new ExpediteurPushFcm(compte, URL, Clock.fixed(T0, ZoneOffset.UTC), new FauxClient());
    }

    /** Répond comme Google (/token) et FCM (messages:send) et garde les requêtes reçues. */
    private final class FauxClient extends HttpClient {
        @Override
        @SuppressWarnings("unchecked")
        public <T> HttpResponse<T> send(HttpRequest requete, HttpResponse.BodyHandler<T> h) {
            String corps = lireCorps(requete);
            String chemin = requete.uri().getPath();
            if (chemin.equals("/token")) {
                appelsJeton.add(corps);
                return (HttpResponse<T>) reponse(requete, 200, "{\"access_token\":\"acces-1\",\"expires_in\":3600}");
            }
            assertEquals("/v1/projects/gilo-essai/messages:send", chemin);
            messages.add(requete.headers().firstValue("Authorization").orElse("") + "\n" + corps);
            return (HttpResponse<T>) reponse(requete, statutFcm, corpsFcm);
        }

        @Override public Optional<CookieHandler> cookieHandler() { return Optional.empty(); }
        @Override public Optional<Duration> connectTimeout() { return Optional.empty(); }
        @Override public Redirect followRedirects() { return Redirect.NEVER; }
        @Override public Optional<ProxySelector> proxy() { return Optional.empty(); }
        @Override public SSLContext sslContext() { return null; }
        @Override public SSLParameters sslParameters() { return null; }
        @Override public Optional<Authenticator> authenticator() { return Optional.empty(); }
        @Override public Version version() { return Version.HTTP_1_1; }
        @Override public Optional<Executor> executor() { return Optional.empty(); }
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest r, HttpResponse.BodyHandler<T> h) {
            throw new UnsupportedOperationException();
        }
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest r, HttpResponse.BodyHandler<T> h,
                                                                       HttpResponse.PushPromiseHandler<T> p) {
            throw new UnsupportedOperationException();
        }
    }

    /** Corps d'une requête construite avec BodyPublishers.ofString. */
    private static String lireCorps(HttpRequest requete) {
        StringBuilder sb = new StringBuilder();
        requete.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<ByteBuffer>() {
            @Override public void onSubscribe(Flow.Subscription s) { s.request(Long.MAX_VALUE); }
            @Override public void onNext(ByteBuffer b) { sb.append(StandardCharsets.UTF_8.decode(b)); }
            @Override public void onError(Throwable t) { throw new IllegalStateException(t); }
            @Override public void onComplete() { }
        });
        return sb.toString();
    }

    private static HttpResponse<String> reponse(HttpRequest requete, int statut, String corps) {
        return new HttpResponse<>() {
            @Override public int statusCode() { return statut; }
            @Override public HttpRequest request() { return requete; }
            @Override public Optional<HttpResponse<String>> previousResponse() { return Optional.empty(); }
            @Override public HttpHeaders headers() { return HttpHeaders.of(Map.of(), (a, b) -> true); }
            @Override public String body() { return corps; }
            @Override public Optional<SSLSession> sslSession() { return Optional.empty(); }
            @Override public URI uri() { return requete.uri(); }
            @Override public HttpClient.Version version() { return HttpClient.Version.HTTP_1_1; }
        };
    }

    @Test
    void envoieLaNotificationAvecSonLien() {
        expediteur().envoyer("jeton-telephone", "Facture émise", "Votre loyer de décembre est disponible.", "facture:f1");

        assertEquals(1, messages.size());
        String[] m = messages.get(0).split("\n", 2);
        assertEquals("Bearer acces-1", m[0]);
        JsonNode message = json.readTree(m[1]).get("message");
        assertEquals("jeton-telephone", message.get("token").asString());
        assertEquals("Facture émise", message.get("notification").get("title").asString());
        assertEquals("Votre loyer de décembre est disponible.", message.get("notification").get("body").asString());
        assertEquals("facture:f1", message.get("data").get("lien").asString());
        assertEquals("HIGH", message.get("android").get("priority").asString());
    }

    @Test
    void jetonDAccesSigneParLeCompteDeServiceEtReutilise() throws Exception {
        ExpediteurPushFcm e = expediteur();
        e.envoyer("a", "t", "m", null);
        e.envoyer("b", "t", "m", null);

        assertEquals(1, appelsJeton.size(), "le jeton d'accès est gardé jusqu'à son expiration");
        String formulaire = URLDecoder.decode(appelsJeton.get(0), StandardCharsets.UTF_8);
        assertTrue(formulaire.startsWith("grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion="));
        String[] jwt = formulaire.substring(formulaire.indexOf("assertion=") + 10).split("\\.");
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initVerify(cles.getPublic());
        s.update((jwt[0] + "." + jwt[1]).getBytes(StandardCharsets.US_ASCII));
        assertTrue(s.verify(Base64.getUrlDecoder().decode(jwt[2])), "signature RS256 valide");
        JsonNode revendications = json.readTree(Base64.getUrlDecoder().decode(jwt[1]));
        assertEquals("gilo@gilo-essai.iam.gserviceaccount.com", revendications.get("iss").asString());
        assertEquals("https://www.googleapis.com/auth/firebase.messaging", revendications.get("scope").asString());
        assertEquals(T0.getEpochSecond() + 3600, revendications.get("exp").asLong());
    }

    @Test
    void jetonPerimeSignalePourOublierLAppareil() {
        statutFcm = 404;
        corpsFcm = "{\"error\":{\"status\":\"NOT_FOUND\",\"details\":[{\"errorCode\":\"UNREGISTERED\"}]}}";
        assertThrows(JetonPushInvalideException.class, () -> expediteur().envoyer("vieux", "t", "m", null));
    }

    @Test
    void autreErreurRetentee() {
        statutFcm = 503;
        corpsFcm = "{\"error\":{\"status\":\"UNAVAILABLE\"}}";
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> expediteur().envoyer("j", "t", "m", null));
        assertTrue(ex.getMessage().startsWith("FCM 503"));
    }
}
