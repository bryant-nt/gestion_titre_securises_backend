package bi.gov.titres.croquis;

import java.util.Locale;

/** Rendu SVG du croquis (aperçu instantané à l'écran pendant la saisie). */
public final class SvgRenderer {

    private SvgRenderer() {
    }

    public static String rendre(Dessin d) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US,
                "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 %.2f %.2f\" width=\"100%%\" height=\"100%%\" "
                        + "font-family=\"Arial, Helvetica, sans-serif\">", d.getLargeur(), d.getHauteur()));
        sb.append(String.format(Locale.US, "<rect x=\"0\" y=\"0\" width=\"%.2f\" height=\"%.2f\" fill=\"#ffffff\" stroke=\"#000\" stroke-width=\"0.35\"/>",
                d.getLargeur(), d.getHauteur()));
        for (Dessin.Disque c : d.getDisques()) {
            sb.append(String.format(Locale.US, "<circle cx=\"%.3f\" cy=\"%.3f\" r=\"%.3f\" fill=\"%s\"/>",
                    c.centre().x(), c.centre().y(), c.rayon(), rgb(c.couleur())));
        }
        for (Dessin.Trait t : d.getTraits()) {
            sb.append(String.format(Locale.US, "<line x1=\"%.3f\" y1=\"%.3f\" x2=\"%.3f\" y2=\"%.3f\" stroke=\"%s\" stroke-width=\"%.3f\" stroke-linecap=\"round\"/>",
                    t.a().x(), t.a().y(), t.b().x(), t.b().y(), rgb(t.couleur()), t.epaisseur()));
        }
        for (Dessin.Triangle t : d.getTriangles()) {
            sb.append(String.format(Locale.US, "<polygon points=\"%.3f,%.3f %.3f,%.3f %.3f,%.3f\" fill=\"%s\"/>",
                    t.a().x(), t.a().y(), t.b().x(), t.b().y(), t.c().x(), t.c().y(), rgb(t.couleur())));
        }
        for (Dessin.Polygone p : d.getPolygones()) {
            StringBuilder pts = new StringBuilder();
            p.points().forEach(pt -> pts.append(String.format(Locale.US, "%.3f,%.3f ", pt.x(), pt.y())));
            sb.append(String.format(Locale.US, "<polygon points=\"%s\" fill=\"none\" stroke=\"%s\" stroke-width=\"%.3f\" stroke-linejoin=\"round\"/>",
                    pts.toString().trim(), rgb(p.couleur()), p.epaisseur()));
        }
        for (Dessin.Texte t : d.getTextes()) {
            sb.append(String.format(Locale.US,
                    "<text x=\"%.3f\" y=\"%.3f\" font-size=\"%.2f\" text-anchor=\"middle\" dominant-baseline=\"central\"%s%s transform=\"rotate(%.2f %.3f %.3f)\">%s</text>",
                    t.position().x(), t.position().y(), t.tailleMm(),
                    t.gras() ? " font-weight=\"bold\"" : "", t.italique() ? " font-style=\"italic\"" : "",
                    t.rotationDeg(), t.position().x(), t.position().y(), echapper(t.texte())));
        }
        sb.append("</svg>");
        return sb.toString();
    }

    private static String rgb(Dessin.Couleur c) {
        return String.format("#%02x%02x%02x", (int) Math.round(c.r() * 255), (int) Math.round(c.g() * 255), (int) Math.round(c.b() * 255));
    }

    private static String echapper(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
