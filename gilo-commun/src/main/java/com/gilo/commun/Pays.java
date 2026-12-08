package com.gilo.commun;

import java.text.Collator;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pays proposés à l'inscription, avec leur indicatif téléphonique international.
 * Le code est le code ISO 3166-1 alpha-2 (ex. CM) ; le nom est traduit par le JDK dans la langue demandée.
 */
public final class Pays {

    /** Pays par défaut quand aucun n'est choisi. */
    public static final String DEFAUT = "CM";

    /** Un pays tel que présenté dans la liste déroulante. */
    public record Entree(String code, String nom, String indicatif) {
    }

    private static final Map<String, String> INDICATIFS = new LinkedHashMap<>();

    static {
        // Afrique centrale (CEMAC et voisins)
        ajouter("+237", "CM");
        ajouter("+241", "GA");
        ajouter("+242", "CG");
        ajouter("+243", "CD");
        ajouter("+235", "TD");
        ajouter("+236", "CF");
        ajouter("+240", "GQ");
        ajouter("+239", "ST");
        ajouter("+234", "NG");
        // Afrique de l'Ouest
        ajouter("+225", "CI");
        ajouter("+221", "SN");
        ajouter("+223", "ML");
        ajouter("+226", "BF");
        ajouter("+227", "NE");
        ajouter("+228", "TG");
        ajouter("+229", "BJ");
        ajouter("+224", "GN");
        ajouter("+245", "GW");
        ajouter("+220", "GM");
        ajouter("+222", "MR");
        ajouter("+233", "GH");
        ajouter("+231", "LR");
        ajouter("+232", "SL");
        ajouter("+238", "CV");
        // Afrique du Nord
        ajouter("+212", "MA");
        ajouter("+213", "DZ");
        ajouter("+216", "TN");
        ajouter("+218", "LY");
        ajouter("+20", "EG");
        // Afrique de l'Est et australe
        ajouter("+250", "RW");
        ajouter("+257", "BI");
        ajouter("+254", "KE");
        ajouter("+255", "TZ");
        ajouter("+256", "UG");
        ajouter("+251", "ET");
        ajouter("+253", "DJ");
        ajouter("+252", "SO");
        ajouter("+249", "SD");
        ajouter("+211", "SS");
        ajouter("+291", "ER");
        ajouter("+244", "AO");
        ajouter("+260", "ZM");
        ajouter("+263", "ZW");
        ajouter("+265", "MW");
        ajouter("+258", "MZ");
        ajouter("+261", "MG");
        ajouter("+230", "MU");
        ajouter("+248", "SC");
        ajouter("+269", "KM");
        ajouter("+27", "ZA");
        ajouter("+264", "NA");
        ajouter("+267", "BW");
        ajouter("+266", "LS");
        ajouter("+268", "SZ");
        // Europe
        ajouter("+33", "FR");
        ajouter("+32", "BE");
        ajouter("+41", "CH");
        ajouter("+352", "LU");
        ajouter("+377", "MC");
        ajouter("+49", "DE");
        ajouter("+44", "GB");
        ajouter("+353", "IE");
        ajouter("+34", "ES");
        ajouter("+351", "PT");
        ajouter("+39", "IT");
        ajouter("+31", "NL");
        ajouter("+43", "AT");
        ajouter("+45", "DK");
        ajouter("+46", "SE");
        ajouter("+47", "NO");
        ajouter("+358", "FI");
        ajouter("+48", "PL");
        ajouter("+420", "CZ");
        ajouter("+40", "RO");
        ajouter("+30", "GR");
        ajouter("+90", "TR");
        ajouter("+7", "RU");
        ajouter("+380", "UA");
        // Amériques
        ajouter("+1", "US");
        ajouter("+1", "CA");
        ajouter("+52", "MX");
        ajouter("+55", "BR");
        ajouter("+54", "AR");
        ajouter("+57", "CO");
        ajouter("+56", "CL");
        ajouter("+51", "PE");
        ajouter("+509", "HT");
        // Asie et Moyen-Orient
        ajouter("+86", "CN");
        ajouter("+81", "JP");
        ajouter("+82", "KR");
        ajouter("+91", "IN");
        ajouter("+971", "AE");
        ajouter("+966", "SA");
        ajouter("+974", "QA");
        ajouter("+961", "LB");
        ajouter("+972", "IL");
        // Océanie
        ajouter("+61", "AU");
        ajouter("+64", "NZ");
    }

    private Pays() {
    }

    private static void ajouter(String indicatif, String code) {
        INDICATIFS.put(code, indicatif);
    }

    /** Indique si le code ISO fait partie des pays proposés (sans tenir compte de la casse). */
    public static boolean estConnu(String code) {
        return code != null && INDICATIFS.containsKey(code.trim().toUpperCase(Locale.ROOT));
    }

    /**
     * Code ISO en majuscules ; {@link #DEFAUT} si le code est vide.
     *
     * @throws IllegalArgumentException si le pays n'est pas proposé
     */
    public static String normaliser(String code) {
        if (code == null || code.isBlank()) {
            return DEFAUT;
        }
        String c = code.trim().toUpperCase(Locale.ROOT);
        if (!INDICATIFS.containsKey(c)) {
            throw new IllegalArgumentException("Pays non pris en charge : " + code);
        }
        return c;
    }

    /** Indicatif international du pays, ex. "+237" pour CM. */
    public static String indicatif(String code) {
        return INDICATIFS.get(normaliser(code));
    }

    /** Pays où le 0 initial fait partie du numéro et est conservé après l'indicatif. */
    private static final java.util.Set<String> GARDENT_0 = java.util.Set.of("CI", "CG", "IT");

    /** Indique si le 0 initial d'un numéro national est conservé (ex. +225 07 01 02 03 04). */
    public static boolean garde0Initial(String code) {
        return GARDENT_0.contains(normaliser(code));
    }

    /** Liste des pays triée par nom dans la langue demandée ("fr" ou "en"). */
    public static List<Entree> liste(String langue) {
        Locale locale = Locale.forLanguageTag(langue == null || langue.isBlank() ? "fr" : langue);
        Collator tri = Collator.getInstance(locale);
        return INDICATIFS.entrySet().stream()
                .map(e -> new Entree(e.getKey(), nomDuPays(e.getKey(), locale), e.getValue()))
                .sorted(Comparator.comparing(Entree::nom, tri))
                .toList();
    }

    /** Nom du pays dans la langue demandée (Locale.Builder : compatible Java 17). */
    private static String nomDuPays(String code, Locale langue) {
        return new Locale.Builder().setRegion(code).build().getDisplayCountry(langue);
    }
}
