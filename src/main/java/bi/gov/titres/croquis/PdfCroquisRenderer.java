package bi.gov.titres.croquis;

import bi.gov.titres.pdf.PdfOutils;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.util.Matrix;

import java.io.IOException;

/** Rendu vectoriel du croquis dans le PDF du titre (même dessin que l'aperçu SVG). */
public final class PdfCroquisRenderer {

    private PdfCroquisRenderer() {
    }

    /**
     * @param gauche  position X (mm) du coin haut-gauche du cadre sur la page
     * @param haut    position Y (mm, depuis le haut de la page) du coin haut-gauche du cadre
     */
    public static void rendre(PDPageContentStream cs, Dessin d, PdfOutils o, double gauche, double haut) throws IOException {
        // Cadre
        cs.setStrokingColor(0f, 0f, 0f);
        cs.setLineWidth(o.mm(0.35));
        cs.addRect(o.x(gauche), o.y(haut + d.getHauteur()), o.mm(d.getLargeur()), o.mm(d.getHauteur()));
        cs.stroke();

        cs.saveGraphicsState();
        cs.addRect(o.x(gauche), o.y(haut + d.getHauteur()), o.mm(d.getLargeur()), o.mm(d.getHauteur()));
        cs.clip();

        for (Dessin.Disque c : d.getDisques()) {
            couleurFond(cs, c.couleur());
            double r = c.rayon();
            double cx = gauche + c.centre().x(), cy = haut + c.centre().y();
            cs.addRect(o.x(cx - r), o.y(cy + r), o.mm(2 * r), o.mm(2 * r));
            cs.fill();
        }
        cs.setLineCapStyle(1);
        for (Dessin.Trait t : d.getTraits()) {
            couleurTrait(cs, t.couleur());
            cs.setLineWidth(o.mm(t.epaisseur()));
            cs.moveTo(o.x(gauche + t.a().x()), o.y(haut + t.a().y()));
            cs.lineTo(o.x(gauche + t.b().x()), o.y(haut + t.b().y()));
            cs.stroke();
        }
        for (Dessin.Triangle t : d.getTriangles()) {
            couleurFond(cs, t.couleur());
            cs.moveTo(o.x(gauche + t.a().x()), o.y(haut + t.a().y()));
            cs.lineTo(o.x(gauche + t.b().x()), o.y(haut + t.b().y()));
            cs.lineTo(o.x(gauche + t.c().x()), o.y(haut + t.c().y()));
            cs.closePath();
            cs.fill();
        }
        cs.setLineJoinStyle(1);
        for (Dessin.Polygone p : d.getPolygones()) {
            couleurTrait(cs, p.couleur());
            cs.setLineWidth(o.mm(p.epaisseur()));
            for (int i = 0; i < p.points().size(); i++) {
                Pt pt = p.points().get(i);
                if (i == 0) cs.moveTo(o.x(gauche + pt.x()), o.y(haut + pt.y()));
                else cs.lineTo(o.x(gauche + pt.x()), o.y(haut + pt.y()));
            }
            cs.closePath();
            cs.stroke();
        }
        cs.setNonStrokingColor(0f, 0f, 0f);
        for (Dessin.Texte t : d.getTextes()) {
            PDFont font = t.gras() ? o.helveticaGras() : t.italique() ? o.helveticaItalique() : o.helvetica();
            float taille = (float) (t.tailleMm() / 0.3528); // mm -> points
            String texte = o.nettoyer(t.texte(), font);
            float largeur = font.getStringWidth(texte) / 1000f * taille;
            float hautCap = font.getFontDescriptor().getCapHeight() / 1000f * taille;
            double ang = Math.toRadians(-t.rotationDeg());
            float px = o.x(gauche + t.position().x()), py = o.y(haut + t.position().y());
            // centrage : on recule de la moitié de la largeur et descend de la moitié de la hauteur des capitales
            float dx = -largeur / 2f, dy = -hautCap / 2f;
            float tx = (float) (px + dx * Math.cos(ang) - dy * Math.sin(ang));
            float ty = (float) (py + dx * Math.sin(ang) + dy * Math.cos(ang));
            cs.beginText();
            cs.setFont(font, taille);
            cs.setTextMatrix(Matrix.getRotateInstance(ang, tx, ty));
            cs.showText(texte);
            cs.endText();
        }
        cs.restoreGraphicsState();
    }

    private static void couleurTrait(PDPageContentStream cs, Dessin.Couleur c) throws IOException {
        cs.setStrokingColor((float) c.r(), (float) c.g(), (float) c.b());
    }

    private static void couleurFond(PDPageContentStream cs, Dessin.Couleur c) throws IOException {
        cs.setNonStrokingColor((float) c.r(), (float) c.g(), (float) c.b());
    }
}
