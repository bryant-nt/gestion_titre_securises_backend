package bi.gov.titres.pdf;

import java.util.List;

/**
 * Toutes les données, déjà mises en forme, nécessaires à l'impression d'un titre (A4, recto-verso).
 * Le croquis est l'image choisie par l'utilisateur (PNG), insérée telle quelle ; échelle facultative.
 */
public record TitreDocument(
        boolean apercu,
        // En-tête
        String republique,
        String ministere,
        String institution,
        String mentionType,
        String destination,
        /** Armoiries (à gauche) et logo DTFCN (à droite) dans l'en-tête ; non si le papier les porte déjà. */
        boolean logos,
        // Tableau d'identification
        String numeroDossier,
        String volume,
        String folio,
        String commune,
        String province,
        String localite,
        String numeroCadastral,
        String titulaire,
        String usage,
        String superficie,
        String procesVerbal,
        // Inscription au livre foncier
        List<String> paragraphes,
        String mentionCroquis,
        byte[] croquisImage,
        Integer echelle,
        List<Borne> bornes,
        String mentionCharges,
        // Délivrance
        String faitA,
        String conservateurTitre,
        String conservateurNom,
        // Verso
        String versoTitre,
        String annotationTexte,
        List<String> annotationsSupplementaires,
        // Vérification (QR code)
        String numeroSerie,
        String codeVerification,
        String urlVerification,
        // Format du papier et calage
        double papierLargeurMm,
        double papierHauteurMm,
        double decalageXMm,
        double decalageYMm) {

    public record Borne(String numero, String x, String y) {
    }
}
