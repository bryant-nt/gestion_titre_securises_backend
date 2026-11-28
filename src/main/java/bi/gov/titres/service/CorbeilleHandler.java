package bi.gov.titres.service;

/** Implémenté par chaque service dont les éléments peuvent aller à la corbeille. */
public interface CorbeilleHandler {

    /** Code de l'entité géré : TITRE, UTILISATEUR, DOCUMENT, MODELE_TEXTE */
    String entite();

    void restaurer(Long entiteId);

    void purger(Long entiteId);
}
