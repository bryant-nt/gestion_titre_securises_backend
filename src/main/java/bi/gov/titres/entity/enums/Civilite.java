package bi.gov.titres.entity.enums;

public enum Civilite {
    MONSIEUR("Monsieur", "fils"),
    MADAME("Madame", "fille"),
    MADEMOISELLE("Mademoiselle", "fille"),
    PERSONNE_MORALE("", "");

    private final String libelle;
    private final String filiation;

    Civilite(String libelle, String filiation) {
        this.libelle = libelle;
        this.filiation = filiation;
    }

    public String getLibelle() { return libelle; }

    public String getFiliation() { return filiation; }
}
