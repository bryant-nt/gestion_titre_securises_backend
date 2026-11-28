package bi.gov.titres.pdf;

import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * Outils de mise en page : conversions millimètres -> points PDF (origine en haut à gauche
 * de la page de conception A4 210 x 297 mm), polices et découpage du texte.
 */
public final class PdfOutils {

    public static final double PAGE_L = 210;
    public static final double PAGE_H = 297;
    private static final float PT_PAR_MM = 72f / 25.4f;

    public float mm(double v) {
        return (float) (v * PT_PAR_MM);
    }

    /** X en points depuis le bord gauche de la page de conception. */
    public float x(double mmGauche) {
        return mm(mmGauche);
    }

    /** Y en points (PDF, depuis le bas) pour une position en mm depuis le haut. */
    public float y(double mmHaut) {
        return mm(PAGE_H - mmHaut);
    }

    public PDFont courierGras() { return PDType1Font.COURIER_BOLD; }

    public PDFont helvetica() { return PDType1Font.HELVETICA; }

    public PDFont helveticaGras() { return PDType1Font.HELVETICA_BOLD; }

    public PDFont helveticaItalique() { return PDType1Font.HELVETICA_OBLIQUE; }

    public PDFont helveticaGrasItalique() { return PDType1Font.HELVETICA_BOLD_OBLIQUE; }

    public PDFont timesGras() { return PDType1Font.TIMES_BOLD; }

    public PDFont timesRoman() { return PDType1Font.TIMES_ROMAN; }

    /** Remplace les caractères non imprimables avec les polices standard (WinAnsi). */
    public String nettoyer(String texte, PDFont font) {
        if (texte == null) return "";
        String t = texte.replace(' ', ' ').replace(' ', ' ').replace('\t', ' ')
                .replace("\r", "").replace("\n", " ").replace('‐', '-').replace('‑', '-');
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            String s = String.valueOf(c);
            try {
                font.getStringWidth(s);
                sb.append(c);
            } catch (IllegalArgumentException | IOException e) {
                String base = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
                sb.append(base.isEmpty() ? "?" : base.charAt(0));
            }
        }
        return sb.toString();
    }

    public double largeurMm(String texte, PDFont font, float taille) {
        try {
            return font.getStringWidth(nettoyer(texte.replace('\u0001', ' '), font)) / 1000f * taille / PT_PAR_MM;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Écrit un texte, ligne de base à (xMm, yMm depuis le haut). */
    public void ecrire(PDPageContentStream cs, String texte, PDFont font, float taille, double xMm, double yMm) throws IOException {
        cs.beginText();
        cs.setFont(font, taille);
        cs.newLineAtOffset(x(xMm), y(yMm));
        cs.showText(nettoyer(texte, font));
        cs.endText();
    }

    /** Écrit une ligne justifiée sur la largeur donnée (largeur 0 = alignée à gauche). */
    public void ecrireJustifie(PDPageContentStream cs, String ligne, PDFont font, float taille, double xMm, double yMm,
                               double largeurMm) throws IOException {
        String[] mots = nettoyer(ligne, font).trim().split(" +");
        if (largeurMm <= 0 || mots.length < 2) {
            ecrire(cs, ligne, font, taille, xMm, yMm);
            return;
        }
        double total = 0;
        for (String m : mots) total += largeurMm(m, font, taille);
        double espace = (largeurMm - total) / (mots.length - 1);
        if (espace > largeurMm(" ", font, taille) * 4) {
            ecrire(cs, ligne, font, taille, xMm, yMm);
            return;
        }
        double x = xMm;
        for (String m : mots) {
            ecrire(cs, m, font, taille, x, yMm);
            x += largeurMm(m, font, taille) + espace;
        }
    }

    public void ecrireCentre(PDPageContentStream cs, String texte, PDFont font, float taille, double centreMm, double yMm) throws IOException {
        ecrire(cs, texte, font, taille, centreMm - largeurMm(texte, font, taille) / 2, yMm);
    }

    public void ligne(PDPageContentStream cs, double x1, double y1, double x2, double y2, double epaisseur) throws IOException {
        cs.setLineWidth(mm(epaisseur));
        cs.moveTo(x(x1), y(y1));
        cs.lineTo(x(x2), y(y2));
        cs.stroke();
    }

    /** Découpe un paragraphe en lignes ne dépassant pas la largeur (mm). La 1re ligne peut être indentée. */
    public List<String> decouper(String texte, PDFont font, float taille, double largeurMm, double retraitMm) {
        List<String> lignes = new ArrayList<>();
        // Les guillemets français restent collés au mot qu'ils entourent
        String propre = nettoyer(texte, font).replaceAll("\\s+", " ").trim()
                .replace("« ", "«\u0001").replace(" »", "\u0001»")
                // ne jamais couper « n° 1234 » ni « (03a 69ca) »
                .replace("n° ", "n°\u0001").replace("N° ", "N°\u0001")
                .replaceAll("(\\d+a) (\\d+ca)", "$1\u0001$2");
        if (propre.isEmpty()) return lignes;
        StringBuilder courante = new StringBuilder();
        double dispo = largeurMm - retraitMm;
        for (String mot : propre.split(" ")) {
            String essai = courante.isEmpty() ? mot : courante + " " + mot;
            if (largeurMm(essai, font, taille) <= dispo) {
                courante.setLength(0);
                courante.append(essai);
            } else {
                if (!courante.isEmpty()) {
                    lignes.add(courante.toString());
                    courante.setLength(0);
                    dispo = largeurMm;
                }
                // mot plus long qu'une ligne : coupure forcée
                String reste = mot;
                while (largeurMm(reste, font, taille) > dispo) {
                    int k = reste.length() - 1;
                    while (k > 1 && largeurMm(reste.substring(0, k), font, taille) > dispo) k--;
                    lignes.add(reste.substring(0, k));
                    reste = reste.substring(k);
                    dispo = largeurMm;
                }
                courante.append(reste);
            }
        }
        if (!courante.isEmpty()) lignes.add(courante.toString());
        lignes.replaceAll(l -> l.replace('\u0001', ' '));
        return lignes;
    }
}
