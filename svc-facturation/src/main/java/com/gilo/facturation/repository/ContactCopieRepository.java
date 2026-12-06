package com.gilo.facturation.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gilo.facturation.entite.ContactCopie;

public interface ContactCopieRepository extends JpaRepository<ContactCopie, UUID> {
}
