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

    /**
     * Montant suivi du symbole de la devise du logement (code ISO 4217) : « 75 000 FCFA », « 450 € ». Sans devise
     * (copie antérieure à son ajout), le franc CFA. Le naira s'écrit « NGN », lisible aussi par SMS.
     */
    static String montant(long montant, String devise) {
        return String.format(java.util.Locale.FRANCE, "%,d", montant).replace(' ', ' ').replace(' ', ' ')
                + " " + symbole(devise);
    }

    static String symbole(String devise) {
        if (devise == null) {
            return "FCFA";
        }
        return switch (devise) {
            case "XAF", "XOF" -> "FCFA";
            case "EUR" -> "€";
            case "USD" -> "$";
            case "GBP" -> "£";
            default -> devise;
        };
    }

}
