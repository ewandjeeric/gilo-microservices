package com.gilo.facturation.entite;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.gilo.facturation.service.ContactLocal;

/** Copie locale du nom et du téléphone des utilisateurs, imprimés sur les factures et les reçus. */
@Entity
@Table(name = "contact_copie")
public class ContactCopie {

    @Id
    private UUID id;

    private String prenom;
    private String nom;
    private String telephone;
    private String email;
    private String langue;

    protected ContactCopie() {
    }

    public ContactCopie(UUID id) {
        this.id = id;
    }

    public void mettreAJour(String prenom, String nom, String telephone, String email, String langue) {
        this.prenom = prenom;
        this.nom = nom;
        this.telephone = telephone;
        this.email = email;
        this.langue = langue;
    }

    public ContactLocal resume() {
        return new ContactLocal(id, prenom, nom, telephone, email, langue);
    }
}
