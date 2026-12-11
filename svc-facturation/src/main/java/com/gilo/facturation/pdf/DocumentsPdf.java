package com.gilo.facturation.pdf;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPCellEvent;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;

/**
 * Génération des PDF : facture, reçu de paiement et quittance de loyer. Les documents sont
 * produits à la demande à partir des données en base, qui ne changent plus une fois émises.
 *
 * <p>Mise en page commune (modèle GILO) : filet bleu et orange, logo et titre, parties sur fond bleu pâle,
 * informations avec pastille de statut, tableau à en-tête bleu foncé, encadré du montant à retenir.
 */
@Component
public class DocumentsPdf {

    public record Partie(String nom, String telephone, String adresse) {
    }

    public record Ligne(String libelle, long montant) {
    }

    /** Une information « Libellé : valeur » du bloc de gauche. */
    private record Info(String libelle, String valeur) {
    }

    /** Encadré final : ligne claire facultative (ex. « Déjà payé ») et ligne forte (ex. « RESTE À PAYER »). */
    private record Recap(String libelleClair, String valeurClaire, String libelleFort, String valeurForte) {
    }

    // ---------- Charte GILO ----------
    private static final Color BLEU = new Color(0x25, 0x63, 0xEB);
    private static final Color BLEU_FONCE = new Color(0x1E, 0x40, 0xAF);
    private static final Color BLEU_PALE = new Color(0xEA, 0xF2, 0xFD);
    private static final Color NUIT = new Color(0x0F, 0x1B, 0x3D);
    private static final Color ORANGE = new Color(0xF5, 0x9E, 0x0B);
    private static final Color GRIS = new Color(0x5B, 0x64, 0x76);
    private static final Color BORDURE = new Color(0xD9, 0xDE, 0xE7);

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Font GRAS = new Font(Font.HELVETICA, 10.5f, Font.BOLD, NUIT);
    private static final Font NORMAL = new Font(Font.HELVETICA, 10.5f, Font.NORMAL, NUIT);
    private static final Font ETIQUETTE = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, GRIS);
    private static final Font NOM_PARTIE = new Font(Font.HELVETICA, 11.5f, Font.BOLD, Color.BLACK);
    private static final Font NUMERO = new Font(Font.HELVETICA, 11, Font.NORMAL, GRIS);
    private static final Font PETIT = new Font(Font.HELVETICA, 8, Font.NORMAL, GRIS);

    public byte[] facture(String numero, LocalDate emission, LocalDate echeance, Partie bailleur, Partie locataire,
                          String logement, String periode, long montantDu, long montantPaye, String statut,
                          String devise) {
        long reste = Math.max(0, montantDu - montantPaye);
        return document("FACTURE", numero, bailleur, locataire, statut,
                List.of(new Info("Logement", logement), new Info("Période", periode),
                        new Info("Date d'émission", DATE.format(emission)), new Info("Date d'échéance", DATE.format(echeance)),
                        new Info("Statut", statut)),
                tableau(List.of(new Ligne("Loyer — " + periode, montantDu)), "Total dû", montantDu, devise),
                List.of(new Info("Déjà payé", montant(montantPaye, devise)), new Info("Reste à payer", montant(reste, devise))),
                new Recap("Déjà payé", montant(montantPaye, devise), "RESTE À PAYER", montant(reste, devise)), null, devise);
    }

    public byte[] recu(String numero, LocalDate date, String moyen, Partie bailleur, Partie payeur, String logement,
                       List<Ligne> affectations, long montant, boolean annule, String devise) {
        return document(annule ? "REÇU (ANNULÉ)" : "REÇU", numero, bailleur, payeur, annule ? "Annulé" : "Payé",
                List.of(new Info("Logement", logement), new Info("Date du paiement", DATE.format(date)),
                        new Info("Moyen", moyen)),
                tableau(affectations, "Montant reçu", montant, devise),
                List.of(),
                new Recap("Moyen", moyen, "MONTANT REÇU", montant(montant, devise)), null, devise);
    }

    public byte[] quittance(String numeroFacture, LocalDate soldeeLe, Partie bailleur, Partie locataire,
                            String logement, String periode, long montant, String devise) {
        Paragraph texte = new Paragraph("Je soussigné(e) " + bailleur.nom() + ", bailleur du logement « " + logement
                + " », déclare avoir reçu de " + locataire.nom() + " la somme de " + montant(montant, devise)
                + " au titre du loyer de la période " + periode + ", et lui en donne quittance, sous réserve de "
                + "tous mes droits.", NORMAL);
        texte.setLeading(16);
        return document("QUITTANCE", numeroFacture, bailleur, locataire, "Soldée",
                List.of(new Info("Logement", logement), new Info("Période", periode),
                        new Info("Soldée le", soldeeLe == null ? "—" : DATE.format(soldeeLe))),
                null, List.of(), new Recap(null, null, "MONTANT ACQUITTÉ", montant(montant, devise)), texte, devise);
    }

    // ---------- Mise en page commune ----------

    private byte[] document(String titre, String numero, Partie emetteur, Partie destinataire, String statut,
                            List<Info> infos, PdfPTable tableau, List<Info> resume, Recap recap, Paragraph texte,
                            String devise) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 42, 42, 36, 40);
        try {
            PdfWriter writer = PdfWriter.getInstance(doc, sortie);
            doc.open();
            filet(writer, doc);
            doc.add(enTete(writer, titre, numero));
            doc.add(parties(emetteur, destinataire));
            doc.add(informations(infos, statut));
            if (texte != null) {
                texte.setSpacingAfter(14);
                doc.add(texte);
            }
            if (tableau != null) {
                doc.add(tableau);
            }
            doc.add(pied(resume, recap, devise));
        } catch (Exception e) {
            throw new IllegalStateException("Génération PDF impossible", e);
        } finally {
            if (doc.isOpen()) {
                doc.close();
            }
        }
        return sortie.toByteArray();
    }

    /** Filet bleu doublé d'un filet orange en haut de page. */
    private static void filet(PdfWriter writer, Document doc) {
        PdfContentByte c = writer.getDirectContent();
        float x0 = doc.left();
        float x1 = doc.right();
        float y = doc.getPageSize().getHeight() - 22;
        c.setColorFill(BLEU);
        c.rectangle(x0, y, x1 - x0, 2.6f);
        c.fill();
        c.setColorFill(ORANGE);
        c.rectangle(x0, y - 1.6f, x1 - x0, 1.6f);
        c.fill();
    }

    /** En-tête : logo et « G I L O » à gauche ; titre du document et numéro à droite. */
    private static PdfPTable enTete(PdfWriter writer, String titre, String numero) throws Exception {
        Image logo = Image.getInstance(logo(writer));
        logo.scaleAbsolute(46, 46);
        PdfPTable t = new PdfPTable(new float[] {1.1f, 3.4f, 5.5f});
        t.setWidthPercentage(100);
        t.setSpacingBefore(14);
        t.setSpacingAfter(22);
        PdfPCell image = sansBord(new PdfPCell(logo, false));
        image.setVerticalAlignment(Element.ALIGN_MIDDLE);
        t.addCell(image);
        PdfPCell marque = sansBord(new PdfPCell(new Phrase("G I L O", new Font(Font.HELVETICA, 19, Font.NORMAL, NUIT))));
        marque.setVerticalAlignment(Element.ALIGN_MIDDLE);
        marque.setPaddingLeft(6);
        t.addCell(marque);
        PdfPCell droite = sansBord(new PdfPCell());
        Paragraph pt = new Paragraph(titre, new Font(Font.HELVETICA, titre.length() <= 9 ? 30 : 24, Font.BOLD, NUIT));
        pt.setAlignment(Element.ALIGN_RIGHT);
        droite.addElement(pt);
        Paragraph pn = new Paragraph("N° " + numero, NUMERO);
        pn.setAlignment(Element.ALIGN_RIGHT);
        droite.addElement(pn);
        droite.setVerticalAlignment(Element.ALIGN_MIDDLE);
        t.addCell(droite);
        return t;
    }

    /** Bailleur et locataire dans deux encadrés bleu pâle arrondis. */
    private static PdfPTable parties(Partie emetteur, Partie destinataire) {
        PdfPTable t = new PdfPTable(new float[] {10, 0.4f, 10});
        t.setWidthPercentage(100);
        t.setSpacingAfter(18);
        t.addCell(bloc("BAILLEUR", emetteur));
        t.addCell(sansBord(new PdfPCell()));
        t.addCell(bloc("LOCATAIRE / PAYEUR", destinataire));
        return t;
    }

    private static PdfPCell bloc(String titre, Partie p) {
        PdfPCell c = sansBord(new PdfPCell());
        c.setCellEvent(new Arrondi(BLEU_PALE, null, 5));
        c.setPadding(10);
        c.setPaddingTop(7);
        c.addElement(new Paragraph(titre, ETIQUETTE));
        c.addElement(new Paragraph(p.nom() == null ? "—" : p.nom().toUpperCase(Locale.FRENCH), NOM_PARTIE));
        if (p.telephone() != null) {
            c.addElement(new Paragraph(p.telephone(), NORMAL));
        }
        if (p.adresse() != null) {
            c.addElement(new Paragraph(p.adresse(), NORMAL));
        }
        return c;
    }

    /** Informations à gauche, pastille de statut colorée à droite. */
    private static PdfPTable informations(List<Info> infos, String statut) {
        PdfPTable t = new PdfPTable(new float[] {6.6f, 3.4f});
        t.setWidthPercentage(100);
        t.setSpacingAfter(16);
        PdfPCell gauche = sansBord(new PdfPCell());
        gauche.setPadding(0);
        for (Info i : infos) {
            Paragraph p = paire(i.libelle(), i.valeur());
            p.setLeading(16);
            gauche.addElement(p);
        }
        t.addCell(gauche);
        PdfPCell droite = sansBord(new PdfPCell());
        droite.setPadding(0);
        if (statut != null) {
            Color[] couleurs = couleursStatut(statut);
            PdfPTable pastille = new PdfPTable(1);
            pastille.setWidthPercentage(100);
            PdfPCell p = sansBord(new PdfPCell(new Phrase("Statut : " + statut, new Font(Font.HELVETICA, 10.5f, Font.BOLD, couleurs[1]))));
            p.setCellEvent(new Arrondi(couleurs[0], null, 5));
            p.setHorizontalAlignment(Element.ALIGN_CENTER);
            p.setPadding(7);
            pastille.addCell(p);
            droite.addElement(pastille);
        }
        t.addCell(droite);
        return t;
    }

    /** Fond et texte de la pastille selon le statut affiché. */
    private static Color[] couleursStatut(String statut) {
        String s = statut.toLowerCase(Locale.FRENCH);
        if (s.contains("annul")) {
            return new Color[] {new Color(0xEE, 0xF0, 0xF4), GRIS};
        }
        if (s.contains("retard")) {
            return new Color[] {new Color(0xFE, 0xE2, 0xE2), new Color(0xB9, 0x1C, 0x1C)};
        }
        if (s.contains("partiel")) {
            return new Color[] {new Color(0xFD, 0xEB, 0xD3), new Color(0xE0, 0x7B, 0x0A)};
        }
        if (s.contains("pay") || s.contains("sold")) {
            return new Color[] {new Color(0xDC, 0xFC, 0xE7), new Color(0x15, 0x80, 0x3D)};
        }
        return new Color[] {new Color(0xDB, 0xEA, 0xFE), BLEU_FONCE};
    }

    private static PdfPTable tableau(List<Ligne> lignes, String libelleTotal, long total, String devise) {
        PdfPTable t = new PdfPTable(new float[] {3.8f, 1.2f});
        t.setWidthPercentage(100);
        t.setSpacingAfter(22);
        t.addCell(entete("Désignation"));
        t.addCell(entete("Montant"));
        for (Ligne l : lignes) {
            t.addCell(cellule(l.libelle(), NORMAL, Element.ALIGN_LEFT));
            t.addCell(cellule(montant(l.montant(), devise), NORMAL, Element.ALIGN_RIGHT));
        }
        t.addCell(cellule(libelleTotal, GRAS, Element.ALIGN_LEFT));
        t.addCell(cellule(montant(total, devise), GRAS, Element.ALIGN_RIGHT));
        return t;
    }

    private static PdfPCell entete(String texte) {
        PdfPCell c = new PdfPCell(new Phrase(texte, new Font(Font.HELVETICA, 10.5f, Font.BOLD, Color.WHITE)));
        c.setBackgroundColor(BLEU_FONCE);
        c.setBorderColor(BLEU_FONCE);
        c.setPadding(7);
        c.setPaddingLeft(8);
        return c;
    }

    private static PdfPCell cellule(String texte, Font police, int alignement) {
        PdfPCell c = new PdfPCell(new Phrase(texte, police));
        c.setHorizontalAlignment(alignement);
        c.setPadding(7);
        c.setPaddingLeft(8);
        c.setPaddingRight(8);
        c.setBorderColor(BORDURE);
        return c;
    }

    /** Bas de page : résumé et mention à gauche, encadré du montant à retenir à droite. */
    private static PdfPTable pied(List<Info> resume, Recap recap, String devise) {
        PdfPTable t = new PdfPTable(new float[] {5.2f, 4.8f});
        t.setWidthPercentage(100);
        PdfPCell gauche = sansBord(new PdfPCell());
        gauche.setPadding(0);
        for (Info i : resume) {
            Paragraph p = paire(i.libelle(), i.valeur());
            p.setLeading(16);
            gauche.addElement(p);
        }
        Paragraph mention = new Paragraph("Document généré par GILO. Montants en " + nomDevise(devise) + ".", PETIT);
        mention.setSpacingBefore(resume.isEmpty() ? 0 : 14);
        gauche.addElement(mention);
        t.addCell(gauche);

        PdfPTable encadre = new PdfPTable(1);
        encadre.setWidthPercentage(100);
        if (recap.libelleClair() != null) {
            Paragraph clair = new Paragraph();
            clair.add(new Chunk(recap.libelleClair() + " : ", GRAS));
            clair.add(new Chunk(recap.valeurClaire(), NORMAL));
            PdfPCell c = sansBord(new PdfPCell(clair));
            c.setCellEvent(new Arrondi(BLEU_PALE, null, 5));
            c.setHorizontalAlignment(Element.ALIGN_RIGHT);
            c.setPadding(9);
            c.setPaddingRight(12);
            encadre.addCell(c);
        }
        PdfPCell fort = sansBord(new PdfPCell(new Phrase(recap.libelleFort() + " : " + recap.valeurForte(),
                new Font(Font.HELVETICA, 12.5f, Font.BOLD, Color.WHITE))));
        fort.setCellEvent(new Arrondi(BLEU_FONCE, null, 5));
        fort.setHorizontalAlignment(Element.ALIGN_CENTER);
        fort.setPadding(11);
        encadre.addCell(fort);
        PdfPCell droite = sansBord(new PdfPCell(encadre));
        droite.setPadding(0);
        t.addCell(droite);
        return t;
    }

    /**
     * Logo GILO dessiné en vectoriel (même tracé que l'application, repère 64 × 64) : carré bleu arrondi,
     * « G-L » blanc et point orange. Le repère PDF ayant l'axe y vers le haut, y = 64 − y(SVG).
     */
    private static PdfTemplate logo(PdfWriter writer) {
        PdfTemplate l = writer.getDirectContent().createTemplate(64, 64);
        l.setColorFill(BLEU);
        l.roundRectangle(0, 0, 60, 60, 13);
        l.fill();
        l.setColorStroke(Color.WHITE);
        l.setLineWidth(5.5f);
        l.setLineCap(PdfContentByte.LINE_CAP_ROUND);
        l.setLineJoin(PdfContentByte.LINE_JOIN_ROUND);
        l.arc(11.88f, 21, 39.88f, 49, 30, 300);
        l.lineTo(38, 16);
        l.lineTo(51, 16);
        l.stroke();
        l.setColorFill(ORANGE);
        l.circle(56, 56, 7);
        l.fill();
        return l;
    }

    /** Fond arrondi d'une cellule (les cellules OpenPDF n'ont que des angles droits). */
    private record Arrondi(Color fond, Color bord, float rayon) implements PdfPCellEvent {
        @Override
        public void cellLayout(PdfPCell cellule, Rectangle r, PdfContentByte[] canevas) {
            PdfContentByte c = canevas[PdfPTable.BACKGROUNDCANVAS];
            c.saveState();
            c.setColorFill(fond);
            c.roundRectangle(r.getLeft(), r.getBottom() + 1, r.getWidth(), r.getHeight() - 2, rayon);
            c.fill();
            c.restoreState();
        }
    }

    private static PdfPCell sansBord(PdfPCell c) {
        c.setBorder(Rectangle.NO_BORDER);
        return c;
    }

    private static Paragraph paire(String libelle, String valeur) {
        Paragraph p = new Paragraph();
        p.add(new Phrase(libelle + " : ", GRAS));
        p.add(new Phrase(valeur == null ? "—" : valeur, NORMAL));
        return p;
    }

    public static String fcfa(long montant) {
        return montant(montant, "XAF");
    }

    /** Symbole affiché après le montant. Le naira s'écrit « NGN » : la police Helvetica du PDF n'a pas le signe ₦. */
    /** Devise en toutes lettres pour la mention du pied de page. */
    static String nomDevise(String devise) {
        if (devise == null) {
            return "francs CFA (XAF)";
        }
        return switch (devise) {
            case "XAF" -> "francs CFA (XAF)";
            case "XOF" -> "francs CFA (XOF)";
            case "NGN" -> "nairas (NGN)";
            case "EUR" -> "euros (EUR)";
            case "USD" -> "dollars US (USD)";
            case "GBP" -> "livres sterling (GBP)";
            default -> devise;
        };
    }

    public static String symbole(String devise) {
        if (devise == null) {
            return "FCFA";
        }
        return switch (devise) {
            case "XAF", "XOF" -> "FCFA";
            case "EUR" -> "€";
            case "USD" -> "$";
            case "GBP" -> "£";
            default -> devise;
        };
    }

    /** Montant suivi du symbole de la devise (code ISO 4217) : « 75 000 FCFA », « 450 € ». Sans devise, le franc CFA. */
    public static String montant(long montant, String devise) {
        // Espaces fines insécables (U+202F) et insécables (U+00A0) du format français remplacées par des espaces simples.
        return NumberFormat.getIntegerInstance(Locale.FRANCE).format(montant).replace('\u202f', ' ')
                .replace('\u00a0', ' ') + " " + symbole(devise);
    }

}
