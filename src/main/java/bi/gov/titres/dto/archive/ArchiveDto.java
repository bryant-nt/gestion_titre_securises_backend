package bi.gov.titres.dto.archive;

import bi.gov.titres.dto.titre.DocumentResponse;
import bi.gov.titres.dto.titre.TitreResponse;
import bi.gov.titres.entity.enums.TypeElementArchive;
import bi.gov.titres.entity.enums.VocationMagasin;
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
    //  Emplacements physiques : bloc > magasin > étagère > niveau > classeur
    // =====================================================================
    public record BlocRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 120) String libelle,
                              @Size(max = 200) String localisation, @Size(max = 500) String description, Boolean actif) {
    }

    public record MagasinRequest(@NotNull Long blocId, @NotBlank @Size(max = 20) String code, @Size(max = 120) String libelle,
                                 VocationMagasin vocation, @Size(max = 500) String description, Boolean actif) {
    }

    public record EtagereRequest(@NotNull Long magasinId, @NotBlank @Size(max = 20) String code, @Size(max = 120) String libelle,
                                 @Min(1) @Max(20) int nombreNiveaux, @Size(max = 500) String description, Boolean actif) {
    }

    public record ClasseurRequest(@NotNull Long etagereId, @NotBlank @Size(max = 60) String code, @Min(1) @Max(20) int niveau,
                                  @Min(1) @Max(200) int rang, @Min(1) @Max(5000) int capacite, @Size(max = 120) String libelle,
                                  Long divisionId, Boolean actif) {
    }

    /** Crée d'un coup les classeurs d'une étagère : niveaux × classeurs par niveau. */
    public record GenererClasseursRequest(@Min(1) @Max(50) int classeursParNiveau, @Min(1) @Max(5000) int capacite) {
    }

    public record DivisionRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 120) String libelle,
                                  @Size(max = 500) String description, Boolean actif) {
    }

    public record DivisionResponse(Long id, String code, String libelle, String description, boolean actif, long nombreFiches) {
    }

    /** nombreDossiers = tout ce qui est rangé dans le classeur (dossiers, duplicatas, fiches). */
    public record ClasseurNoeud(Long id, String code, int niveau, int rang, int capacite, String libelle, Long divisionId,
                                String divisionCode, boolean actif, long nombreDossiers) {
    }

    public record EtagereNoeud(Long id, String code, String libelle, int nombreNiveaux, String description, boolean actif,
                               long nombreDossiers, long capacite, List<ClasseurNoeud> classeurs) {
    }

    public record MagasinNoeud(Long id, String code, String libelle, String vocation, String vocationLibelle, String description,
                               boolean actif, long nombreDossiers, long capacite, List<EtagereNoeud> etageres) {
    }

    public record BlocNoeud(Long id, String code, String libelle, String localisation, String description, boolean actif,
                            long nombreDossiers, long capacite, List<MagasinNoeud> magasins) {
    }

    /** Où se trouve physiquement un dossier, un duplicata ou une fiche. */
    public record Emplacement(Long blocId, String blocCode, String blocLibelle, String blocLocalisation,
                              Long magasinId, String magasinCode, String magasinLibelle,
                              Long etagereId, String etagereCode, String etagereLibelle, int nombreNiveaux,
                              int niveau, Long classeurId, String classeurCode, String classeurLibelle, int rang, String texte) {
    }

    /** Une ligne du contenu d'un classeur, dans l'ordre de rangement. */
    public record ContenuClasseur(int ordre, String nature, String natureLibelle, Long dossierId, Long elementId, String cote,
                                  String proprietaire, String numeroCadastral, String volume, String folio, String division,
                                  String statut) {
    }

    // =====================================================================
    //  Duplicatas et fiches rangés à part
    // =====================================================================
    /** Résumé affiché sous chaque dossier dans le répertoire. */
    public record ElementResume(Long id, String type, String typeLibelle, String statut, String emplacement, Long classeurId,
                                String division) {
    }

    public record ElementResponse(Long id, String type, String typeLibelle, String vocation, String regleTri, String statut,
                                  String statutLibelle, Long divisionId, String divisionCode, String divisionLibelle,
                                  Emplacement emplacement, String emplacementCourt, LocalDateTime classeLe, String classePar,
                                  String observations, Long pieceId) {
    }

    /** Ligne de la liste des duplicatas / fiches (répertoire filtré par type). */
    public record ElementItem(Long id, String type, String typeLibelle, String statut, String statutLibelle, Long dossierId,
                              String cote, String proprietaire, String numeroCadastral, String volume, String folio,
                              String numeroDossierTitre, String division, String emplacement, Long classeurId) {
    }

    public record ElementClassementRequest(@NotNull Long classeurId, Long divisionId, @Size(max = 500) String motif) {
    }

    public record ElementAjoutRequest(@NotNull TypeElementArchive type) {
    }

    // =====================================================================
    //  Dossiers
    // =====================================================================
    public record DossierItem(Long id, String cote, String intitule, String proprietaire, String numeroCadastral,
                              String communeNom, String localite, String volume, String folio, String numeroDossierTitre,
                              Long titreId, String statut, String statutLibelle, String emplacement, Long classeurId,
                              long nombrePieces, LocalDateTime creeLe, String emprunteur, LocalDate retourPrevu, boolean enRetard,
                              /** Duplicata et fiches rangés à part, avec leur emplacement. */
                              List<ElementResume> elements) {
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
                                List<DocumentResponse> documentsNonArchives,
                                /** Duplicata et fiches rangés à part. */
                                List<ElementResponse> elements) {
    }

    /** Versement : documentIds vide ou absent = tout le dossier. */
    public record VersementRequest(@NotNull Long titreId, List<Long> documentIds) {
    }

    public record AjoutPiecesRequest(@NotNull List<Long> documentIds) {
    }

    public record ClassementRequest(@NotNull Long classeurId, @Size(max = 500) String motif) {
    }

    public record SortieRequest(@NotBlank @Size(max = 150) String emprunteur, @Size(max = 150) String service,
                                @NotBlank @Size(max = 500) String motif, LocalDate retourPrevu) {
    }

    public record RetourRequest(@Size(max = 500) String observations) {
    }

    public record ObservationsRequest(@Size(max = 1000) String observations) {
    }

    public record Statistiques(long dossiers, long enPlace, long nonClasses, long sortis, long enRetard, long pieces,
                               long blocs, long magasins, long etageres, long classeurs, long capacite,
                               /** Duplicatas et fiches encore à ranger, par type. */
                               java.util.Map<String, Long> elementsNonClasses) {
    }
}
