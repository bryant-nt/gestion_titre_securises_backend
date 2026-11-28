package bi.gov.titres.croquis;

import java.util.List;

/**
 * Données d'entrée du moteur de croquis.
 *
 * @param cadreLargeurMm  largeur du cadre du croquis sur le titre
 * @param cadreHauteurMm  hauteur du cadre du croquis sur le titre
 */
public record CroquisInput(List<Sommet> sommets, List<Construction> constructions, Integer echelleForcee,
                           boolean afficherLongueurs, boolean afficherNumeros, double cadreLargeurMm,
                           double cadreHauteurMm, double toleranceLongueurM, Double superficieDeclareeM2,
                           double toleranceSuperficiePct) {

    /** Sommet : le côté porté va de ce sommet au suivant ; voisin = libellé de ce côté. */
    public record Sommet(String numero, double x, double y, String voisin, Double longueurDeclaree, Double angleDeclare) {
    }

    /** Construction : polygone + style (HACHURE, POINTILLE, CROIX, VIDE). */
    public record Construction(String libelle, String remplissage, List<Pt> points) {
    }
}
