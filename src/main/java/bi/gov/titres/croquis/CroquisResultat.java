package bi.gov.titres.croquis;

import java.util.List;
import java.util.Map;

public record CroquisResultat(
        double superficieM2,
        double perimetreM,
        int echelle,
        List<Cote> cotes,
        List<SommetCalcule> sommets,
        List<String> erreurs,
        List<String> alertes,
        Map<String, String> contiguitesSuggerees,
        Dessin dessin) {

    public boolean valide() {
        return erreurs.isEmpty();
    }

    public record Cote(String de, String a, double longueur, Double longueurDeclaree, Double ecart, boolean alerte,
                       double gisementGrades, String voisin) {
    }

    public record SommetCalcule(String numero, double x, double y, double angleGrades, Double angleDeclare) {
    }
}
