package com.gilo.utilisateurs.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.gilo.commun.erreur.AuthentificationRefuseeException;
import com.gilo.commun.erreur.TropDeDemandesException;
import com.gilo.commun.journal.Journal;
import com.gilo.utilisateurs.entite.Utilisateur;
import com.gilo.utilisateurs.repository.DefiMfaRepository;
import com.gilo.utilisateurs.repository.UtilisateurRepository;

/** Cinq mots de passe faux bloquent le compte 15 minutes, même au bon mot de passe ensuite. */
class BlocageConnexionTest {

    private static final String TEL = "+237690112233";
    private static final Instant T0 = Instant.parse("2026-12-12T10:00:00Z");

    private final UtilisateurRepository utilisateurs = mock(UtilisateurRepository.class);
    private final PasswordEncoder encodeur = mock(PasswordEncoder.class);
    private Utilisateur compte;

    @BeforeEach
    void preparer() {
        compte = new Utilisateur("Eric", "E", TEL, null, "hache", "fr", "CM", T0, T0);
        compte.activer(Set.of("BAILLEUR"));
        when(utilisateurs.findByTelephone(anyString())).thenReturn(Optional.of(compte));
        when(encodeur.matches("bon", "hache")).thenReturn(true);
    }

    private ConnexionService service(Instant maintenant) {
        return new ConnexionService(utilisateurs, mock(DefiMfaRepository.class), encodeur, mock(JetonsService.class),
                mock(MfaService.class), mock(Journal.class), Clock.fixed(maintenant, ZoneOffset.UTC));
    }

    @Test
    void lesQuatrePremieresErreursRestentDesErreursDeMotDePasse() {
        ConnexionService s = service(T0);
        for (int i = 0; i < 4; i++) {
            assertThrows(AuthentificationRefuseeException.class, () -> s.connecter(TEL, "faux", "essai"));
        }
        assertDoesNotThrow(() -> s.connecter(TEL, "bon", "essai"));
    }

    @Test
    void laCinquiemeErreurBloqueLeCompte() {
        ConnexionService s = service(T0);
        for (int i = 0; i < 4; i++) {
            assertThrows(AuthentificationRefuseeException.class, () -> s.connecter(TEL, "faux", "essai"));
        }
        TropDeDemandesException e = assertThrows(TropDeDemandesException.class, () -> s.connecter(TEL, "faux", "essai"));
        assertEquals(ConnexionService.BLOQUE, e.getMessage());
        // Le bon mot de passe est refusé tant que dure le blocage…
        assertThrows(TropDeDemandesException.class, () -> s.connecter(TEL, "bon", "essai"));
        assertThrows(TropDeDemandesException.class,
                () -> service(T0.plus(Duration.ofMinutes(14))).connecter(TEL, "bon", "essai"));
        // … puis accepté une fois les 15 minutes passées.
        assertDoesNotThrow(() -> service(T0.plus(Duration.ofMinutes(15))).connecter(TEL, "bon", "essai"));
    }

    @Test
    void unNouveauMotDePasseDebloqueLeCompte() {
        ConnexionService s = service(T0);
        for (int i = 0; i < 5; i++) {
            assertThrows(RuntimeException.class, () -> s.connecter(TEL, "faux", "essai"));
        }
        compte.changerMotDePasse("hache", T0); // « Mot de passe oublié »
        assertDoesNotThrow(() -> s.connecter(TEL, "bon", "essai"));
    }
}
