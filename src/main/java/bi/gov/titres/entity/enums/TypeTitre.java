package bi.gov.titres.entity.enums;

/**
 * Exemplaire du titre, imprimé séparément :
 * l'ORIGINAL sur papier sécurisé (remis au titulaire), le DUPLICATA sur papier simple (archives de la Conservation).
 */
public enum TypeTitre {
    ORIGINAL("ORIGINAL", "exemplaire remis au titulaire"),
    DUPLICATA("DUPLICATA", "exemplaire conservé aux archives de la Conservation");

    private final String mention;
    private final String destination;

    TypeTitre(String mention, String destination) { this.mention = mention; this.destination = destination; }

    public String getMention() { return mention; }

    public String getDestination() { return destination; }

    public String getPapier() { return this == ORIGINAL ? "papier sécurisé" : "papier simple"; }
}
