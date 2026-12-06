package com.gilo.logements.entite;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Copie locale des contacts (UtilisateurInscrit, ContactModifie) : permet d'associer un locataire
 * inscrit à partir de son téléphone ou de son e-mail, sans appeler le service Utilisateurs.
 */
@Entity
@Table(name = "utilisateur_connu")
public class UtilisateurConnu {

    @Id
    private UUID id;

    private String prenom;
    private String nom;
    private String telephone;
    private String email;

    protected UtilisateurConnu() {
    }

    public UtilisateurConnu(UUID id) {
        this.id = id;
    }

    public void mettreAJour(String prenom, String nom, String telephone, String email) {
        this.prenom = prenom;
        this.nom = nom;
        this.telephone = telephone;
        this.email = email;
    }

    public String nomComplet() {
        String n = ((prenom == null ? "" : prenom) + " " + (nom == null ? "" : nom)).trim();
        return n.isEmpty() ? "Locataire" : n;
    }

    public UUID getId() { return id; }
    public String getTelephone() { return telephone; }
    public String getEmail() { return email; }
}
