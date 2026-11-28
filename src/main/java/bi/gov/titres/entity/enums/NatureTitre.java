package bi.gov.titres.entity.enums;

/** Situation du requérant : il possède déjà un titre (non sécurisé) à remplacer, ou il reçoit son premier titre. */
public enum NatureTitre {
    REMPLACEMENT("Remplacement d'un titre existant"),
    PREMIERE_DELIVRANCE("Première délivrance");

    private final String libelle;

    NatureTitre(String libelle) { this.libelle = libelle; }

    public String getLibelle() { return libelle; }
}
