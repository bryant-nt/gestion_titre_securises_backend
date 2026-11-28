package bi.gov.titres.entity.enums;

/** Événements de la vie d'un dossier d'archive (traçabilité complète). */
public enum TypeMouvementArchive {
    CREATION("Création du dossier"),
    VERSEMENT("Versement de documents"),
    RETRAIT_PIECE("Retrait d'un document"),
    CLASSEMENT("Classement"),
    DEPLACEMENT("Déplacement"),
    SORTIE("Sortie du dossier"),
    RETOUR("Retour du dossier"),
    MODIFICATION("Modification");

    private final String libelle;

    TypeMouvementArchive(String libelle) { this.libelle = libelle; }

    public String getLibelle() { return libelle; }
}
