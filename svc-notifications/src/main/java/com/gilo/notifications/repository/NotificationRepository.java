package com.gilo.notifications.repository;

import com.gilo.notifications.entite.Canal;
import com.gilo.notifications.entite.Notification;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    List<Notification> findByDestinataireIdAndCanalOrderByCreeLeDesc(UUID destinataireId, Canal canal, Limit limite);

    long countByDestinataireIdAndCanalAndLueFalse(UUID destinataireId, Canal canal);

    List<Notification> findByStatutInAndCreeLeAfter(Collection<Notification.Statut> statuts, Instant apres);
}
