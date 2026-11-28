package bi.gov.titres.croquis;

import bi.gov.titres.croquis.CroquisInput.Construction;
import bi.gov.titres.croquis.CroquisInput.Sommet;
import bi.gov.titres.croquis.CroquisResultat.Cote;
import bi.gov.titres.croquis.CroquisResultat.SommetCalcule;
import bi.gov.titres.croquis.Dessin.Couleur;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Moteur du croquis : à partir des coordonnées des bornes (UTM, mètres) il calcule
 * superficie, longueurs, angles (grades), gisements, contrôle la cohérence avec le PV,
 * choisit l'échelle et produit le dessin vectoriel du croquis.
 */
public final class CroquisMoteur {

    /** Échelles usuelles du cadastre, de la plus grande à la plus petite. */
    public static final int[] ECHELLES = {100, 200, 250, 500, 1000, 1250, 2000, 2500, 5000, 10000, 20000, 50000};

    private static final double EXTENSION_MM = 5.0;
    private static final double TAILLE_VOISIN = 2.8;
    private static final double TAILLE_NUMERO = 2.6;
    private static final double TAILLE_LONGUEUR = 2.1;

    private CroquisMoteur() {
    }

    public static CroquisResultat calculer(CroquisInput in) {
        List<String> erreurs = new ArrayList<>();
        List<String> alertes = new ArrayList<>();
        List<Sommet> s = in.sommets() == null ? List.of() : in.sommets();
        int echelleDefaut = in.echelleForcee() != null ? in.echelleForcee() : 500;

        if (s.size() < 3) {
            erreurs.add("Il faut au moins 3 sommets (bornes) pour calculer la parcelle.");
            return new CroquisResultat(0, 0, echelleDefaut, List.of(), List.of(), erreurs, alertes, Map.of(),
                    dessinVide(in));
        }
        int n = s.size();
        List<Pt> p = new ArrayList<>();
        for (Sommet v : s) p.add(new Pt(v.x(), v.y()));

        // ---- Contrôles de saisie
        for (int i = 0; i < n; i++) {
            Sommet v = s.get(i);
            if (v.x() < 100_000 || v.x() > 900_000 || v.y() < 0 || v.y() > 10_000_000) {
                alertes.add("Sommet " + v.numero() + " : coordonnées hors de la plage UTM attendue (X 100 000–900 000, Y 0–10 000 000).");
            }
            Pt a = p.get(i), b = p.get((i + 1) % n);
            if (b.moins(a).norme() < 0.005) {
                erreurs.add("Les sommets " + v.numero() + " et " + s.get((i + 1) % n).numero() + " sont confondus.");
            }
        }
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                if (j == i + 1 || (i == 0 && j == n - 1)) continue;
                if (seCroisent(p.get(i), p.get((i + 1) % n), p.get(j), p.get((j + 1) % n))) {
                    erreurs.add("Les côtés " + s.get(i).numero() + "-" + s.get((i + 1) % n).numero() + " et "
                            + s.get(j).numero() + "-" + s.get((j + 1) % n).numero()
                            + " se croisent : vérifiez l'ordre des sommets.");
                }
            }
        }

        // ---- Superficie et orientation
        double aire2 = 0;
        for (int i = 0; i < n; i++) aire2 += p.get(i).cross(p.get((i + 1) % n));
        double superficie = Math.abs(aire2) / 2.0;
        boolean antiHoraire = aire2 > 0;

        // ---- Côtés
        List<Cote> cotes = new ArrayList<>();
        double perimetre = 0;
        for (int i = 0; i < n; i++) {
            Pt a = p.get(i), b = p.get((i + 1) % n);
            Pt d = b.moins(a);
            double l = d.norme();
            perimetre += l;
            double gis = Math.toDegrees(Math.atan2(d.x(), d.y())) * 400.0 / 360.0;
            if (gis < 0) gis += 400;
            Double decl = s.get(i).longueurDeclaree();
            Double ecart = decl == null ? null : arrondi(l - decl, 2);
            boolean alerte = ecart != null && Math.abs(ecart) > in.toleranceLongueurM();
            if (alerte) {
                alertes.add(String.format(Locale.FRANCE, "Côté %s-%s : longueur calculée %.2f m ≠ longueur du PV %.2f m (écart %.2f m).",
                        s.get(i).numero(), s.get((i + 1) % n).numero(), l, decl, ecart));
            }
            cotes.add(new Cote(s.get(i).numero(), s.get((i + 1) % n).numero(), arrondi(l, 2), decl, ecart, alerte,
                    arrondi(gis, 2), s.get(i).voisin()));
        }

        // ---- Angles intérieurs (grades)
        List<SommetCalcule> sommets = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Pt prev = p.get((i - 1 + n) % n), v = p.get(i), next = p.get((i + 1) % n);
            Pt a = prev.moins(v), b = next.moins(v);
            double cos = a.dot(b) / (a.norme() * b.norme());
            double theta = Math.acos(Math.max(-1, Math.min(1, Double.isNaN(cos) ? 1 : cos)));
            double tour = v.moins(prev).cross(next.moins(v));
            boolean convexe = antiHoraire ? tour > 0 : tour < 0;
            double interieur = convexe ? theta : 2 * Math.PI - theta;
            double grades = interieur * 200.0 / Math.PI;
            Double angleDecl = s.get(i).angleDeclare();
            if (angleDecl != null && Math.abs(angleDecl - grades) > 0.5) {
                alertes.add(String.format(Locale.FRANCE, "Sommet %s : angle calculé %.2f gr ≠ angle du PV %.2f gr.",
                        s.get(i).numero(), grades, angleDecl));
            }
            sommets.add(new SommetCalcule(s.get(i).numero(), v.x(), v.y(), arrondi(grades, 2), angleDecl));
        }

        // ---- Superficie déclarée
        if (in.superficieDeclareeM2() != null && in.superficieDeclareeM2() > 0) {
            double ecartPct = Math.abs(superficie - in.superficieDeclareeM2()) / in.superficieDeclareeM2() * 100;
            if (ecartPct > in.toleranceSuperficiePct()) {
                alertes.add(String.format(Locale.FRANCE, "Superficie calculée %.2f m² ≠ superficie retenue %.2f m² (écart %.1f %%).",
                        superficie, in.superficieDeclareeM2(), ecartPct));
            }
        }

        // ---- Constructions dans la parcelle ?
        List<Construction> constructions = in.constructions() == null ? List.of() : in.constructions();
        for (Construction c : constructions) {
            if (c.points() == null || c.points().size() < 3) {
                alertes.add("Construction « " + nom(c) + " » ignorée : au moins 3 points nécessaires.");
                continue;
            }
            for (Pt q : c.points()) {
                if (!dansPolygone(q, p) && distanceAuPolygone(q, p) > 0.05) {
                    alertes.add("Construction « " + nom(c) + " » : un point est en dehors de la parcelle.");
                    break;
                }
            }
        }

        // ---- Contiguïtés suggérées (direction de la normale extérieure de chaque côté)
        Map<String, Set<String>> dirs = new LinkedHashMap<>();
        for (String d : List.of("Nord", "Est", "Sud", "Ouest")) dirs.put(d, new LinkedHashSet<>());
        for (int i = 0; i < n; i++) {
            String voisin = s.get(i).voisin();
            if (voisin == null || voisin.isBlank()) continue;
            Pt a = p.get(i), b = p.get((i + 1) % n);
            Pt nrm = normaleExterieure(a, b, p, 0.05);
            double az = Math.toDegrees(Math.atan2(nrm.x(), nrm.y()));
            if (az < 0) az += 360;
            String dir = az >= 315 || az < 45 ? "Nord" : az < 135 ? "Est" : az < 225 ? "Sud" : "Ouest";
            dirs.get(dir).add(voisin.trim());
        }
        Map<String, String> contiguites = new LinkedHashMap<>();
        dirs.forEach((k, v) -> contiguites.put(k, String.join(", ", v)));

        // ---- Échelle et dessin
        List<Pt> tous = new ArrayList<>(p);
        constructions.stream().filter(c -> c.points() != null).forEach(c -> tous.addAll(c.points()));
        int echelle = choisirEchelle(tous, in);
        Dessin dessin = dessiner(in, s, p, constructions, echelle);

        return new CroquisResultat(arrondi(superficie, 2), arrondi(perimetre, 2), echelle, cotes, sommets,
                erreurs, alertes, contiguites, dessin);
    }

    // =====================================================================
    //  Échelle
    // =====================================================================
    static int choisirEchelle(List<Pt> pts, CroquisInput in) {
        if (in.echelleForcee() != null && in.echelleForcee() > 0) return in.echelleForcee();
        double minX = pts.stream().mapToDouble(Pt::x).min().orElse(0), maxX = pts.stream().mapToDouble(Pt::x).max().orElse(1);
        double minY = pts.stream().mapToDouble(Pt::y).min().orElse(0), maxY = pts.stream().mapToDouble(Pt::y).max().orElse(1);
        double ex = Math.max(maxX - minX, 0.5), ey = Math.max(maxY - minY, 0.5);
        for (int e : ECHELLES) {
            if (ex * 1000 / e <= in.cadreLargeurMm() * 0.62 && ey * 1000 / e <= in.cadreHauteurMm() * 0.80) return e;
        }
        return ECHELLES[ECHELLES.length - 1];
    }

    // =====================================================================
    //  Dessin
    // =====================================================================
    private static Dessin dessiner(CroquisInput in, List<Sommet> s, List<Pt> monde, List<Construction> constructions, int echelle) {
        double w = in.cadreLargeurMm(), h = in.cadreHauteurMm();
        Dessin d = new Dessin(w, h);
        List<Pt> tous = new ArrayList<>(monde);
        constructions.stream().filter(c -> c.points() != null).forEach(c -> tous.addAll(c.points()));
        double minX = tous.stream().mapToDouble(Pt::x).min().orElse(0), maxX = tous.stream().mapToDouble(Pt::x).max().orElse(0);
        double minY = tous.stream().mapToDouble(Pt::y).min().orElse(0), maxY = tous.stream().mapToDouble(Pt::y).max().orElse(0);
        double cx = (minX + maxX) / 2, cy = (minY + maxY) / 2;
        double k = 1000.0 / echelle;
        double ox = w / 2 - 4; // léger décalage à gauche : la flèche du Nord occupe le coin droit
        double oy = h / 2;

        List<Pt> q = new ArrayList<>();
        for (Pt m : monde) q.add(new Pt(ox + (m.x() - cx) * k, oy - (m.y() - cy) * k));
        int n = q.size();

        // 1. Limites des voisins : prolongement des côtés au-delà des bornes
        for (int i = 0; i < n; i++) {
            Pt a = q.get(i), b = q.get((i + 1) % n);
            Pt u = b.moins(a).unitaire();
            Pt debut = a, fin = b;
            Pt avant = a.moins(u.fois(EXTENSION_MM));
            Pt apres = b.plus(u.fois(EXTENSION_MM));
            if (!dansPolygone(a.moins(u.fois(EXTENSION_MM / 2)), q)) debut = avant;
            if (!dansPolygone(b.plus(u.fois(EXTENSION_MM / 2)), q)) fin = apres;
            d.getTraits().add(new Dessin.Trait(debut, fin, 0.25, Couleur.NOIR));
        }

        // 2. Constructions
        for (Construction c : constructions) {
            if (c.points() == null || c.points().size() < 3) continue;
            List<Pt> cq = new ArrayList<>();
            for (Pt m : c.points()) cq.add(new Pt(ox + (m.x() - cx) * k, oy - (m.y() - cy) * k));
            String style = c.remplissage() == null ? "HACHURE" : c.remplissage();
            switch (style) {
                case "HACHURE" -> hachurer(d, cq, 1.0);
                case "POINTILLE" -> pointiller(d, cq, 1.6);
                case "CROIX" -> {
                    int m = cq.size();
                    d.getTraits().add(new Dessin.Trait(cq.get(0), cq.get(m / 2), 0.25, Couleur.NOIR));
                    d.getTraits().add(new Dessin.Trait(cq.get(1), cq.get((1 + m / 2) % m), 0.25, Couleur.NOIR));
                }
                default -> { }
            }
            d.getPolygones().add(new Dessin.Polygone(cq, 0.3, Couleur.NOIR));
        }

        // 3. Contour de la parcelle (rouge, comme sur les titres)
        d.getPolygones().add(new Dessin.Polygone(q, 0.55, Couleur.ROUGE));

        // 4. Numéros des bornes
        if (in.afficherNumeros()) {
            for (int i = 0; i < n; i++) {
                Pt v = q.get(i), prev = q.get((i - 1 + n) % n), next = q.get((i + 1) % n);
                Pt dir = prev.moins(v).unitaire().plus(next.moins(v).unitaire()).fois(-1);
                if (dir.norme() < 1e-6) dir = normaleExterieure(v, next, q, 0.5);
                dir = dir.unitaire();
                if (dansPolygone(v.plus(dir.fois(0.8)), q)) dir = dir.fois(-1);
                Pt pos = borner(v.plus(dir.fois(3.0)), w, h);
                d.getTextes().add(new Dessin.Texte(pos, s.get(i).numero(), TAILLE_NUMERO, 0, false, false));
            }
        }

        // 5. Voisins : un libellé par groupe de côtés consécutifs ayant le même voisin, sur le plus long
        List<int[]> groupes = groupesVoisins(s);
        for (int[] g : groupes) {
            int meilleur = g[0];
            double lmax = -1;
            for (int idx = 0; idx < g[1]; idx++) {
                int i = (g[0] + idx) % n;
                double l = q.get((i + 1) % n).moins(q.get(i)).norme();
                if (l > lmax) {
                    lmax = l;
                    meilleur = i;
                }
            }
            Pt a = q.get(meilleur), b = q.get((meilleur + 1) % n);
            Pt milieu = a.plus(b).fois(0.5);
            Pt nrm = normaleExterieure(a, b, q, 0.5);
            Pt pos = borner(milieu.plus(nrm.fois(3.6)), w, h);
            d.getTextes().add(new Dessin.Texte(pos, s.get(meilleur).voisin().trim(), TAILLE_VOISIN, angleLisible(a, b), false, true));
        }

        // 6. Longueurs des côtés (optionnel), à l'intérieur de la parcelle
        if (in.afficherLongueurs()) {
            for (int i = 0; i < n; i++) {
                Pt a = q.get(i), b = q.get((i + 1) % n);
                double l = monde.get((i + 1) % n).moins(monde.get(i)).norme();
                Pt milieu = a.plus(b).fois(0.5);
                Pt nrm = normaleExterieure(a, b, q, 0.5);
                Pt pos = milieu.moins(nrm.fois(2.0));
                d.getTextes().add(new Dessin.Texte(pos, String.format(Locale.FRANCE, "%.2f", l), TAILLE_LONGUEUR,
                        angleLisible(a, b), false, false));
            }
        }

        // 7. Flèche du Nord
        double fx = w - 8, fy = 4;
        d.getTraits().add(new Dessin.Trait(new Pt(fx, fy), new Pt(fx, fy + 12), 0.35, Couleur.NOIR));
        d.getTriangles().add(new Dessin.Triangle(new Pt(fx, fy), new Pt(fx + 1.7, fy + 4.6), new Pt(fx, fy + 3.6), Couleur.NOIR));
        d.getTriangles().add(new Dessin.Triangle(new Pt(fx, fy), new Pt(fx - 1.7, fy + 4.6), new Pt(fx, fy + 3.6), new Couleur(1, 1, 1)));
        d.getTraits().add(new Dessin.Trait(new Pt(fx, fy), new Pt(fx - 1.7, fy + 4.6), 0.2, Couleur.NOIR));
        d.getTraits().add(new Dessin.Trait(new Pt(fx - 1.7, fy + 4.6), new Pt(fx, fy + 3.6), 0.2, Couleur.NOIR));
        d.getTextes().add(new Dessin.Texte(new Pt(fx, fy + 15.5), "N", 3.2, 0, true, false));
        return d;
    }

    private static Dessin dessinVide(CroquisInput in) {
        Dessin d = new Dessin(in.cadreLargeurMm(), in.cadreHauteurMm());
        d.getTextes().add(new Dessin.Texte(new Pt(in.cadreLargeurMm() / 2, in.cadreHauteurMm() / 2),
                "Saisissez au moins 3 sommets", 3.5, 0, false, true));
        return d;
    }

    /** Groupes [indexDebut, nombre] de côtés consécutifs ayant le même voisin (non vide). */
    private static List<int[]> groupesVoisins(List<Sommet> s) {
        int n = s.size();
        List<int[]> groupes = new ArrayList<>();
        int depart = -1;
        for (int i = 0; i < n; i++) {
            if (!memeVoisin(s.get((i - 1 + n) % n), s.get(i))) {
                depart = i;
                break;
            }
        }
        if (depart < 0) {
            if (vide(s.get(0).voisin())) return groupes;
            groupes.add(new int[]{0, n});
            return groupes;
        }
        int i = 0;
        while (i < n) {
            int idx = (depart + i) % n;
            int taille = 1;
            while (i + taille < n && memeVoisin(s.get(idx), s.get((depart + i + taille) % n))) taille++;
            if (!vide(s.get(idx).voisin())) groupes.add(new int[]{idx, taille});
            i += taille;
        }
        return groupes;
    }

    private static boolean memeVoisin(Sommet a, Sommet b) {
        return !vide(a.voisin()) && !vide(b.voisin()) && a.voisin().trim().equalsIgnoreCase(b.voisin().trim());
    }

    private static boolean vide(String s) {
        return s == null || s.isBlank();
    }

    private static String nom(Construction c) {
        return vide(c.libelle()) ? "sans nom" : c.libelle();
    }

    /** Angle d'écriture le long du côté, toujours lisible (jamais à l'envers). */
    private static double angleLisible(Pt a, Pt b) {
        double ang = Math.toDegrees(Math.atan2(b.y() - a.y(), b.x() - a.x()));
        if (ang > 90) ang -= 180;
        if (ang <= -90) ang += 180;
        return arrondi(ang, 2);
    }

    private static Pt borner(Pt p, double w, double h) {
        return new Pt(Math.max(3, Math.min(w - 3, p.x())), Math.max(3, Math.min(h - 3, p.y())));
    }

    /** Normale unitaire du côté [a,b] orientée vers l'extérieur du polygone. */
    static Pt normaleExterieure(Pt a, Pt b, List<Pt> poly, double test) {
        Pt d = b.moins(a).unitaire();
        Pt nrm = new Pt(d.y(), -d.x());
        Pt milieu = a.plus(b).fois(0.5);
        return dansPolygone(milieu.plus(nrm.fois(test)), poly) ? nrm.fois(-1) : nrm;
    }

    // =====================================================================
    //  Remplissages des constructions
    // =====================================================================
    private static void hachurer(Dessin d, List<Pt> poly, double pas) {
        double c = Math.cos(Math.toRadians(45)), s = Math.sin(Math.toRadians(45));
        List<Pt> r = new ArrayList<>();
        for (Pt p : poly) r.add(new Pt(p.x() * c + p.y() * s, -p.x() * s + p.y() * c));
        double minY = r.stream().mapToDouble(Pt::y).min().orElse(0), maxY = r.stream().mapToDouble(Pt::y).max().orElse(0);
        for (double y = Math.floor(minY / pas) * pas + pas / 2; y < maxY; y += pas) {
            List<Double> xs = new ArrayList<>();
            for (int i = 0; i < r.size(); i++) {
                Pt a = r.get(i), b = r.get((i + 1) % r.size());
                if ((a.y() <= y && b.y() > y) || (b.y() <= y && a.y() > y)) {
                    xs.add(a.x() + (y - a.y()) * (b.x() - a.x()) / (b.y() - a.y()));
                }
            }
            xs.sort(Double::compare);
            for (int i = 0; i + 1 < xs.size(); i += 2) {
                Pt p1 = new Pt(xs.get(i) * c - y * s, xs.get(i) * s + y * c);
                Pt p2 = new Pt(xs.get(i + 1) * c - y * s, xs.get(i + 1) * s + y * c);
                d.getTraits().add(new Dessin.Trait(p1, p2, 0.12, Couleur.NOIR));
            }
        }
    }

    private static void pointiller(Dessin d, List<Pt> poly, double pas) {
        double minX = poly.stream().mapToDouble(Pt::x).min().orElse(0), maxX = poly.stream().mapToDouble(Pt::x).max().orElse(0);
        double minY = poly.stream().mapToDouble(Pt::y).min().orElse(0), maxY = poly.stream().mapToDouble(Pt::y).max().orElse(0);
        int ligne = 0;
        for (double y = minY + pas / 2; y < maxY; y += pas, ligne++) {
            for (double x = minX + pas / 2 + (ligne % 2) * pas / 2; x < maxX; x += pas) {
                Pt p = new Pt(x, y);
                if (dansPolygone(p, poly)) d.getDisques().add(new Dessin.Disque(p, 0.18, Couleur.NOIR));
            }
        }
    }

    // =====================================================================
    //  Géométrie
    // =====================================================================
    static boolean dansPolygone(Pt p, List<Pt> poly) {
        boolean dedans = false;
        for (int i = 0, j = poly.size() - 1; i < poly.size(); j = i++) {
            Pt a = poly.get(i), b = poly.get(j);
            if ((a.y() > p.y()) != (b.y() > p.y())
                    && p.x() < (b.x() - a.x()) * (p.y() - a.y()) / (b.y() - a.y()) + a.x()) {
                dedans = !dedans;
            }
        }
        return dedans;
    }

    private static double distanceAuPolygone(Pt p, List<Pt> poly) {
        double min = Double.MAX_VALUE;
        for (int i = 0; i < poly.size(); i++) {
            Pt a = poly.get(i), b = poly.get((i + 1) % poly.size());
            Pt ab = b.moins(a);
            double t = Math.max(0, Math.min(1, p.moins(a).dot(ab) / Math.max(ab.dot(ab), 1e-12)));
            min = Math.min(min, p.moins(a.plus(ab.fois(t))).norme());
        }
        return min;
    }

    private static boolean seCroisent(Pt p1, Pt p2, Pt p3, Pt p4) {
        double d1 = orient(p3, p4, p1), d2 = orient(p3, p4, p2), d3 = orient(p1, p2, p3), d4 = orient(p1, p2, p4);
        return ((d1 > 1e-9 && d2 < -1e-9) || (d1 < -1e-9 && d2 > 1e-9))
                && ((d3 > 1e-9 && d4 < -1e-9) || (d3 < -1e-9 && d4 > 1e-9));
    }

    private static double orient(Pt a, Pt b, Pt c) {
        return b.moins(a).cross(c.moins(a));
    }

    private static double arrondi(double v, int dec) {
        double f = Math.pow(10, dec);
        return Math.round(v * f) / f;
    }
}
