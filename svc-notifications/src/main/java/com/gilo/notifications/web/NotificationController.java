package com.gilo.notifications.web;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.gilo.commun.securite.Identite;
import com.gilo.notifications.entite.Notification;
import com.gilo.notifications.service.NotificationService;

@RestController
@RequestMapping("/api/v1/moi")
class NotificationController {

    record NotificationVue(UUID id, String type, String titre, String message, String lien, boolean lue,
                           Instant creeLe) {
        static NotificationVue de(Notification n) {
            return new NotificationVue(n.getId(), n.getType(), n.getTitre(), n.getMessage(), n.getLien(), n.isLue(),
                    n.getCreeLe());
        }
    }

    record NouvelAppareil(@NotBlank @Size(max = 512) String jeton,
                          @NotBlank @Pattern(regexp = "ANDROID|IOS|WEB") String plateforme) {
    }

    private final NotificationService notifications;

    NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping("/notifications")
    List<NotificationVue> centre() {
        return notifications.centre(Identite.idCourant()).stream().map(NotificationVue::de).toList();
    }

    @GetMapping("/notifications/non-lues")
    Map<String, Long> nonLues() {
        return Map.of("nombre", notifications.nonLues(Identite.idCourant()));
    }

    @PostMapping("/notifications/{id}/lue")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void lue(@PathVariable UUID id) {
        notifications.marquerLue(id, Identite.idCourant());
    }

    @PostMapping("/appareils")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void appareil(@Valid @RequestBody NouvelAppareil a) {
        notifications.enregistrerAppareil(Identite.idCourant(), a.jeton(), a.plateforme());
    }

    @DeleteMapping("/appareils/{jeton}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void retirer(@PathVariable String jeton) {
        notifications.retirerAppareil(Identite.idCourant(), jeton);
    }
}
