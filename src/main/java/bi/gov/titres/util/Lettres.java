package bi.gov.titres.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Conversion automatique en toutes lettres (français) :
 * nombres, dates (« vingt-sept juin deux mille vingt-cinq ») et superficies
 * (« trois ares, vingt-trois centiares (03a 23ca) »).
 */
public final class Lettres {

    private static final String[] UNITES = {"zéro", "un", "deux", "trois", "quatre", "cinq", "six", "sept", "huit", "neuf",
            "dix", "onze", "douze", "treize", "quatorze", "quinze", "seize", "dix-sept", "dix-huit", "dix-neuf"};
    private static final String[] DIZAINES = {"", "", "vingt", "trente", "quarante", "cinquante", "soixante"};
    private static final String[] MOIS = {"janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août",
            "septembre", "octobre", "novembre", "décembre"};

    private Lettres() {
    }

    public static String nombre(long n) {
        if (n < 0) return "moins " + nombre(-n);
        if (n == 0) return "zéro";
        return convertir(n, true).trim();
    }

    private static String convertir(long n, boolean finale) {
        if (n >= 1_000_000_000L) {
            long q = n / 1_000_000_000L, r = n % 1_000_000_000L;
            String s = nombre(q) + (q > 1 ? " milliards" : " milliard");
            return r == 0 ? s : s + " " + convertir(r, finale);
        }
        if (n >= 1_000_000) {
            long q = n / 1_000_000, r = n % 1_000_000;
            String s = convertir(q, false) + (q > 1 ? " millions" : " million");
            return r == 0 ? s : s + " " + convertir(r, finale);
        }
        if (n >= 1000) {
            long q = n / 1000, r = n % 1000;
            String s = q == 1 ? "mille" : convertir(q, false) + " mille";
            return r == 0 ? s : s + " " + convertir(r, finale);
        }
        if (n >= 100) {
            long q = n / 100, r = n % 100;
            String s = q == 1 ? "cent" : UNITES[(int) q] + " cent";
            if (r == 0) return q > 1 && finale ? s + "s" : s;
            return s + " " + convertir(r, finale);
        }
        return moinsDeCent((int) n, finale);
    }

    private static String moinsDeCent(int n, boolean finale) {
        if (n < 20) return UNITES[n];
        int d = n / 10, u = n % 10;
        if (d == 7 || d == 9) {
            String base = d == 7 ? "soixante" : "quatre-vingt";
            int reste = 10 + u;
            if (d == 7 && u == 1) return "soixante et onze";
            return base + "-" + UNITES[reste];
        }
        if (d == 8) {
            if (u == 0) return finale ? "quatre-vingts" : "quatre-vingt";
            return "quatre-vingt-" + UNITES[u];
        }
        if (u == 0) return DIZAINES[d];
        if (u == 1) return DIZAINES[d] + " et un";
        return DIZAINES[d] + "-" + UNITES[u];
    }

    /** « vingt-sept juin deux mille vingt-cinq » (« premier » pour le 1er). */
    public static String date(LocalDate d) {
        if (d == null) return "";
        return jourMois(d) + " " + nombre(d.getYear());
    }

    /** « vingt-sept juin » */
    public static String jourMois(LocalDate d) {
        if (d == null) return "";
        String jour = d.getDayOfMonth() == 1 ? "premier" : nombre(d.getDayOfMonth());
        return jour + " " + MOIS[d.getMonthValue() - 1];
    }

    /** Partie de l'année après « Deux mille » : 2025 -> « vingt-cinq ». */
    public static String anneeApresDeuxMille(LocalDate d) {
        if (d == null) return "";
        int y = d.getYear();
        if (y >= 2000 && y < 3000) return y == 2000 ? "" : nombre(y - 2000);
        return nombre(y);
    }

    public static String mois(int mois) {
        return MOIS[mois - 1];
    }

    /** Décompose une superficie en m² : [hectares, ares, centiares] (arrondi au centiare). */
    public static long[] decomposer(BigDecimal m2) {
        long total = m2 == null ? 0 : m2.setScale(0, RoundingMode.HALF_UP).longValue();
        return new long[]{total / 10_000, (total % 10_000) / 100, total % 100};
    }

    /** « trois ares, vingt-trois centiares » */
    public static String superficieEnLettres(BigDecimal m2) {
        long[] p = decomposer(m2);
        List<String> parties = new ArrayList<>();
        if (p[0] > 0) parties.add(nombre(p[0]) + (p[0] > 1 ? " hectares" : " hectare"));
        if (p[1] > 0) parties.add(nombre(p[1]) + (p[1] > 1 ? " ares" : " are"));
        if (p[2] > 0) parties.add(nombre(p[2]) + (p[2] > 1 ? " centiares" : " centiare"));
        if (parties.isEmpty()) return "zéro centiare";
        return String.join(", ", parties);
    }

    /** « 03a 23ca », « 04a », « 1ha 02a 50ca » */
    public static String superficieEnChiffres(BigDecimal m2) {
        long[] p = decomposer(m2);
        List<String> parties = new ArrayList<>();
        if (p[0] > 0) parties.add(p[0] + "ha");
        if (p[1] > 0 || p[0] > 0) parties.add(String.format("%02da", p[1]));
        if (p[2] > 0) parties.add(String.format("%02dca", p[2]));
        if (parties.isEmpty()) return "00ca";
        return String.join(" ", parties);
    }
}
