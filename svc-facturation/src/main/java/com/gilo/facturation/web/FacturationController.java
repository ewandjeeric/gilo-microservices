package com.gilo.facturation.web;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.gilo.commun.securite.Identite;
import com.gilo.facturation.service.DocumentsService;
import com.gilo.facturation.service.EmissionService;
import com.gilo.facturation.service.FactureService;
import com.gilo.facturation.entite.Paiement;
import com.gilo.facturation.service.PaiementService;
import com.gilo.facturation.entite.ParametreFacturation;
import com.gilo.facturation.service.ParametresService;
import com.gilo.facturation.web.Vues.Annulation;
import com.gilo.facturation.web.Vues.FactureVue;
import com.gilo.facturation.web.Vues.PaiementVue;

@RestController
class FacturationController {

    record SaisiePaiement(@NotNull @Positive Long montant, LocalDate date, @NotNull Paiement.Moyen moyen,
                          @Size(max = 120) String nomPayeur, @Size(max = 500) String note, List<UUID> factures) {
    }

    record Delais(@Min(0) @Max(60) int joursEmissionAvant, @Min(0) @Max(30) int joursRappelAvant,
                  boolean rappelJourMeme, @Min(1) @Max(30) int joursPremiereRelance,
                  @Min(1) @Max(60) int intervalleRelance) {
        static Delais de(ParametreFacturation p) {
            return new Delais(p.getJoursEmissionAvant(), p.getJoursRappelAvant(), p.isRappelJourMeme(),
                    p.getJoursPremiereRelance(), p.getIntervalleRelance());
        }
    }

    private final FactureService factures;
    private final EmissionService emission;
    private final PaiementService paiements;
    private final ParametresService parametres;
    private final DocumentsService documents;

    FacturationController(FactureService factures, EmissionService emission, PaiementService paiements,
                          ParametresService parametres, DocumentsService documents) {
        this.factures = factures;
        this.emission = emission;
        this.paiements = paiements;
        this.parametres = parametres;
        this.documents = documents;
    }

    // ---------- Factures ----------

    @GetMapping("/api/v1/logements/{id}/factures")
    List<FactureVue> facturesDuLogement(@PathVariable UUID id) {
        return factures.duLogement(id, Identite.idCourant()).stream().map(FactureVue::de).toList();
    }

    @PostMapping("/api/v1/logements/{id}/factures/emission")
    @ResponseStatus(HttpStatus.CREATED)
    List<FactureVue> emettre(@PathVariable UUID id) {
        return emission.emettreManuellement(id, Identite.idCourant()).stream().map(FactureVue::de).toList();
    }

    @GetMapping("/api/v1/factures/{id}")
    FactureVue facture(@PathVariable UUID id) {
        return FactureVue.de(factures.consulter(id, Identite.idCourant()));
    }

    @PostMapping("/api/v1/factures/{id}/annulation")
    FactureVue annulerFacture(@PathVariable UUID id, @Valid @RequestBody Annulation a) {
        return FactureVue.de(factures.annuler(id, Identite.idCourant(), a.motif()));
    }

    @GetMapping("/api/v1/factures/{id}/pdf")
    ResponseEntity<byte[]> facturePdf(@PathVariable UUID id) {
        return pdf("facture-" + id + ".pdf", documents.facture(id, Identite.idCourant()));
    }

    @GetMapping("/api/v1/factures/{id}/quittance")
    ResponseEntity<byte[]> quittance(@PathVariable UUID id) {
        return pdf("quittance-" + id + ".pdf", documents.quittance(id, Identite.idCourant()));
    }

    // ---------- Paiements ----------

    @PostMapping("/api/v1/logements/{id}/paiements")
    @ResponseStatus(HttpStatus.CREATED)
    PaiementVue enregistrer(@PathVariable UUID id, @Valid @RequestBody SaisiePaiement s) {
        return PaiementVue.de(paiements.enregistrer(id, Identite.idCourant(), new PaiementService.Saisie(
                s.montant(), s.date(), s.moyen(), s.nomPayeur(), s.note(), s.factures())));
    }

    @GetMapping("/api/v1/logements/{id}/paiements")
    List<PaiementVue> paiementsDuLogement(@PathVariable UUID id) {
        return paiements.duLogement(id, Identite.idCourant()).stream().map(PaiementVue::de).toList();
    }

    @PostMapping("/api/v1/paiements/{id}/annulation")
    PaiementVue annulerPaiement(@PathVariable UUID id, @Valid @RequestBody Annulation a) {
        return PaiementVue.de(paiements.annuler(id, Identite.idCourant(), a.motif()));
    }

    @GetMapping("/api/v1/paiements/{id}/recu")
    ResponseEntity<byte[]> recu(@PathVariable UUID id) {
        return pdf("recu-" + id + ".pdf", documents.recu(id, Identite.idCourant()));
    }

    // ---------- Délais ----------

    @GetMapping("/api/v1/logements/{id}/parametres-facturation")
    Delais delais(@PathVariable UUID id) {
        return Delais.de(parametres.consulter(id, Identite.idCourant()));
    }

    @PutMapping("/api/v1/logements/{id}/parametres-facturation")
    Delais modifierDelais(@PathVariable UUID id, @Valid @RequestBody Delais d) {
        return Delais.de(parametres.modifier(id, Identite.idCourant(), new ParametresService.Delais(
                d.joursEmissionAvant(), d.joursRappelAvant(), d.rappelJourMeme(), d.joursPremiereRelance(),
                d.intervalleRelance())));
    }

    // ---------- Espace locataire ----------

    @GetMapping("/api/v1/moi/factures")
    List<FactureVue> mesFactures() {
        return factures.duLocataire(Identite.idCourant()).stream().map(FactureVue::de).toList();
    }

    @GetMapping("/api/v1/moi/paiements")
    List<PaiementVue> mesPaiements() {
        return paiements.duLocataire(Identite.idCourant()).stream().map(PaiementVue::de).toList();
    }

    private static ResponseEntity<byte[]> pdf(String nom, byte[] contenu) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(nom).build().toString())
                .body(contenu);
    }
}
