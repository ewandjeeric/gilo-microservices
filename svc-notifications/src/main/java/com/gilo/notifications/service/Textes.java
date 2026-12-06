package com.gilo.notifications.service;


/** Textes des notifications en français et en anglais (langue choisie dans le profil). */
public final class Textes {

    public record Rendu(String titre, String texte) {
    }

    /** Message à rendre dans la langue du destinataire. */
    public record Message(String titreFr, String texteFr, String titreEn, String texteEn) {
        public Rendu rendre(String langue) {
            return "en".equalsIgnoreCase(langue) ? new Rendu(titreEn, texteEn) : new Rendu(titreFr, texteFr);
        }
    }

    private Textes() {
    }

    static Message message(String titreFr, String texteFr, String titreEn, String texteEn) {
        return new Message(titreFr, texteFr, titreEn, texteEn);
    }

    static String fcfa(long montant) {
        return String.format(java.util.Locale.FRANCE, "%,d", montant).replace(' ', ' ').replace(' ', ' ')
                + " FCFA";
    }

}
