package com.gilo.utilisateurs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.gilo.commun.journal.Journal;
import com.gilo.utilisateurs.entite.Utilisateur;
import com.gilo.utilisateurs.repository.DefiMfaRepository;
import com.gilo.utilisateurs.repository.UtilisateurRepository;

/** Connexion et mot de passe oublié : un numéro saisi sans indicatif retrouve un compte inscrit avec un autre pays. */
class RechercheCompteTest {

    private static final Instant T0 = Instant.parse("2026-12-12T10:00:00Z");

    private final UtilisateurRepository utilisateurs = mock(UtilisateurRepository.class);
    private final ConnexionService service = new ConnexionService(utilisateurs, mock(DefiMfaRepository.class),
            mock(PasswordEncoder.class), mock(JetonsService.class), mock(MfaService.class), mock(Journal.class), Clock.systemUTC());

    private static Utilisateur compte(String telephone, String pays) {
        return new Utilisateur("Eric", "E", telephone, null, "hache", "fr", pays, T0, T0);
    }

    @Test
    void numeroNationalDUnCompteEgyptien() {
        Utilisateur egypte = compte("+20679457256", "EG");
        when(utilisateurs.findByTelephoneEndingWith("679457256")).thenReturn(List.of(egypte));
        // Lu d'abord comme camerounais (+237679457256) : absent, puis retrouvé par ses derniers chiffres.
        assertEquals(Optional.of(egypte), service.rechercher("679 45 72 56"));
    }

    @Test
    void compteCamerounaisTrouveDirectement() {
        Utilisateur cameroun = compte("+237679457256", "CM");
        when(utilisateurs.findByTelephone("+237679457256")).thenReturn(Optional.of(cameroun));
        assertEquals(Optional.of(cameroun), service.rechercher("679457256"));
        verify(utilisateurs, never()).findByTelephoneEndingWith("679457256");
    }

    @Test
    void zeroInitialRetire() {
        Utilisateur france = compte("+33612345678", "FR");
        when(utilisateurs.findByTelephoneEndingWith("612345678")).thenReturn(List.of(france));
        assertEquals(Optional.of(france), service.rechercher("06 12 34 56 78"));
    }

    @Test
    void plusieursComptesPossiblesAucunRetenu() {
        when(utilisateurs.findByTelephoneEndingWith("679457256"))
                .thenReturn(List.of(compte("+20679457256", "EG"), compte("+225679457256", "CI")));
        assertTrue(service.rechercher("679457256").isEmpty());
    }

    @Test
    void numeroInternationalNonDevine() {
        assertTrue(service.rechercher("+20679457256").isEmpty());
        verify(utilisateurs, never()).findByTelephoneEndingWith(org.mockito.ArgumentMatchers.anyString());
    }
}
