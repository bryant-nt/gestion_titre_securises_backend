package bi.gov.titres.util;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Remplace les variables {nom} d'un modèle de texte. Variable vide ou inconnue -> « ........ ». */
public final class Gabarit {

    private static final Pattern VAR = Pattern.compile("\\{([a-z_]+)}");

    private Gabarit() {
    }

    public static String remplir(String modele, Map<String, String> variables) {
        if (modele == null) return "";
        Matcher m = VAR.matcher(modele);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String cle = m.group(1);
            String valeur;
            if ("echelle".equals(cle) && !variables.containsKey("echelle")) {
                valeur = "{echelle}"; // remplacé après le calcul de l'échelle
            } else {
                valeur = variables.get(cle);
                if (valeur == null || valeur.isBlank()) valeur = "........";
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(valeur));
        }
        m.appendTail(sb);
        return sb.toString().replaceAll("[ \\t]+", " ").replace(" ,", ",").replaceAll(" \\.(?!\\.)", ".")
                .replaceAll("(?<!\\.)\\.\\.(?!\\.)", ".").replace(",,", ",").trim();
    }
}
