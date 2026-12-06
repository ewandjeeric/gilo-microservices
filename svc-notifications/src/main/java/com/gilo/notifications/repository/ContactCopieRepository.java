package com.gilo.notifications.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gilo.notifications.entite.ContactCopie;

public interface ContactCopieRepository extends JpaRepository<ContactCopie, UUID> {
}
