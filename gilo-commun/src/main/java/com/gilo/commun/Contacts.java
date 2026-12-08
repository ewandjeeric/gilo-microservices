package com.gilo.commun;

import java.util.Locale;
import java.util.regex.Pattern;

/** Normalisation des numéros de téléphone et des adresses e-mail. Sans dépendance au framework. */
public final class Contacts {

    private static final Pattern TELEPHONE = Pattern.compile("^\\+\\d{8,15}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private Contacts() {
    }

    /**
     * Normalise un numéro au format international. Un numéro camerounais à 9 chiffres
     * (6XX XX XX XX ou 2XX XX XX XX) reçoit l'indicatif +237.
     *
     * @throws IllegalArgumentException si le numéro n'est pas valide
     */
    public static String normaliserTelephone(String brut) {
        if (brut == null) {
            throw new IllegalArgumentException("Numéro de téléphone manquant");
        }
        String n = brut.replaceAll("[\\s.()-]", "");
        if (n.startsWith("00")) {
            n = "+" + n.substring(2);
        }
        if (n.matches("^[26]\\d{8}$")) {
            n = "+237" + n;
        } else if (n.matches("^237\\d{9}$")) {
            n = "+" + n;
        }
        if (!TELEPHONE.matcher(n).matches()) {
            throw new IllegalArgumentException("Numéro de téléphone invalide : " + brut);
        }
        return n;
    }

    /**
     * Normalise un numéro saisi pour le pays choisi : un numéro national reçoit l'indicatif du pays
     * (le 0 initial est retiré, ex. 06 12 34 56 78 en France devient +33612345678, sauf dans les
     * pays où il fait partie du numéro : Côte d'Ivoire, Congo, Italie) ; un numéro
     * déjà au format international doit commencer par l'indicatif de ce pays.
     *
     * @param pays code ISO 3166-1 alpha-2 (ex. CM) ; vide = {@link Pays#DEFAUT}
     * @throws IllegalArgumentException si le pays n'est pas pris en charge ou si le numéro n'est pas valide
     */
    public static String normaliserTelephone(String brut, String pays) {
        if (brut == null) {
            throw new IllegalArgumentException("Numéro de téléphone manquant");
        }
        String indicatif = Pays.indicatif(pays);
        String n = brut.replaceAll("[\\s.()-]", "");
        if (n.startsWith("00")) {
            n = "+" + n.substring(2);
        }
        if (n.startsWith("+")) {
            if (!n.startsWith(indicatif)) {
                throw new IllegalArgumentException("Le numéro " + brut + " ne correspond pas à l'indicatif "
                        + indicatif + " du pays choisi");
            }
        } else {
            if (n.startsWith("0") && !Pays.garde0Initial(pays)) {
                n = n.substring(1);
            }
            n = indicatif + n;
        }
        if (!TELEPHONE.matcher(n).matches()) {
            throw new IllegalArgumentException("Numéro de téléphone invalide : " + brut);
        }
        return n;
    }

    /** @throws IllegalArgumentException si l'adresse n'est pas valide */
    public static String normaliserEmail(String brut) {
        if (brut == null) {
            throw new IllegalArgumentException("Adresse e-mail manquante");
        }
        String e = brut.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(e).matches()) {
            throw new IllegalArgumentException("Adresse e-mail invalide : " + brut);
        }
        return e;
    }

    /** Indique si le contact saisi ressemble à une adresse e-mail plutôt qu'à un numéro. */
    public static boolean estEmail(String contact) {
        return contact != null && contact.contains("@");
    }

    /** Normalise un contact, téléphone ou e-mail. */
    public static String normaliser(String contact) {
        return estEmail(contact) ? normaliserEmail(contact) : normaliserTelephone(contact);
    }
}
