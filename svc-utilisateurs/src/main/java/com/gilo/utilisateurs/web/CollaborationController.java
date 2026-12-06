package com.gilo.utilisateurs.web;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.gilo.commun.securite.Identite;
import com.gilo.utilisateurs.entite.Collaboration;
import com.gilo.utilisateurs.service.CollaborationService;

@RestController
@RequestMapping("/api/v1/collaborations")
class CollaborationController {

    record Invitation(@NotBlank String contact, String prenom, String nom, Collaboration.Fonction fonction,
                      @NotEmpty Set<UUID> logements) {
    }

    record Logements(@NotEmpty Set<UUID> logements) {
    }

    record CollaborationVue(UUID id, UUID collaborateurId, String contact, String prenom, String nom,
                            Collaboration.Fonction fonction, Collaboration.Statut statut, Set<UUID> logements,
                            Instant expireLe, String jetonInvitation) {
        /** Le jeton n'est montré que tant que l'invitation est en attente : le bailleur peut le partager lui-même. */
        static CollaborationVue de(Collaboration c) {
            return new CollaborationVue(c.getId(), c.getCollaborateurId(), c.getContactInvite(), c.getPrenom(),
                    c.getNom(), c.getFonction(), c.getStatut(), Set.copyOf(c.getLogements()), c.getExpireLe(),
                    c.getStatut() == Collaboration.Statut.INVITE ? c.getJeton() : null);
        }
    }

    private final CollaborationService collaborations;

    CollaborationController(CollaborationService collaborations) {
        this.collaborations = collaborations;
    }

    @GetMapping
    List<CollaborationVue> mesCollaborateurs() {
        return collaborations.duBailleur(Identite.idCourant()).stream().map(CollaborationVue::de).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CollaborationVue inviter(@Valid @RequestBody Invitation i) {
        return CollaborationVue.de(collaborations.inviter(Identite.idCourant(), i.contact(), i.prenom(), i.nom(),
                i.fonction(), i.logements()));
    }

    @PutMapping("/{id}/logements")
    CollaborationVue modifierLogements(@PathVariable UUID id, @Valid @RequestBody Logements l) {
        return CollaborationVue.de(collaborations.modifierLogements(id, Identite.idCourant(), l.logements()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void retirer(@PathVariable UUID id) {
        collaborations.retirer(id, Identite.idCourant());
    }

    /** Acceptation par la personne invitée, une fois connectée (ou inscrite). */
    @PostMapping("/invitations/{jeton}/acceptation")
    CollaborationVue accepter(@PathVariable String jeton) {
        return CollaborationVue.de(collaborations.accepter(jeton, Identite.idCourant()));
    }
}
