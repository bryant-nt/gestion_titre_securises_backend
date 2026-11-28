package bi.gov.titres.controller;

import bi.gov.titres.common.dto.MessageResponse;
import bi.gov.titres.common.dto.MotifRequest;
import bi.gov.titres.common.dto.PageResponse;
import bi.gov.titres.dto.archive.ArchiveDto.*;
import bi.gov.titres.entity.DocumentScanne;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.StatutArchive;
import bi.gov.titres.entity.enums.TypeDocument;
import bi.gov.titres.service.ArchiveEmplacementService;
import bi.gov.titres.service.ArchiveService;
import bi.gov.titres.service.AuditService;
import bi.gov.titres.service.DocumentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** Module Archives : répertoire, dossiers, pièces, emplacements, sorties et retours. */
@Tag(name = "Archives")
@RestController
@RequestMapping("/api/archives")
@RequiredArgsConstructor
public class ArchiveController {

    private final ArchiveService archiveService;
    private final ArchiveEmplacementService emplacementService;
    private final DocumentService documentService;
    private final AuditService auditService;

    // ---------------------------------------------------------------- Répertoire et recherche
    @GetMapping("/dossiers")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public PageResponse<DossierItem> rechercher(@RequestParam(required = false) String q,
                                                @RequestParam(required = false) StatutArchive statut,
                                                @RequestParam(required = false) Long depotId,
                                                @RequestParam(required = false) Long etagereId,
                                                @RequestParam(required = false) Long boiteId,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "24") int size) {
        return archiveService.rechercher(q, statut, depotId, etagereId, boiteId, page, size);
    }

    @GetMapping("/statistiques")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public Statistiques statistiques() {
        List<DepotNoeud> a = emplacementService.arborescence();
        long etageres = a.stream().mapToLong(d -> d.etageres().size()).sum();
        long boites = a.stream().flatMap(d -> d.etageres().stream()).mapToLong(e -> e.boites().size()).sum();
        long capacite = a.stream().mapToLong(DepotNoeud::capacite).sum();
        return archiveService.statistiques(a.size(), etageres, boites, capacite);
    }

    @GetMapping("/dossiers/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public DossierDetail detail(@PathVariable Long id) {
        return archiveService.detail(id);
    }

    /** Dossier d'archive d'un titre (204 s'il n'est pas encore archivé). */
    @GetMapping("/titres/{titreId}")
    @PreAuthorize("hasAnyAuthority('ARCHIVE_VIEW','ARCHIVE_VERSER')")
    public ResponseEntity<DossierItem> parTitre(@PathVariable Long titreId) {
        return archiveService.parTitre(titreId).map(ResponseEntity::ok).orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/dossiers/{id}/croquis")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public ResponseEntity<byte[]> croquis(@PathVariable Long id) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(archiveService.croquis(id));
    }

    // ---------------------------------------------------------------- Versement et pièces
    @PostMapping("/verser")
    @PreAuthorize("hasAuthority('ARCHIVE_VERSER')")
    public DossierDetail verser(@Valid @RequestBody VersementRequest r) {
        return archiveService.verser(r.titreId(), r.documentIds());
    }

    @PostMapping("/dossiers/{id}/pieces")
    @PreAuthorize("hasAuthority('ARCHIVE_DOCUMENT_ADD')")
    public DossierDetail ajouterPieces(@PathVariable Long id, @Valid @RequestBody AjoutPiecesRequest r) {
        return archiveService.ajouterPieces(id, r.documentIds());
    }

    @PostMapping(value = "/dossiers/{id}/pieces/televerser", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('ARCHIVE_DOCUMENT_ADD')")
    public DossierDetail televerser(@PathVariable Long id, @RequestParam TypeDocument type, @RequestParam("fichier") MultipartFile fichier) {
        return archiveService.televerserPiece(id, type, fichier);
    }

    @DeleteMapping("/pieces/{pieceId}")
    @PreAuthorize("hasAuthority('ARCHIVE_DOCUMENT_REMOVE')")
    public DossierDetail retirerPiece(@PathVariable Long pieceId, @Valid @RequestBody MotifRequest r) {
        return archiveService.retirerPiece(pieceId, r.motif());
    }

    @GetMapping("/pieces/{pieceId}/pages/{n}")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public ResponseEntity<byte[]> page(@PathVariable Long pieceId, @PathVariable int n) {
        DocumentScanne d = archiveService.documentDePiece(pieceId);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.maxAge(10, TimeUnit.MINUTES).cachePrivate())
                .body(documentService.page(d, n));
    }

    @GetMapping("/pieces/{pieceId}/fichier")
    @PreAuthorize("hasAuthority('ARCHIVE_DOWNLOAD')")
    public ResponseEntity<byte[]> fichier(@PathVariable Long pieceId) {
        DocumentScanne d = archiveService.documentDePiece(pieceId);
        auditService.log(ActionAudit.APERCU, ArchiveService.ENTITE, pieceId, d.getNomOriginal(),
                "Téléchargement du document archivé « " + d.getNomOriginal() + " »");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(d.getContentType() == null ? "application/octet-stream" : d.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(d.getNomOriginal()).build().toString())
                .body(documentService.fichier(d));
    }

    // ---------------------------------------------------------------- Emplacement physique
    @PutMapping("/dossiers/{id}/classement")
    @PreAuthorize("hasAuthority('ARCHIVE_CLASSER')")
    public DossierDetail classer(@PathVariable Long id, @Valid @RequestBody ClassementRequest r) {
        return archiveService.classer(id, r.boiteId(), r.position(), r.motif());
    }

    @PostMapping("/dossiers/{id}/classement-automatique")
    @PreAuthorize("hasAuthority('ARCHIVE_CLASSER')")
    public DossierDetail classerAutomatiquement(@PathVariable Long id) {
        return archiveService.classerAutomatiquement(id);
    }

    @PostMapping("/dossiers/{id}/sortie")
    @PreAuthorize("hasAuthority('ARCHIVE_MOUVEMENT')")
    public DossierDetail sortie(@PathVariable Long id, @Valid @RequestBody SortieRequest r) {
        return archiveService.sortie(id, r);
    }

    @PostMapping("/dossiers/{id}/retour")
    @PreAuthorize("hasAuthority('ARCHIVE_MOUVEMENT')")
    public DossierDetail retour(@PathVariable Long id, @Valid @RequestBody RetourRequest r) {
        return archiveService.retour(id, r.observations());
    }

    @PutMapping("/dossiers/{id}/observations")
    @PreAuthorize("hasAuthority('ARCHIVE_UPDATE')")
    public DossierDetail observations(@PathVariable Long id, @Valid @RequestBody ObservationsRequest r) {
        return archiveService.observations(id, r.observations());
    }

    @DeleteMapping("/dossiers/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_DELETE')")
    public MessageResponse supprimer(@PathVariable Long id, @Valid @RequestBody MotifRequest r) {
        archiveService.supprimer(id, r.motif());
        return new MessageResponse("Dossier d'archive envoyé à la corbeille");
    }

    // ---------------------------------------------------------------- Configuration des emplacements
    @GetMapping("/emplacements")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public List<DepotNoeud> arborescence() {
        return emplacementService.arborescence();
    }

    @GetMapping("/boites/{id}/dossiers")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public List<DossierItem> dossiersBoite(@PathVariable Long id) {
        return archiveService.dossiersBoite(id);
    }

    @PostMapping("/depots")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse creerDepot(@Valid @RequestBody DepotRequest r) {
        emplacementService.enregistrerDepot(null, r);
        return new MessageResponse("Dépôt créé");
    }

    @PutMapping("/depots/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse modifierDepot(@PathVariable Long id, @Valid @RequestBody DepotRequest r) {
        emplacementService.enregistrerDepot(id, r);
        return new MessageResponse("Dépôt modifié");
    }

    @DeleteMapping("/depots/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse supprimerDepot(@PathVariable Long id) {
        emplacementService.supprimerDepot(id);
        return new MessageResponse("Dépôt supprimé");
    }

    @PostMapping("/etageres")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse creerEtagere(@Valid @RequestBody EtagereRequest r) {
        emplacementService.enregistrerEtagere(null, r);
        return new MessageResponse("Étagère créée");
    }

    @PutMapping("/etageres/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse modifierEtagere(@PathVariable Long id, @Valid @RequestBody EtagereRequest r) {
        emplacementService.enregistrerEtagere(id, r);
        return new MessageResponse("Étagère modifiée");
    }

    @DeleteMapping("/etageres/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse supprimerEtagere(@PathVariable Long id) {
        emplacementService.supprimerEtagere(id);
        return new MessageResponse("Étagère supprimée");
    }

    @PostMapping("/etageres/{id}/generer-boites")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse genererBoites(@PathVariable Long id, @Valid @RequestBody GenererBoitesRequest r) {
        int n = emplacementService.genererBoites(id, r);
        return new MessageResponse(n + " boîte(s) créée(s)");
    }

    @PostMapping("/boites")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse creerBoite(@Valid @RequestBody BoiteRequest r) {
        emplacementService.enregistrerBoite(null, r);
        return new MessageResponse("Boîte créée");
    }

    @PutMapping("/boites/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse modifierBoite(@PathVariable Long id, @Valid @RequestBody BoiteRequest r) {
        emplacementService.enregistrerBoite(id, r);
        return new MessageResponse("Boîte modifiée");
    }

    @DeleteMapping("/boites/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse supprimerBoite(@PathVariable Long id) {
        emplacementService.supprimerBoite(id);
        return new MessageResponse("Boîte supprimée");
    }
}
