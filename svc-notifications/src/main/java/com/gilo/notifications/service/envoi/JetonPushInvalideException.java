package com.gilo.notifications.service.envoi;

/**
 * Le jeton push n'est plus valable (application désinstallée, jeton renouvelé) : l'appareil doit être oublié et
 * l'envoi ne doit pas être retenté.
 */
public class JetonPushInvalideException extends RuntimeException {

    public JetonPushInvalideException(String message) {
        super(message);
    }
}
