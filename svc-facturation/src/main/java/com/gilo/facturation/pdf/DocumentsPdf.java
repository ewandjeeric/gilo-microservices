package com.gilo.facturation.pdf;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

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
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;

/**
 * Génération des PDF : facture, reçu de paiement et quittance de loyer. Les documents sont
 * produits à la demande à partir des données en base, qui ne changent plus une fois émises.
 */
@Component
public class DocumentsPdf {

    public record Partie(String nom, String telephone, String adresse) {
    }

    public record Ligne(String libelle, long montant) {
    }

    /** Couleurs de la charte GILO : bleu du logo et accent orange. */
    private static final Color VERT = new Color(0x25, 0x63, 0xEB);
    private static final Color ORANGE = new Color(0xF5, 0x9E, 0x0B);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Font TITRE = new Font(Font.HELVETICA, 20, Font.BOLD, VERT);
    private static final Font GRAS = new Font(Font.HELVETICA, 10, Font.BOLD);
    private static final Font NORMAL = new Font(Font.HELVETICA, 10);
    private static final Font PETIT = new Font(Font.HELVETICA, 8, Font.NORMAL, Color.GRAY);

    public byte[] facture(String numero, LocalDate emission, LocalDate echeance, Partie bailleur, Partie locataire,
                          String logement, String periode, long montantDu, long montantPaye, String statut) {
        return document("FACTURE", numero, bailleur, locataire, logement, doc -> {
            doc.add(paire("Période", periode));
            doc.add(paire("Date d'émission", DATE.format(emission)));
            doc.add(paire("Date d'échéance", DATE.format(echeance)));
            doc.add(paire("Statut", statut));
            doc.add(espace());
            doc.add(tableau(List.of(new Ligne("Loyer — " + periode, montantDu)), "Total dû", montantDu));
            doc.add(espace());
            doc.add(paire("Déjà payé", fcfa(montantPaye)));
            doc.add(paire("Reste à payer", fcfa(Math.max(0, montantDu - montantPaye))));
        });
    }

    public byte[] recu(String numero, LocalDate date, String moyen, Partie bailleur, Partie payeur, String logement,
                       List<Ligne> affectations, long montant, boolean annule) {
        return document(annule ? "REÇU (ANNULÉ)" : "REÇU DE PAIEMENT", numero, bailleur, payeur, logement, doc -> {
            doc.add(paire("Date du paiement", DATE.format(date)));
            doc.add(paire("Moyen", moyen));
            doc.add(espace());
            doc.add(tableau(affectations, "Montant reçu", montant));
        });
    }

    public byte[] quittance(String numeroFacture, LocalDate soldeeLe, Partie bailleur, Partie locataire,
                            String logement, String periode, long montant) {
        return document("QUITTANCE DE LOYER", numeroFacture, bailleur, locataire, logement, doc -> {
            Paragraph p = new Paragraph("Je soussigné(e) " + bailleur.nom() + ", bailleur du logement « " + logement
                    + " », déclare avoir reçu de " + locataire.nom() + " la somme de " + fcfa(montant)
                    + " au titre du loyer de la période " + periode + ", et lui en donne quittance, sous réserve de "
                    + "tous mes droits.", NORMAL);
            p.setLeading(16);
            doc.add(p);
            doc.add(espace());
            doc.add(paire("Soldée le", soldeeLe == null ? "—" : DATE.format(soldeeLe)));
        });
    }

    // ---------- Mise en page commune ----------

    private interface Contenu {
        void ecrire(Document doc) throws Exception;
    }

    private byte[] document(String titre, String numero, Partie emetteur, Partie destinataire, String logement,
                            Contenu contenu) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 48, 48, 48, 48);
        try {
            PdfWriter writer = PdfWriter.getInstance(doc, sortie);
            doc.open();
            doc.add(enTete(writer));
            Paragraph t = new Paragraph(titre, TITRE);
            t.setSpacingBefore(8);
            doc.add(t);
            doc.add(new Paragraph("N° " + numero, GRAS));
            doc.add(espace());

            PdfPTable parties = new PdfPTable(2);
            parties.setWidthPercentage(100);
            parties.addCell(bloc("Bailleur", emetteur));
            parties.addCell(bloc("Locataire / payeur", destinataire));
            doc.add(parties);
            doc.add(espace());
            doc.add(paire("Logement", logement));
            contenu.ecrire(doc);
            doc.add(espace());
            doc.add(new Paragraph("Document généré par GILO. Montants en francs CFA (XAF).", PETIT));
        } catch (Exception e) {
            throw new IllegalStateException("Génération PDF impossible", e);
        } finally {
            if (doc.isOpen()) {
                doc.close();
            }
        }
        return sortie.toByteArray();
    }

    /** En-tête : logo GILO suivi du nom de la marque. */
    private static PdfPTable enTete(PdfWriter writer) throws Exception {
        Image logo = Image.getInstance(logo(writer));
        logo.scaleAbsolute(40, 40);
        PdfPTable t = new PdfPTable(new float[] {1, 9});
        t.setWidthPercentage(100);
        PdfPCell image = new PdfPCell(logo, false);
        image.setBorder(Rectangle.NO_BORDER);
        image.setVerticalAlignment(Element.ALIGN_MIDDLE);
        t.addCell(image);
        PdfPCell marque = new PdfPCell(new Phrase("G I L O", new Font(Font.HELVETICA, 18, Font.NORMAL, new Color(0x11, 0x18, 0x27))));
        marque.setBorder(Rectangle.NO_BORDER);
        marque.setVerticalAlignment(Element.ALIGN_MIDDLE);
        marque.setPaddingLeft(10);
        t.addCell(marque);
        return t;
    }

    /**
     * Logo GILO dessiné en vectoriel (même tracé que l'application, repère 64 × 64) : carré bleu arrondi,
     * « G-L » blanc et point orange. Le repère PDF ayant l'axe y vers le haut, y = 64 − y(SVG).
     */
    private static PdfTemplate logo(PdfWriter writer) {
        PdfTemplate l = writer.getDirectContent().createTemplate(64, 64);
        l.setColorFill(VERT);
        l.roundRectangle(0, 0, 60, 60, 13);
        l.fill();
        // « G » : arc de cercle (centre 25,88 ; 35, rayon 14) de 30° à 330°, puis jambe du « L »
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

    private static PdfPCell bloc(String titre, Partie p) {
        PdfPCell c = new PdfPCell();
        c.setBorderColor(Color.LIGHT_GRAY);
        c.setPadding(8);
        c.addElement(new Paragraph(titre, PETIT));
        c.addElement(new Paragraph(p.nom() == null ? "—" : p.nom(), GRAS));
        if (p.telephone() != null) {
            c.addElement(new Paragraph(p.telephone(), NORMAL));
        }
        if (p.adresse() != null) {
            c.addElement(new Paragraph(p.adresse(), NORMAL));
        }
        return c;
    }

    private static PdfPTable tableau(List<Ligne> lignes, String libelleTotal, long total) {
        PdfPTable t = new PdfPTable(new float[] {3, 1});
        t.setWidthPercentage(100);
        t.addCell(entete("Désignation"));
        t.addCell(entete("Montant"));
        for (Ligne l : lignes) {
            t.addCell(cellule(l.libelle(), NORMAL, Element.ALIGN_LEFT));
            t.addCell(cellule(fcfa(l.montant()), NORMAL, Element.ALIGN_RIGHT));
        }
        t.addCell(cellule(libelleTotal, GRAS, Element.ALIGN_LEFT));
        t.addCell(cellule(fcfa(total), GRAS, Element.ALIGN_RIGHT));
        return t;
    }

    private static PdfPCell entete(String texte) {
        PdfPCell c = new PdfPCell(new Phrase(texte, new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE)));
        c.setBackgroundColor(VERT);
        c.setPadding(6);
        return c;
    }

    private static PdfPCell cellule(String texte, Font police, int alignement) {
        PdfPCell c = new PdfPCell(new Phrase(texte, police));
        c.setHorizontalAlignment(alignement);
        c.setPadding(6);
        c.setBorderColor(Color.LIGHT_GRAY);
        return c;
    }

    private static Paragraph paire(String libelle, String valeur) {
        Paragraph p = new Paragraph();
        p.add(new Phrase(libelle + " : ", GRAS));
        p.add(new Phrase(valeur == null ? "—" : valeur, NORMAL));
        return p;
    }

    private static Paragraph espace() {
        return new Paragraph(" ");
    }

    public static String fcfa(long montant) {
        return NumberFormat.getIntegerInstance(Locale.FRANCE).format(montant).replace(' ', ' ')
                .replace(' ', ' ') + " FCFA";
    }
}
