package com.gilo.commun.journal;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface JournalActiviteRepository extends JpaRepository<JournalActivite, UUID> {
}
