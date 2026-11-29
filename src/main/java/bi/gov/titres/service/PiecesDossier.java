package bi.gov.titres.service;

import bi.gov.titres.entity.TitreFoncier;
import bi.gov.titres.entity.enums.EtatTitreRemplace;
import bi.gov.titres.entity.enums.NatureTitre;
import bi.gov.titres.entity.enums.TypeDocument;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Pièces à scanner selon la nature du dossier.
 * <ul>
 *   <li>Remplacement d'un titre existant : l'ancien titre (ou la déclaration de perte s'il est perdu) ;</li>
 *   <li>Première délivrance : le PV d'arpentage et de bornage et l'acte d'origine (attestation ou contrat).</li>
 * </ul>
 * La pièce d'identité du titulaire est recommandée dans les deux cas.
 * (La même règle est reprise dans l'interface : frontend/src/app/core/utils/pieces.ts)
 */
public final class PiecesDossier {

    private PiecesDossier() {
    }

    /** Une pièce attendue ; elle est fournie si au moins un document de l'un des types est présent. */
    public record Piece(String libelle, List<TypeDocument> types, boolean obligatoire) {
        public boolean fournie(Collection<String> presents) {
            return types.stream().anyMatch(t -> presents.contains(t.name()));
        }
    }

    public static List<Piece> attendues(TitreFoncier t) {
        List<Piece> l = new ArrayList<>();
        if (t.getNature() == NatureTitre.REMPLACEMENT) {
            if (t.getRemplaceEtat() == EtatTitreRemplace.PERDU) {
                l.add(new Piece("Déclaration de perte de l'ancien titre", List.of(TypeDocument.DECLARATION_PERTE), true));
            } else {
                l.add(new Piece("Ancien titre foncier (scan)", List.of(TypeDocument.ANCIEN_TITRE), true));
            }
        } else {
            l.add(new Piece("PV d'arpentage et de bornage", List.of(TypeDocument.PV_BORNAGE), true));
            l.add(new Piece("Acte d'origine (attestation ou contrat)", List.of(TypeDocument.ATTESTATION, TypeDocument.CONTRAT), true));
        }
        l.add(new Piece("Pièce d'identité du titulaire", List.of(TypeDocument.PIECE_IDENTITE), false));
        return l;
    }

    /** Libellés des pièces obligatoires qui manquent. */
    public static List<String> manquantes(TitreFoncier t, Collection<String> presents) {
        return attendues(t).stream().filter(p -> p.obligatoire() && !p.fournie(presents)).map(Piece::libelle).toList();
    }
}