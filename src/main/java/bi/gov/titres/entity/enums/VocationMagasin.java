package bi.gov.titres.entity.enums;

/** Ce que l'archiviste range dans un magasin (indicatif : le classement reste libre). */
public enum VocationMagasin {
    MIXTE("Mixte"),
    DOSSIERS("Dossiers des titres"),
    DUPLICATAS("Duplicatas"),
    FICHES_PARCELLAIRES("Fiches parcellaires"),
    FICHES_PROPRIETE("Fiches de propriété"),
    FICHES_FACTURIER("Fiches facturier");

    private final String libelle;

    VocationMagasin(String libelle) { this.libelle = libelle; }

    public String getLibelle() { return libelle; }
}
