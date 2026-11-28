package bi.gov.titres.entity.enums;

/** Cycle de vie : BROUILLON -> SOUMIS -> VERIFIE -> VALIDE -> IMPRIME (REJETE renvoie à l'indexeur). */
public enum StatutTitre {
    BROUILLON("Brouillon"),
    SOUMIS("Soumis à vérification"),
    VERIFIE("Vérifié"),
    VALIDE("Validé – prêt à imprimer"),
    IMPRIME("Imprimé"),
    REJETE("Rejeté");

    private final String libelle;

    StatutTitre(String libelle) { this.libelle = libelle; }

    public String getLibelle() { return libelle; }

    public boolean modifiable() {
        return this == BROUILLON || this == REJETE || this == SOUMIS;
    }
}
