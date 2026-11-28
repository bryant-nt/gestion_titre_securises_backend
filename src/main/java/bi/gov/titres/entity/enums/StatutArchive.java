package bi.gov.titres.entity.enums;

/** Situation physique d'un dossier d'archive. */
public enum StatutArchive {
    NON_CLASSE("Non classé"),
    EN_PLACE("En place"),
    SORTI("Sorti");

    private final String libelle;

    StatutArchive(String libelle) { this.libelle = libelle; }

    public String getLibelle() { return libelle; }
}
