package com.gilo.notifications.service.envoi;

import java.nio.charset.StandardCharsets;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import com.gilo.notifications.entite.Canal;

/**
 * Envoi réel des e-mails par SMTP. Actif dès que spring.mail.host est renseigné ; il remplace
 * alors l'expéditeur de simulation du canal EMAIL. En développement, Mailpit (docker-compose)
 * reçoit tous les messages et les affiche sur http://localhost:8025.
 */
@Component
@ConditionalOnProperty("spring.mail.host")
class ExpediteurEmailSmtp implements Expediteur {

    private static final Logger LOG = LoggerFactory.getLogger(ExpediteurEmailSmtp.class);

    private final JavaMailSender courrier;
    private final String expediteur;

    ExpediteurEmailSmtp(JavaMailSender courrier,
                        @Value("${gilo.notifications.email.expediteur:GILO <no-reply@gilo.cm>}") String expediteur) {
        this.courrier = courrier;
        this.expediteur = expediteur;
    }

    @Override
    public Canal canal() {
        return Canal.EMAIL;
    }

    /** Une exception déclenche une nouvelle tentative (jusqu'à gilo.notifications.tentatives-max). */
    @Override
    public void envoyer(String destination, String titre, String message) {
        try {
            MimeMessage mime = courrier.createMimeMessage();
            MimeMessageHelper m = new MimeMessageHelper(mime, true, StandardCharsets.UTF_8.name());
            m.setFrom(expediteur);
            m.setTo(destination);
            m.setSubject(titre);
            m.setText(message, html(titre, message));
            courrier.send(mime);
            LOG.info("[EMAIL] envoyé : {}", titre);
        } catch (MessagingException e) {
            throw new IllegalStateException("E-mail non envoyé : " + e.getMessage(), e);
        }
    }

    /** Version HTML sobre, lisible sur mobile ; un code à 6 chiffres est mis en évidence. */
    static String html(String titre, String message) {
        String texte = HtmlUtils.htmlEscape(message);
        texte = texte.replaceAll("\\b(\\d{6})\\b",
                "<span style=\"display:inline-block;font-size:28px;font-weight:bold;letter-spacing:6px;"
                        + "color:#0F6E56;padding:8px 0\">$1</span>");
        return """
                <!DOCTYPE html>
                <html lang="fr"><body style="margin:0;background:#F6F7F9;font-family:Arial,sans-serif">
                <table width="100%%" cellpadding="0" cellspacing="0"><tr><td align="center" style="padding:24px">
                <table width="480" cellpadding="0" cellspacing="0" style="background:#fff;border-radius:8px;padding:24px">
                <tr><td style="font-size:18px;font-weight:bold;color:#0F6E56">GILO</td></tr>
                <tr><td style="padding-top:16px;font-size:16px;font-weight:bold;color:#101828">%s</td></tr>
                <tr><td style="padding-top:12px;font-size:15px;line-height:22px;color:#344054">%s</td></tr>
                <tr><td style="padding-top:24px;font-size:12px;color:#98A2B3">Message automatique, merci de ne pas y répondre.</td></tr>
                </table></td></tr></table></body></html>
                """.formatted(HtmlUtils.htmlEscape(titre), texte);
    }
}
