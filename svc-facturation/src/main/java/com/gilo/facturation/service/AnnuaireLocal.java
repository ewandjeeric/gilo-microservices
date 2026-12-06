package com.gilo.facturation.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.facturation.entite.ContactCopie;
import com.gilo.facturation.repository.ContactCopieRepository;

/** Contacts des utilisateurs, lus dans la copie locale. */
@Service
@Transactional(readOnly = true)
public class AnnuaireLocal {

    private final ContactCopieRepository contacts;

    AnnuaireLocal(ContactCopieRepository contacts) {
        this.contacts = contacts;
    }

    public Optional<ContactLocal> contact(UUID utilisateurId) {
        return contacts.findById(utilisateurId).map(ContactCopie::resume);
    }
}
