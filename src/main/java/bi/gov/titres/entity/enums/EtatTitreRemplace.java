package bi.gov.titres.entity.enums;

/** État de l'ancien titre (non sécurisé) remplacé par le titre sécurisé. */
public enum EtatTitreRemplace {
    REMIS("Remis à la Conservation", "remis à la Conservation des Titres Fonciers"),
    DETERIORE("Remis détérioré", "remis en état détérioré à la Conservation des Titres Fonciers"),
    PERDU("Déclaré perdu", "déclaré perdu");

    private final String libelle;
    private final String mention;

    EtatTitreRemplace(String libelle, String mention) { this.libelle = libelle; this.mention = mention; }

    public String getLibelle() { return libelle; }

    /** Texte utilisé dans la mention de remplacement imprimée sur le titre. */
    public String getMention() { return mention; }
}
