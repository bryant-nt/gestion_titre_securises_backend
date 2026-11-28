package bi.gov.titres.dto.archive;

import bi.gov.titres.dto.titre.DocumentResponse;
import bi.gov.titres.dto.titre.TitreResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Objets échangés par l'API du module Archives. */
public final class ArchiveDto {

    private ArchiveDto() {
    }

    // =====================================================================
    //  Emplacements physiques : dépôt > étagère > niveau > boîte
    // =====================================================================
    public record DepotRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 120) String libelle,
                               @Size(max = 200) String localisation, @Size(max = 500) String description, Boolean actif) {
    }

    public record EtagereRequest(@NotNull Long depotId, @NotBlank @Size(max = 20) String code, @Size(max = 120) String libelle,
                                 @Min(1) @Max(20) int nombreNiveaux, @Size(max = 500) String description, Boolean actif) {
    }

    public record BoiteRequest(@NotNull Long etagereId, @NotBlank @Size(max = 40) String code, @Min(1) @Max(20) int niveau,
                               @Min(1) @Max(200) int rang, @Min(1) @Max(1000) int capacite, @Size(max = 120) String libelle,
                               Boolean actif) {
    }

    /** Crée d'un coup les boîtes d'une étagère : niveaux × boîtes par niveau. */
    public record GenererBoitesRequest(@Min(1) @Max(50) int boitesParNiveau, @Min(1) @Max(1000) int capacite) {
    }

    public record BoiteNoeud(Long id, String code, int niveau, int rang, int capacite, String libelle, boolean actif, long nombreDossiers) {
    }

    public record EtagereNoeud(Long id, String code, String libelle, int nombreNiveaux, String description, boolean actif,
                               long nombreDossiers, long capacite, List<BoiteNoeud> boites) {
    }

    public record DepotNoeud(Long id, String code, String libelle, String localisation, String description, boolean actif,
                             long nombreDossiers, long capacite, List<EtagereNoeud> etageres) {
    }

    /** Où se trouve physiquement le dossier. */
    public record Emplacement(Long depotId, String depotCode, String depotLibelle, String depotLocalisation,
                              Long etagereId, String etagereCode, String etagereLibelle, int nombreNiveaux,
                              int niveau, Long boiteId, String boiteCode, int rang, Integer position, String texte) {
    }

    // =====================================================================
    //  Dossiers
    // =====================================================================
    public record DossierItem(Long id, String cote, String intitule, String proprietaire, String numeroCadastral,
                              String communeNom, String localite, String volume, String folio, String numeroDossierTitre,
                              Long titreId, String statut, String statutLibelle, String emplacement, Long boiteId,
                              long nombrePieces, LocalDateTime creeLe, String emprunteur, LocalDate retourPrevu, boolean enRetard) {
    }

    public record PieceResponse(Long id, Long documentId, String typeDocument, String nomOriginal, String contentType,
                                Long taille, int pages, String lien, String checksumSha256, LocalDateTime scanneLe,
                                String scannePar, LocalDateTime verseLe, String versePar) {
    }

    public record MouvementResponse(Long id, String type, String typeLibelle, String description, String emplacementAvant,
                                    String emplacementApres, String effectuePar, LocalDateTime effectueLe) {
    }

    public record DossierDetail(DossierItem dossier, Emplacement emplacement, String serviceEmprunteur, String motifSortie,
                                LocalDateTime dateSortie, String observations, String creePar,
                                List<PieceResponse> pieces, List<MouvementResponse> mouvements,
                                /** Fiche d'indexation du titre, affichée en face des documents. */
                                TitreResponse titre,
                                /** Documents scannés du titre pas encore versés à l'archive. */
                                List<DocumentResponse> documentsNonArchives) {
    }

    /** Versement : documentIds vide ou absent = tout le dossier. */
    public record VersementRequest(@NotNull Long titreId, List<Long> documentIds) {
    }

    public record AjoutPiecesRequest(@NotNull List<Long> documentIds) {
    }

    public record ClassementRequest(@NotNull Long boiteId, @Min(1) Integer position, @Size(max = 500) String motif) {
    }

    public record SortieRequest(@NotBlank @Size(max = 150) String emprunteur, @Size(max = 150) String service,
                                @NotBlank @Size(max = 500) String motif, LocalDate retourPrevu) {
    }

    public record RetourRequest(@Size(max = 500) String observations) {
    }

    public record ObservationsRequest(@Size(max = 1000) String observations) {
    }

    public record Statistiques(long dossiers, long enPlace, long nonClasses, long sortis, long enRetard, long pieces,
                               long depots, long etageres, long boites, long capacite) {
    }
}
