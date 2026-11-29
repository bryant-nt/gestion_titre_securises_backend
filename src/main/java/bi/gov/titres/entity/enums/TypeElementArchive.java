package bi.gov.titres.entity.enums;

/**
 * Pièces d'un dossier que l'archiviste range physiquement à part, dans d'autres magasins :
 * le duplicata (sécurité) et les trois fiches. Le dossier numérique les garde quand même.
 */
public enum TypeElementArchive {
    DUPLICATA("Duplicata du titre", VocationMagasin.DUPLICATAS, TypeDocument.DUPLICATA_TITRE, "par ordre alphabétique des noms"),
    FICHE_PARCELLAIRE("Fiche parcellaire", VocationMagasin.FICHES_PARCELLAIRES, TypeDocument.FICHE_PARCELLAIRE, "par division"),
    FICHE_PROPRIETE("Fiche de propriété", VocationMagasin.FICHES_PROPRIETE, TypeDocument.FICHE_PROPRIETE, "par ordre alphabétique des noms"),
    FICHE_FACTURIER("Fiche facturier", VocationMagasin.FICHES_FACTURIER, TypeDocument.FICHE_FACTURIER, "par ordre alphabétique des noms");

    private final String libelle;
    private final VocationMagasin vocation;
    private final TypeDocument typeDocument;
    private final String regleTri;

    TypeElementArchive(String libelle, VocationMagasin vocation, TypeDocument typeDocument, String regleTri) {
        this.libelle = libelle;
        this.vocation = vocation;
        this.typeDocument = typeDocument;
        this.regleTri = regleTri;
    }

    public String getLibelle() { return libelle; }

    public VocationMagasin getVocation() { return vocation; }

    /** Type du document scanné qui en est la copie numérique dans le dossier. */
    public TypeDocument getTypeDocument() { return typeDocument; }

    public String getRegleTri() { return regleTri; }

    public static TypeElementArchive pourDocument(String code) {
        for (TypeElementArchive e : values()) if (e.typeDocument.name().equals(code)) return e;
        return null;
    }
}
