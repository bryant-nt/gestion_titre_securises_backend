package bi.gov.titres.entity.enums;

/**
 * Codes des types de documents utilisés par les règles du logiciel (pièces obligatoires, duplicata, fiches).
 * La liste complète, avec les libellés et les types ajoutés par les utilisateurs, est dans la table type_document
 * (Paramétrage › Types de documents) : ce fichier n'a pas besoin d'être modifié pour ajouter un type.
 */
public enum TypeDocument {
    ANCIEN_TITRE, DECLARATION_PERTE, PV_BORNAGE, ATTESTATION, CONTRAT, PIECE_IDENTITE, QUITTANCE, DUPLICATA_TITRE,
    FICHE_PARCELLAIRE, FICHE_PROPRIETE, FICHE_FACTURIER, AUTRE
}
