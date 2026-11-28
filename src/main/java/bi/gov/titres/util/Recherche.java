package bi.gov.titres.util;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/** Recherche tolérante : minuscules, sans accents, plusieurs mots (tous doivent être trouvés). */
public final class Recherche {

    public static final int MOTS_MAX = 6;

    private Recherche() {
    }

    /** « Ndayisénga  JEAN » → « ndayisenga jean » */
    public static String normaliser(String s) {
        if (s == null) return "";
        String sansAccents = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sansAccents.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    /** Concatène les valeurs non vides, normalisées, pour la colonne de recherche. */
    public static String texte(String... valeurs) {
        String t = Arrays.stream(valeurs).filter(Objects::nonNull).map(Recherche::normaliser)
                .filter(v -> !v.isBlank()).collect(Collectors.joining(" | "));
        return t.length() > 2000 ? t.substring(0, 2000) : t;
    }

    /** Mots de la recherche sous forme « %mot% » (6 au maximum), complétés par des null. */
    public static String[] motifs(String q) {
        List<String> mots = new ArrayList<>();
        if (q != null) {
            for (String m : normaliser(q).split(" ")) {
                String propre = m.replace("%", "").replace("_", "\\_");
                if (!propre.isBlank() && mots.size() < MOTS_MAX) mots.add("%" + propre + "%");
            }
        }
        String[] r = new String[MOTS_MAX];
        for (int i = 0; i < MOTS_MAX; i++) r[i] = i < mots.size() ? mots.get(i) : null;
        return r;
    }
}
