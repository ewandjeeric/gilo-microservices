package com.gilo.notifications.service;

import java.time.format.DateTimeFormatter;

import com.gilo.commun.evenements.EcouteEvenement;
import org.springframework.stereotype.Component;

import com.gilo.commun.evenements.contrats.AlerteFacture;
import com.gilo.commun.evenements.contrats.FactureEmise;
import com.gilo.commun.evenements.contrats.InvitationCollaborateur;
import com.gilo.commun.evenements.contrats.LocationTerminee;
import com.gilo.commun.evenements.contrats.PaiementAnnule;
import com.gilo.commun.evenements.contrats.PaiementEnregistre;
import com.gilo.notifications.service.NotificationService.Portee;
import com.gilo.commun.evenements.contrats.CodeVerificationDemande;

import static com.gilo.notifications.service.Textes.montant;
import static com.gilo.notifications.service.Textes.message;

/**
 * Traduit les événements reçus de RabbitMQ en notifications. Chaque événement est traité une
 * seule fois (idempotence) ; en cas d'erreur, il est retenté puis placé dans la file des rejets.
 */
@Component
class EcouteurEvenements {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final NotificationService notifications;
    private final LogementsLocaux logements;

    EcouteurEvenements(NotificationService notifications, LogementsLocaux logements) {
        this.notifications = notifications;
        this.logements = logements;
    }

    @EcouteEvenement
    void code(CodeVerificationDemande e) {
        var r = message("Code GILO", "Votre code GILO est " + e.code() + ". Il expire dans 15 minutes. Ne le communiquez à personne.",
                "GILO code", "Your GILO code is " + e.code() + ". It expires in 15 minutes. Do not share it.")
                .rendre(e.langue());
        notifications.notifierContact(e.destinataire(), e.parEmail(), "CODE_VERIFICATION", r, true);
    }

    @EcouteEvenement
    void invitation(InvitationCollaborateur e) {
        var r = message("Invitation GILO",
                e.nomBailleur() + " vous invite à gérer ses logements sur GILO. Ouvrez l'application et utilisez ce code d'invitation : " + e.jeton(),
                "GILO invitation",
                e.nomBailleur() + " invites you to manage their properties on GILO. Open the app and use this invitation code: " + e.jeton())
                .rendre(e.langue());
        notifications.notifierContact(e.contact(), e.contact().contains("@"), "INVITATION_COLLABORATEUR", r, false);
    }

    @EcouteEvenement
    void depart(LocationTerminee e) {
        LogementResume l = logements.logement(e.logementId());
        var m = message("Fin de location", "La location du logement « " + l.nom() + " » est terminée. Le logement est de nouveau libre.",
                "Tenancy ended", "The tenancy of “" + l.nom() + "” has ended. The property is vacant again.");
        logements.gestionnaires(e.logementId()).stream().filter(id -> !id.equals(e.auteurId()))
                .forEach(id -> notifications.notifierUtilisateur(id, "FIN_LOCATION", m, "logement:" + l.id(), Portee.APPLICATION_ET_PUSH));
    }

    @EcouteEvenement
    void factureEmise(FactureEmise e) {
        String d = logements.logement(e.logementId()).devise();
        if (e.anticipee()) {
            return; // émise à la suite d'un paiement d'avance : le reçu suffit
        }
        var m = message("Nouvelle facture",
                "Facture " + e.numero() + " – loyer " + e.periode() + " : " + montant(e.montant(), d) + ", à payer avant le " + DATE.format(e.dateEcheance()) + ".",
                "New invoice",
                "Invoice " + e.numero() + " – rent " + e.periode() + ": " + montant(e.montant(), d) + ", due " + DATE.format(e.dateEcheance()) + ".");
        notifications.notifierUtilisateur(e.locataireId(), "FACTURE_EMISE", m, "facture:" + e.factureId(), Portee.APPLICATION_ET_PUSH);
    }

    @EcouteEvenement
    void paiement(PaiementEnregistre e) {
        String d = logements.logement(e.logementId()).devise();
        String lien = "paiement:" + e.paiementId();
        String[] moyen = moyen(e.moyen());
        String reste = e.resteAPayer() > 0 ? " Reste à payer : " + montant(e.resteAPayer(), d) + "." : " Vous êtes à jour.";
        String remaining = e.resteAPayer() > 0 ? " Remaining balance: " + montant(e.resteAPayer(), d) + "." : " You are up to date.";
        var m = message("Paiement reçu", "Paiement de " + montant(e.montant(), d) + moyen[0] + " enregistré (reçu " + e.numeroRecu() + ")." + reste,
                "Payment received", "Payment of " + montant(e.montant(), d) + moyen[1] + " recorded (receipt " + e.numeroRecu() + ")." + remaining);
        // Locataire : application et push s'il a un compte, sinon SMS à l'occupant (quel que soit le moyen de paiement)
        if (e.locataireId() != null) {
            notifications.notifierUtilisateur(e.locataireId(), "PAIEMENT_ENREGISTRE", m, lien, Portee.APPLICATION_ET_PUSH);
        } else if (e.telephonePayeur() != null && !e.telephonePayeur().isBlank()) {
            notifications.notifierContact(e.telephonePayeur(), false, "PAIEMENT_ENREGISTRE", m.rendre("fr"), false);
        }
        // Gestionnaires (bailleur et collaborateurs) : push pour être prévenus de chaque paiement ; celui qui l'a
        // saisi n'en reçoit qu'une trace dans le centre de notifications.
        var l = logements.logement(e.logementId());
        String payeur = e.nomPayeur() == null || e.nomPayeur().isBlank() ? "" : " de " + e.nomPayeur();
        String payer = e.nomPayeur() == null || e.nomPayeur().isBlank() ? "" : " from " + e.nomPayeur();
        var g = message("Paiement reçu – " + l.nom(),
                montant(e.montant(), d) + moyen[0] + payeur + " (reçu " + e.numeroRecu() + ")." + (e.resteAPayer() > 0
                        ? " Reste dû sur le logement : " + montant(e.resteAPayer(), d) + "." : " Le logement est à jour."),
                "Payment received – " + l.nom(),
                montant(e.montant(), d) + moyen[1] + payer + " (receipt " + e.numeroRecu() + ")." + (e.resteAPayer() > 0
                        ? " Balance due on the property: " + montant(e.resteAPayer(), d) + "." : " The property is up to date."));
        logements.gestionnaires(e.logementId()).stream().filter(id -> !id.equals(e.locataireId())).forEach(id ->
                notifications.notifierUtilisateur(id, "PAIEMENT_ENREGISTRE", g, lien,
                        id.equals(e.enregistrePar()) ? Portee.APPLICATION : Portee.APPLICATION_ET_PUSH));
    }

    /** Moyen de paiement dans la phrase (français, anglais) ; vide si inconnu (événement d'une ancienne version). */
    private static String[] moyen(String moyen) {
        return switch (moyen == null ? "" : moyen) {
            case "ESPECES" -> new String[] {" en espèces", " in cash"};
            case "MOBILE_MONEY" -> new String[] {" par Mobile Money", " by Mobile Money"};
            case "VIREMENT" -> new String[] {" par virement", " by bank transfer"};
            default -> new String[] {"", ""};
        };
    }

    @EcouteEvenement
    void paiementAnnule(PaiementAnnule e) {
        String d = logements.logement(e.logementId()).devise();
        var m = message("Paiement annulé", "Un paiement de " + montant(e.montant(), d) + " a été annulé. Motif : " + e.motif(),
                "Payment cancelled", "A payment of " + montant(e.montant(), d) + " was cancelled. Reason: " + e.motif());
        notifications.notifierUtilisateur(e.locataireId(), "PAIEMENT_ANNULE", m, "paiement:" + e.paiementId(), Portee.APPLICATION_ET_PUSH);
    }

    @EcouteEvenement(types = {AlerteFacture.RAPPEL, AlerteFacture.RELANCE_IMPAYE})
    void alerte(AlerteFacture e) {
        String d = logements.logement(e.logementId()).devise();
        String date = DATE.format(e.dateEcheance());
        String reste = montant(e.resteAPayer(), d);
        var m = switch (e.type()) {
            case RAPPEL_AVANT -> message("Rappel de loyer", "Votre loyer " + e.periode() + " (" + reste + ") est à payer avant le " + date + ".",
                    "Rent reminder", "Your rent for " + e.periode() + " (" + reste + ") is due on " + date + ".");
            case ECHEANCE_JOUR -> message("Échéance aujourd'hui", "Votre loyer " + e.periode() + " est à payer aujourd'hui. Reste : " + reste + ".",
                    "Rent due today", "Your rent for " + e.periode() + " is due today. Balance: " + reste + ".");
            case RELANCE -> message("Loyer en retard", "Le loyer " + e.periode() + " (facture " + e.numero() + ") n'est pas soldé. Reste à payer : " + reste + ".",
                    "Overdue rent", "Rent for " + e.periode() + " (invoice " + e.numero() + ") is overdue. Balance: " + reste + ".");
        };
        // Le SMS ne sert qu'aux rappels importants : échéance et retard
        Portee portee = e.type() == AlerteFacture.Type.RAPPEL_AVANT ? Portee.APPLICATION_ET_PUSH : Portee.APPLICATION_PUSH_ET_SMS;
        notifications.notifierUtilisateur(e.locataireId(), "ALERTE_" + e.type(), m, "facture:" + e.factureId(), portee);
        if (e.type() == AlerteFacture.Type.RELANCE) {
            LogementResume l = logements.logement(e.logementId());
            var g = message("Impayé – " + l.nom(), "Facture " + e.numero() + " (" + e.periode() + ") : " + reste + " restent dus.",
                    "Unpaid – " + l.nom(), "Invoice " + e.numero() + " (" + e.periode() + "): " + reste + " still due.");
            logements.gestionnaires(e.logementId()).forEach(id ->
                    notifications.notifierUtilisateur(id, "IMPAYE", g, "facture:" + e.factureId(), Portee.APPLICATION_ET_PUSH));
        }
    }
}
