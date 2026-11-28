package bi.gov.titres.service;

import bi.gov.titres.common.dto.PageResponse;
import bi.gov.titres.dto.archive.ArchiveDto.*;
import bi.gov.titres.dto.titre.DocumentResponse;
import bi.gov.titres.entity.*;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.StatutArchive;
import bi.gov.titres.entity.enums.TypeDocument;
import bi.gov.titres.entity.enums.TypeMouvementArchive;
import bi.gov.titres.entity.enums.TypeNotification;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.mapper.TitreMapper;
import bi.gov.titres.repository.*;
import bi.gov.titres.security.SecurityUtils;
import bi.gov.titres.util.Recherche;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Module Archives : dossiers d'archive des titres fonciers (« NOM Prénom / n° cadastral »),
 * pièces versées, emplacement physique (dépôt › étagère › niveau › boîte › position), sorties et retours.
 * <p>
 * Un dossier est créé automatiquement à la validation du titre et à l'impression (s'il n'existe pas encore),
 * ou manuellement par un versement où l'agent choisit les documents (ou tout le dossier).
 * Les fichiers restent dans documents-scannes/ : les pièces pointent vers eux (lien en base).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArchiveService implements CorbeilleHandler {

    public static final String ENTITE = "ARCHIVE_DOSSIER";

    private final ArchiveDossierRepository dossierRepository;
    private final ArchivePieceRepository pieceRepository;
    private final ArchiveMouvementRepository mouvementRepository;
    private final ArchiveBoiteRepository boiteRepository;
    private final DocumentScanneRepository documentRepository;
    private final TitreFoncierRepository titreRepository;
    private final DocumentService documentService;
    private final TitreMapper titreMapper;
    private final ObjectProvider<TitreService> titreService;
    private final AuditService auditService;
    private final CorbeilleService corbeilleService;
    private final NotificationService notificationService;
    private final CroquisImageStockage croquisImageStockage;

    // =====================================================================
    //  Recherche et consultation
    // =====================================================================
    @Transactional(readOnly = true)
    public PageResponse<DossierItem> rechercher(String q, StatutArchive statut, Long depotId, Long etagereId, Long boiteId,
                                                int page, int size) {
        String[] m = Recherche.motifs(q);
        Page<ArchiveDossier> p = dossierRepository.rechercher(m[0], m[1], m[2], m[3], m[4], m[5], statut, depotId, etagereId, boiteId,
                PageRequest.of(page, Math.min(size, 200), Sort.by("intitule").ascending().and(Sort.by("cote"))));
        Map<Long, Long> pieces = compterPieces(p.getContent());
        return PageResponse.of(p, d -> item(d, pieces.getOrDefault(d.getId(), 0L)));
    }

    @Transactional(readOnly = true)
    public List<DossierItem> dossiersBoite(Long boiteId) {
        List<ArchiveDossier> l = dossierRepository.parBoite(boiteId);
        Map<Long, Long> pieces = compterPieces(l);
        return l.stream().map(d -> item(d, pieces.getOrDefault(d.getId(), 0L))).toList();
    }

    @Transactional(readOnly = true)
    public Statistiques statistiques(long depots, long etageres, long boites, long capacite) {
        return new Statistiques(dossierRepository.countBySupprimeFalse(),
                dossierRepository.countByStatutAndSupprimeFalse(StatutArchive.EN_PLACE),
                dossierRepository.countByStatutAndSupprimeFalse(StatutArchive.NON_CLASSE),
                dossierRepository.countByStatutAndSupprimeFalse(StatutArchive.SORTI),
                dossierRepository.enRetard(), pieceRepository.totalActives(), depots, etageres, boites, capacite);
    }

    @Transactional(readOnly = true)
    public DossierDetail detail(Long id) {
        return detail(dossier(id));
    }

    @Transactional(readOnly = true)
    public Optional<DossierItem> parTitre(Long titreId) {
        return dossierRepository.findByTitreIdAndSupprimeFalse(titreId)
                .map(d -> item(d, compterPieces(List.of(d)).getOrDefault(d.getId(), 0L)));
    }

    // =====================================================================
    //  Versement (manuel ou automatique)
    // =====================================================================

    /** Versement manuel : l'agent choisit les documents à archiver (liste vide = tout le dossier). */
    @Transactional
    public DossierDetail verser(Long titreId, List<Long> documentIds) {
        TitreFoncier t = titreRepository.findById(titreId).filter(x -> !x.isSupprime())
                .orElseThrow(() -> new ResourceNotFoundException("Titre", titreId));
        ArchiveDossier d = dossierPour(t, "versement manuel");
        List<DocumentScanne> docs = documentRepository.findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(titreId);
        if (documentIds != null && !documentIds.isEmpty()) {
            Set<Long> choix = new HashSet<>(documentIds);
            docs = docs.stream().filter(x -> choix.contains(x.getId())).toList();
        }
        int n = ajouter(d, docs, true);
        if (n > 0) {
            mouvement(d, TypeMouvementArchive.VERSEMENT, n + " document(s) versé(s) : " + noms(docs, d), null, null);
        }
        return detail(d);
    }

    /**
     * Appelé à la validation du titre et à chaque impression : crée le dossier s'il n'existe pas
     * et y verse les documents scannés qui n'y sont pas encore (« tout le dossier »).
     * Un document retiré volontairement de l'archive n'est pas reversé.
     */
    @Transactional
    public void versementAutomatique(TitreFoncier t, String declencheur) {
        try {
            boolean nouveau = dossierRepository.findByTitreIdAndSupprimeFalse(t.getId()).isEmpty();
            ArchiveDossier d = dossierPour(t, declencheur);
            List<DocumentScanne> docs = documentRepository.findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(t.getId());
            int n = ajouter(d, docs, false);
            if (n > 0) {
                mouvement(d, TypeMouvementArchive.VERSEMENT, "Versement automatique (" + declencheur + ") : " + n + " document(s)", null, null);
            }
            if (nouveau) {
                notificationService.notifierPermission("ARCHIVE_CLASSER", "Nouveau dossier à classer",
                        "Le dossier « " + d.getIntitule() + " » (" + d.getCote() + ") a été créé dans l'archive ; il attend son classement.",
                        TypeNotification.ACTION, "/archives/dossiers/" + d.getId());
            }
        } catch (RuntimeException e) {
            // L'archivage ne doit jamais bloquer la validation ou l'impression du titre
            log.error("Versement automatique à l'archive impossible pour le titre {} : {}", t.getNumeroDossier(), e.getMessage());
        }
    }

    /** Archive un document produit par le logiciel (ex. PDF du duplicata imprimé). */
    @Transactional
    public void archiverDocument(TitreFoncier t, DocumentScanne doc, String description) {
        try {
            ArchiveDossier d = dossierPour(t, "impression");
            if (ajouter(d, List.of(doc), true) > 0) {
                mouvement(d, TypeMouvementArchive.VERSEMENT, description, null, null);
            }
        } catch (RuntimeException e) {
            log.error("Archivage du document {} impossible : {}", doc.getNomOriginal(), e.getMessage());
        }
    }

    @Transactional
    public DossierDetail ajouterPieces(Long dossierId, List<Long> documentIds) {
        ArchiveDossier d = dossier(dossierId);
        Set<Long> choix = new HashSet<>(documentIds);
        List<DocumentScanne> docs = documentRepository.findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(d.getTitre().getId())
                .stream().filter(x -> choix.contains(x.getId())).toList();
        if (docs.isEmpty()) throw new BusinessException("Choisissez au moins un document du titre");
        int n = ajouter(d, docs, true);
        mouvement(d, TypeMouvementArchive.VERSEMENT, n + " document(s) versé(s) : " + noms(docs, d), null, null);
        return detail(d);
    }

    /** Nouveau scan ajouté directement depuis l'archive : il rejoint aussi les documents du titre. */
    @Transactional
    public DossierDetail televerserPiece(Long dossierId, TypeDocument type, MultipartFile fichier) {
        ArchiveDossier d = dossier(dossierId);
        DocumentResponse r = documentService.televerser(d.getTitre().getId(), type, fichier);
        DocumentScanne doc = documentService.charger(r.id());
        ajouter(d, List.of(doc), true);
        mouvement(d, TypeMouvementArchive.VERSEMENT, "Document scanné ajouté depuis l'archive : « " + doc.getNomOriginal() + " »", null, null);
        return detail(d);
    }

    @Transactional
    public DossierDetail retirerPiece(Long pieceId, String motif) {
        ArchivePiece p = pieceRepository.findById(pieceId).filter(x -> !x.isRetire())
                .orElseThrow(() -> new ResourceNotFoundException("Pièce d'archive", pieceId));
        ArchiveDossier d = p.getDossier();
        p.setRetire(true);
        p.setRetireLe(LocalDateTime.now());
        p.setRetirePar(SecurityUtils.username());
        p.setMotifRetrait(motif);
        mouvement(d, TypeMouvementArchive.RETRAIT_PIECE, "Document « " + p.getDocument().getNomOriginal()
                + " » retiré du dossier d'archive. Motif : " + motif, null, null);
        return detail(d);
    }

    /** Le fichier d'une pièce (page PNG ou original) — contrôlé par les permissions de l'archive. */
    @Transactional(readOnly = true)
    public DocumentScanne documentDePiece(Long pieceId) {
        ArchivePiece p = pieceRepository.findById(pieceId).filter(x -> !x.isRetire() && !x.getDocument().isSupprime())
                .orElseThrow(() -> new ResourceNotFoundException("Pièce d'archive", pieceId));
        return p.getDocument();
    }

    /** Image du croquis du titre, affichée avec l'indexation dans le dossier d'archive. */
    @Transactional(readOnly = true)
    public byte[] croquis(Long dossierId) {
        byte[] b = croquisImageStockage.lire(dossier(dossierId).getTitre().getCroquisImage());
        if (b == null) throw new ResourceNotFoundException("Image du croquis", dossierId);
        return b;
    }

    // =====================================================================
    //  Emplacement physique, sorties et retours
    // =====================================================================
    @Transactional
    public DossierDetail classer(Long dossierId, Long boiteId, Integer position, String motif) {
        ArchiveDossier d = dossier(dossierId);
        ArchiveBoite b = boiteRepository.findById(boiteId).orElseThrow(() -> new ResourceNotFoundException("Boîte", boiteId));
        if (!b.isActif()) throw new BusinessException("La boîte " + b.getCode() + " est désactivée");
        boolean memeBoite = d.getBoite() != null && d.getBoite().getId().equals(b.getId());
        long occupes = dossierRepository.countByBoiteIdAndSupprimeFalse(b.getId());
        if (!memeBoite && occupes >= b.getCapacite()) {
            throw new BusinessException("La boîte " + b.getCode() + " est pleine (" + b.getCapacite() + " dossiers)", HttpStatus.CONFLICT);
        }
        String avant = d.getBoite() == null ? null : texteEmplacement(d);
        d.setBoite(b);
        d.setPosition(position != null ? position : (memeBoite && d.getPosition() != null ? d.getPosition()
                : dossierRepository.dernierePosition(b.getId()) + 1));
        if (d.getStatut() == StatutArchive.NON_CLASSE) d.setStatut(StatutArchive.EN_PLACE);
        majRecherche(d);
        String apres = texteEmplacement(d);
        mouvement(d, avant == null ? TypeMouvementArchive.CLASSEMENT : TypeMouvementArchive.DEPLACEMENT,
                (avant == null ? "Dossier classé : " : "Dossier déplacé : ") + apres
                        + (motif == null || motif.isBlank() ? "" : ". Motif : " + motif), avant, apres);
        return detail(d);
    }

    /** Range le dossier dans la première boîte active qui a de la place (dépôt, étagère, niveau, rang). */
    @Transactional
    public DossierDetail classerAutomatiquement(Long dossierId) {
        Map<Long, Long> occupation = new HashMap<>();
        for (Object[] o : dossierRepository.occupation()) occupation.put((Long) o[0], (Long) o[1]);
        ArchiveBoite libre = boiteRepository.toutes().stream()
                .filter(b -> b.isActif() && b.getEtagere().isActif() && b.getEtagere().getDepot().isActif())
                .filter(b -> occupation.getOrDefault(b.getId(), 0L) < b.getCapacite())
                .findFirst()
                .orElseThrow(() -> new BusinessException("Aucune boîte n'a de place libre : ajoutez des boîtes dans « Emplacements »"));
        return classer(dossierId, libre.getId(), null, "classement automatique");
    }

    @Transactional
    public DossierDetail sortie(Long dossierId, SortieRequest r) {
        ArchiveDossier d = dossier(dossierId);
        if (d.getStatut() == StatutArchive.SORTI) throw new BusinessException("Ce dossier est déjà sorti (chez " + d.getEmprunteur() + ")");
        if (d.getBoite() == null) throw new BusinessException("Classez d'abord le dossier dans une boîte");
        d.setStatut(StatutArchive.SORTI);
        d.setEmprunteur(r.emprunteur().trim());
        d.setServiceEmprunteur(r.service() == null ? null : r.service().trim());
        d.setMotifSortie(r.motif().trim());
        d.setDateSortie(LocalDateTime.now());
        d.setRetourPrevu(r.retourPrevu());
        majRecherche(d);
        mouvement(d, TypeMouvementArchive.SORTIE, "Sorti pour " + d.getEmprunteur()
                + (d.getServiceEmprunteur() == null ? "" : " (" + d.getServiceEmprunteur() + ")") + ". Motif : " + d.getMotifSortie()
                + (r.retourPrevu() == null ? "" : ". Retour prévu le " + r.retourPrevu()), texteEmplacement(d), null);
        return detail(d);
    }

    @Transactional
    public DossierDetail retour(Long dossierId, String observations) {
        ArchiveDossier d = dossier(dossierId);
        if (d.getStatut() != StatutArchive.SORTI) throw new BusinessException("Ce dossier n'est pas sorti");
        String qui = d.getEmprunteur();
        d.setStatut(d.getBoite() == null ? StatutArchive.NON_CLASSE : StatutArchive.EN_PLACE);
        d.setEmprunteur(null);
        d.setServiceEmprunteur(null);
        d.setMotifSortie(null);
        d.setDateSortie(null);
        d.setRetourPrevu(null);
        majRecherche(d);
        mouvement(d, TypeMouvementArchive.RETOUR, "Retour du dossier (était chez " + qui + "), remis à sa place : " + texteEmplacement(d)
                + (observations == null || observations.isBlank() ? "" : ". Observations : " + observations), null, texteEmplacement(d));
        return detail(d);
    }

    @Transactional
    public DossierDetail observations(Long dossierId, String observations) {
        ArchiveDossier d = dossier(dossierId);
        d.setObservations(observations == null || observations.isBlank() ? null : observations.trim());
        mouvement(d, TypeMouvementArchive.MODIFICATION, "Observations mises à jour", null, null);
        return detail(d);
    }

    /** Met à jour l'intitulé et les informations de recherche quand le titre est corrigé. */
    @Transactional
    public void synchroniser(TitreFoncier t) {
        dossierRepository.findByTitreIdAndSupprimeFalse(t.getId()).ifPresent(d -> {
            remplir(d, t);
            majRecherche(d);
        });
    }

    // =====================================================================
    //  Corbeille
    // =====================================================================
    @Transactional
    public void supprimer(Long id, String motif) {
        ArchiveDossier d = dossier(id);
        if (d.getStatut() == StatutArchive.SORTI) throw new BusinessException("Le dossier est sorti : enregistrez d'abord son retour");
        d.marquerSupprime(SecurityUtils.username(), motif);
        corbeilleService.envoyer(ENTITE, d.getId(), d.getCote(), "Dossier d'archive " + d.getIntitule(),
                Map.of("cote", d.getCote(), "intitule", d.getIntitule(), "emplacement", texteEmplacement(d)), motif);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, id, d.getCote(), "Dossier d'archive envoyé à la corbeille. Motif : " + motif);
    }

    @Override
    public String entite() {
        return ENTITE;
    }

    @Override
    @Transactional
    public void restaurer(Long entiteId) {
        ArchiveDossier d = dossierRepository.findById(entiteId).orElseThrow(() -> new ResourceNotFoundException("Dossier d'archive", entiteId));
        if (dossierRepository.findByTitreIdAndSupprimeFalse(d.getTitre().getId()).isPresent()) {
            throw new BusinessException("Un autre dossier d'archive existe déjà pour ce titre");
        }
        d.restaurer();
        mouvement(d, TypeMouvementArchive.MODIFICATION, "Dossier restauré depuis la corbeille", null, null);
    }

    @Override
    @Transactional
    public void purger(Long entiteId) {
        dossierRepository.findById(entiteId).ifPresent(d -> {
            pieceRepository.deleteAll(pieceRepository.actives(d.getId()));
            mouvementRepository.deleteAll(mouvementRepository.findByDossierIdOrderByEffectueLeDesc(d.getId()));
            dossierRepository.delete(d);
        });
    }

    // =====================================================================
    //  Outils internes
    // =====================================================================
    public ArchiveDossier dossier(Long id) {
        return dossierRepository.findById(id).filter(d -> !d.isSupprime())
                .orElseThrow(() -> new ResourceNotFoundException("Dossier d'archive", id));
    }

    /** Dossier du titre ; il est créé s'il n'existe pas (cote ARC-AAAA-NNNNNN). */
    private ArchiveDossier dossierPour(TitreFoncier t, String declencheur) {
        Optional<ArchiveDossier> existant = dossierRepository.findByTitreIdAndSupprimeFalse(t.getId());
        if (existant.isPresent()) {
            ArchiveDossier d = existant.get();
            remplir(d, t);
            majRecherche(d);
            return d;
        }
        if (dossierRepository.findByTitreId(t.getId()).isPresent()) {
            throw new BusinessException("Le dossier d'archive de ce titre est dans la corbeille : restaurez-le d'abord");
        }
        ArchiveDossier d = new ArchiveDossier();
        Long max = dossierRepository.maxId();
        d.setCote(String.format("ARC-%d-%06d", Year.now().getValue(), (max == null ? 0 : max) + 1));
        d.setTitre(t);
        d.setStatut(StatutArchive.NON_CLASSE);
        remplir(d, t);
        majRecherche(d);
        dossierRepository.save(d);
        mouvement(d, TypeMouvementArchive.CREATION, "Dossier créé dans l'archive (" + declencheur + ") pour le titre " + t.getNumeroDossier(), null, null);
        auditService.log(ActionAudit.CREATION, ENTITE, d.getId(), d.getCote(),
                "Dossier d'archive " + d.getCote() + " « " + d.getIntitule() + " » créé (" + declencheur + ")");
        return d;
    }

    /** Copie du titre les informations d'identification du dossier. */
    private void remplir(ArchiveDossier d, TitreFoncier t) {
        List<Proprietaire> props = t.getProprietaires().stream().sorted(Comparator.comparingInt(Proprietaire::getOrdre)).toList();
        String proprietaire = props.isEmpty() ? "Propriétaire non renseigné"
                : (nomComplet(props.get(0)) + (props.size() > 1 ? " et " + (props.size() - 1) + " autre(s)" : ""));
        String cadastral = t.getNumeroCadastral() == null || t.getNumeroCadastral().isBlank() ? null : t.getNumeroCadastral().trim();
        d.setProprietaire(couper(proprietaire, 255));
        d.setNumeroCadastral(cadastral);
        d.setIntitule(couper(proprietaire + " / " + (cadastral != null ? cadastral : "Vol. " + t.getVolume() + " folio " + t.getFolio()), 255));
        d.setCommuneNom(t.getCommune() == null ? null : t.getCommune().getNom());
        d.setLocalite(t.getLocalite());
        d.setVolume(t.getVolume());
        d.setFolio(t.getFolio());
        d.setNumeroDossierTitre(t.getNumeroDossier());
    }

    /** Texte de recherche : noms de tous les propriétaires, n° cadastral, cote, Vol./folio, lieu, emplacement... */
    private void majRecherche(ArchiveDossier d) {
        TitreFoncier t = d.getTitre();
        String noms = t.getProprietaires().stream().map(p -> nomComplet(p) + " " + (p.getPrenom() == null ? "" : p.getPrenom() + " " + p.getNom()))
                .collect(Collectors.joining(" "));
        String cad = d.getNumeroCadastral();
        d.setTexteRecherche(Recherche.texte(d.getCote(), d.getIntitule(), noms, cad, cad == null ? null : cad.replaceAll("[^A-Za-z0-9]", ""),
                "vol " + d.getVolume() + " folio " + d.getFolio(), d.getVolume() + "/" + d.getFolio(),
                d.getCommuneNom(), d.getLocalite(), d.getNumeroDossierTitre(),
                t.getRemplaceVolume() == null ? null : "ancien vol " + t.getRemplaceVolume() + " folio " + t.getRemplaceFolio(),
                d.getBoite() == null ? "non classe" : d.getBoite().getCode() + " " + d.getBoite().getEtagere().getCode() + " "
                        + d.getBoite().getEtagere().getDepot().getCode(),
                d.getEmprunteur(), d.getStatut().getLibelle()));
    }

    private int ajouter(ArchiveDossier d, List<DocumentScanne> docs, boolean reverserRetires) {
        int n = 0;
        for (DocumentScanne doc : docs) {
            Optional<ArchivePiece> existante = pieceRepository.findByDossierIdAndDocumentId(d.getId(), doc.getId());
            if (existante.isPresent()) {
                ArchivePiece p = existante.get();
                if (p.isRetire() && reverserRetires) {
                    p.setRetire(false);
                    p.setRetireLe(null);
                    p.setRetirePar(null);
                    p.setMotifRetrait(null);
                    p.setVerseLe(LocalDateTime.now());
                    p.setVersePar(SecurityUtils.username());
                    n++;
                }
                continue;
            }
            ArchivePiece p = new ArchivePiece();
            p.setDossier(d);
            p.setDocument(doc);
            p.setVersePar(SecurityUtils.username());
            p.setVerseLe(LocalDateTime.now());
            pieceRepository.save(p);
            n++;
        }
        return n;
    }

    private void mouvement(ArchiveDossier d, TypeMouvementArchive type, String description, String avant, String apres) {
        ArchiveMouvement m = new ArchiveMouvement();
        m.setDossier(d);
        m.setType(type);
        m.setDescription(couper(description, 1000));
        m.setEmplacementAvant(couper(avant, 255));
        m.setEmplacementApres(couper(apres, 255));
        m.setEffectuePar(SecurityUtils.username());
        m.setEffectueLe(LocalDateTime.now());
        mouvementRepository.save(m);
        if (type != TypeMouvementArchive.CREATION) {
            auditService.log(ActionAudit.MODIFICATION, ENTITE, d.getId(), d.getCote(), type.getLibelle() + " – " + m.getDescription());
        }
    }

    private DossierDetail detail(ArchiveDossier d) {
        List<ArchivePiece> pieces = pieceRepository.actives(d.getId());
        Set<Long> archives = pieces.stream().map(p -> p.getDocument().getId()).collect(Collectors.toSet());
        List<DocumentResponse> nonArchives = documentRepository.findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(d.getTitre().getId())
                .stream().filter(x -> !archives.contains(x.getId())).map(documentService::toResponse).toList();
        TitreFoncier t = d.getTitre();
        return new DossierDetail(item(d, pieces.size()), emplacement(d), d.getServiceEmprunteur(), d.getMotifSortie(), d.getDateSortie(),
                d.getObservations(), d.getCreePar(),
                pieces.stream().map(this::piece).toList(),
                mouvementRepository.findByDossierIdOrderByEffectueLeDesc(d.getId()).stream().map(ArchiveService::mouvement).toList(),
                titreMapper.toResponse(t, titreService.getObject().actions(t)),
                nonArchives);
    }

    private DossierItem item(ArchiveDossier d, long nombrePieces) {
        boolean retard = d.getStatut() == StatutArchive.SORTI && d.getRetourPrevu() != null && d.getRetourPrevu().isBefore(LocalDate.now());
        return new DossierItem(d.getId(), d.getCote(), d.getIntitule(), d.getProprietaire(), d.getNumeroCadastral(), d.getCommuneNom(),
                d.getLocalite(), d.getVolume(), d.getFolio(), d.getNumeroDossierTitre(), d.getTitre().getId(), d.getStatut().name(),
                d.getStatut().getLibelle(), emplacementCourt(d), d.getBoite() == null ? null : d.getBoite().getId(), nombrePieces,
                d.getCreeLe(), d.getEmprunteur(), d.getRetourPrevu(), retard);
    }

    private PieceResponse piece(ArchivePiece p) {
        DocumentScanne doc = p.getDocument();
        int pages;
        try {
            pages = documentService.nombrePages(doc);
        } catch (RuntimeException e) {
            pages = 1;
        }
        return new PieceResponse(p.getId(), doc.getId(), doc.getTypeDocument().name(), doc.getNomOriginal(), doc.getContentType(),
                doc.getTaille(), pages, doc.getNomStockage(), doc.getChecksumSha256(), doc.getCreeLe(), doc.getCreePar(),
                p.getVerseLe(), p.getVersePar());
    }

    private static MouvementResponse mouvement(ArchiveMouvement m) {
        return new MouvementResponse(m.getId(), m.getType().name(), m.getType().getLibelle(), m.getDescription(),
                m.getEmplacementAvant(), m.getEmplacementApres(), m.getEffectuePar(), m.getEffectueLe());
    }

    private static Emplacement emplacement(ArchiveDossier d) {
        ArchiveBoite b = d.getBoite();
        if (b == null) return null;
        ArchiveEtagere e = b.getEtagere();
        ArchiveDepot dep = e.getDepot();
        return new Emplacement(dep.getId(), dep.getCode(), dep.getLibelle(), dep.getLocalisation(), e.getId(), e.getCode(),
                e.getLibelle(), e.getNombreNiveaux(), b.getNiveau(), b.getId(), b.getCode(), b.getRang(), d.getPosition(),
                texteEmplacement(d));
    }

    /** « Dépôt A (Bâtiment principal) › Étagère E03 › Niveau 2 › Boîte A-E03-N2-B04 › position 12 » */
    static String texteEmplacement(ArchiveDossier d) {
        ArchiveBoite b = d.getBoite();
        if (b == null) return "Non classé";
        ArchiveEtagere e = b.getEtagere();
        ArchiveDepot dep = e.getDepot();
        return "Dépôt " + dep.getCode() + (dep.getLocalisation() == null ? "" : " (" + dep.getLocalisation() + ")")
                + " › Étagère " + e.getCode() + " › Niveau " + b.getNiveau() + " › Boîte " + b.getCode()
                + (d.getPosition() == null ? "" : " › position " + d.getPosition());
    }

    private static String emplacementCourt(ArchiveDossier d) {
        ArchiveBoite b = d.getBoite();
        if (b == null) return null;
        return b.getEtagere().getDepot().getCode() + " › " + b.getEtagere().getCode() + " › N" + b.getNiveau() + " › " + b.getCode()
                + (d.getPosition() == null ? "" : " #" + d.getPosition());
    }

    private Map<Long, Long> compterPieces(List<ArchiveDossier> dossiers) {
        Map<Long, Long> r = new HashMap<>();
        if (dossiers.isEmpty()) return r;
        for (Object[] o : pieceRepository.compter(dossiers.stream().map(ArchiveDossier::getId).toList())) r.put((Long) o[0], (Long) o[1]);
        return r;
    }

    private static String noms(List<DocumentScanne> docs, ArchiveDossier d) {
        String s = docs.stream().map(DocumentScanne::getNomOriginal).collect(Collectors.joining(", "));
        return couper(s, 600);
    }

    private static String nomComplet(Proprietaire p) {
        return ((p.getNom() == null ? "" : p.getNom().toUpperCase(Locale.ROOT)) + " " + (p.getPrenom() == null ? "" : p.getPrenom())).trim();
    }

    private static String couper(String s, int max) {
        return s == null ? null : (s.length() > max ? s.substring(0, max) : s);
    }
}
