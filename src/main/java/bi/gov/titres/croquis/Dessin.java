package bi.gov.titres.croquis;

import java.util.ArrayList;
import java.util.List;

/**
 * Dessin vectoriel indépendant du support (millimètres, origine en haut à gauche, Y vers le bas).
 * Rendu identique en SVG (écran) et en PDF (impression).
 */
public class Dessin {

    public record Couleur(double r, double g, double b) {
        public static final Couleur NOIR = new Couleur(0, 0, 0);
        public static final Couleur ROUGE = new Couleur(0.78, 0.08, 0.08);
        public static final Couleur GRIS = new Couleur(0.35, 0.35, 0.35);
    }

    public record Trait(Pt a, Pt b, double epaisseur, Couleur couleur) {
    }

    public record Polygone(List<Pt> points, double epaisseur, Couleur couleur) {
    }

    public record Disque(Pt centre, double rayon, Couleur couleur) {
    }

    public record Triangle(Pt a, Pt b, Pt c, Couleur couleur) {
    }

    /** Texte centré sur (position), rotation en degrés (sens horaire à l'écran). */
    public record Texte(Pt position, String texte, double tailleMm, double rotationDeg, boolean gras, boolean italique) {
    }

    private final double largeur;
    private final double hauteur;
    private final List<Trait> traits = new ArrayList<>();
    private final List<Polygone> polygones = new ArrayList<>();
    private final List<Disque> disques = new ArrayList<>();
    private final List<Triangle> triangles = new ArrayList<>();
    private final List<Texte> textes = new ArrayList<>();

    public Dessin(double largeur, double hauteur) {
        this.largeur = largeur;
        this.hauteur = hauteur;
    }

    public double getLargeur() { return largeur; }

    public double getHauteur() { return hauteur; }

    public List<Trait> getTraits() { return traits; }

    public List<Polygone> getPolygones() { return polygones; }

    public List<Disque> getDisques() { return disques; }

    public List<Triangle> getTriangles() { return triangles; }

    public List<Texte> getTextes() { return textes; }
}
