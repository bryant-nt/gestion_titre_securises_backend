package bi.gov.titres.service;

import bi.gov.titres.dto.archive.ArchiveDto.*;
import bi.gov.titres.entity.ArchiveBoite;
import bi.gov.titres.entity.ArchiveDepot;
import bi.gov.titres.entity.ArchiveEtagere;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.ArchiveBoiteRepository;
import bi.gov.titres.repository.ArchiveDepotRepository;
import bi.gov.titres.repository.ArchiveDossierRepository;
import bi.gov.titres.repository.ArchiveEtagereRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Configuration des emplacements physiques de l'archive : dépôts (salles), étagères (rayonnages)
 * découpées en niveaux, et boîtes posées sur chaque niveau.
 */
@Service
@RequiredArgsConstructor
public class ArchiveEmplacementService {

    public static final String ENTITE = "ARCHIVE_EMPLACEMENT";

    private final ArchiveDepotRepository depotRepository;
    private final ArchiveEtagereRepository etagereRepository;
    private final ArchiveBoiteRepository boiteRepository;
    private final ArchiveDossierRepository dossierRepository;
    private final AuditService auditService;

    /** Toute l'organisation physique avec le nombre de dossiers par boîte, étagère et dépôt. */
    @Transactional(readOnly = true)
    public List<DepotNoeud> arborescence() {
        Map<Long, Long> occupation = new HashMap<>();
        for (Object[] o : dossierRepository.occupation()) occupation.put((Long) o[0], (Long) o[1]);
        Map<Long, List<BoiteNoeud>> boitesParEtagere = new HashMap<>();
        for (ArchiveBoite b : boiteRepository.toutes()) {
            boitesParEtagere.computeIfAbsent(b.getEtagere().getId(), k -> new ArrayList<>())
                    .add(new BoiteNoeud(b.getId(), b.getCode(), b.getNiveau(), b.getRang(), b.getCapacite(), b.getLibelle(),
                            b.isActif(), occupation.getOrDefault(b.getId(), 0L)));
        }
        Map<Long, List<EtagereNoeud>> etageresParDepot = new HashMap<>();
        for (ArchiveEtagere e : etagereRepository.toutes()) {
            List<BoiteNoeud> boites = boitesParEtagere.getOrDefault(e.getId(), List.of());
            etageresParDepot.computeIfAbsent(e.getDepot().getId(), k -> new ArrayList<>())
                    .add(new EtagereNoeud(e.getId(), e.getCode(), e.getLibelle(), e.getNombreNiveaux(), e.getDescription(), e.isActif(),
                            boites.stream().mapToLong(BoiteNoeud::nombreDossiers).sum(),
                            boites.stream().mapToLong(BoiteNoeud::capacite).sum(), boites));
        }
        return depotRepository.findAllByOrderByCodeAsc().stream().map(d -> {
            List<EtagereNoeud> etageres = etageresParDepot.getOrDefault(d.getId(), List.of());
            return new DepotNoeud(d.getId(), d.getCode(), d.getLibelle(), d.getLocalisation(), d.getDescription(), d.isActif(),
                    etageres.stream().mapToLong(EtagereNoeud::nombreDossiers).sum(),
                    etageres.stream().mapToLong(EtagereNoeud::capacite).sum(), etageres);
        }).toList();
    }

    // ---------------------------------------------------------------- Dépôts
    @Transactional
    public void enregistrerDepot(Long id, DepotRequest r) {
        String code = code(r.code());
        if (depotRepository.existsByCodeIgnoreCaseAndIdNot(code, id == null ? -1L : id)) {
            throw new BusinessException("Le code de dépôt « " + code + " » existe déjà", HttpStatus.CONFLICT);
        }
        ArchiveDepot d = id == null ? new ArchiveDepot() : depot(id);
        d.setCode(code);
        d.setLibelle(r.libelle().trim());
        d.setLocalisation(vide(r.localisation()));
        d.setDescription(vide(r.description()));
        d.setActif(r.actif() == null || r.actif());
        depotRepository.save(d);
        auditService.log(id == null ? ActionAudit.CREATION : ActionAudit.MODIFICATION, ENTITE, d.getId(), code,
                (id == null ? "Dépôt d'archives créé : " : "Dépôt d'archives modifié : ") + code + " – " + d.getLibelle());
    }

    @Transactional
    public void supprimerDepot(Long id) {
        ArchiveDepot d = depot(id);
        if (etagereRepository.countByDepotId(id) > 0) {
            throw new BusinessException("Ce dépôt contient des étagères : supprimez-les ou déplacez-les d'abord", HttpStatus.CONFLICT);
        }
        depotRepository.delete(d);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, id, d.getCode(), "Dépôt d'archives supprimé : " + d.getCode());
    }

    // ---------------------------------------------------------------- Étagères
    @Transactional
    public void enregistrerEtagere(Long id, EtagereRequest r) {
        ArchiveDepot depot = depot(r.depotId());
        String code = code(r.code());
        if (etagereRepository.existsByDepotIdAndCodeIgnoreCaseAndIdNot(depot.getId(), code, id == null ? -1L : id)) {
            throw new BusinessException("Le code d'étagère « " + code + " » existe déjà dans ce dépôt", HttpStatus.CONFLICT);
        }
        ArchiveEtagere e = id == null ? new ArchiveEtagere() : etagere(id);
        if (id != null) {
            int niveauMax = boiteRepository.parEtagere(id).stream().mapToInt(ArchiveBoite::getNiveau).max().orElse(0);
            if (r.nombreNiveaux() < niveauMax) {
                throw new BusinessException("Des boîtes sont posées jusqu'au niveau " + niveauMax + " : le nombre de niveaux ne peut pas être inférieur");
            }
        }
        e.setDepot(depot);
        e.setCode(code);
        e.setLibelle(vide(r.libelle()));
        e.setNombreNiveaux(r.nombreNiveaux());
        e.setDescription(vide(r.description()));
        e.setActif(r.actif() == null || r.actif());
        etagereRepository.save(e);
        auditService.log(id == null ? ActionAudit.CREATION : ActionAudit.MODIFICATION, ENTITE, e.getId(), code,
                (id == null ? "Étagère créée : " : "Étagère modifiée : ") + depot.getCode() + " › " + code
                        + " (" + e.getNombreNiveaux() + " niveaux)");
    }

    @Transactional
    public void supprimerEtagere(Long id) {
        ArchiveEtagere e = etagere(id);
        if (boiteRepository.countByEtagereId(id) > 0) {
            throw new BusinessException("Cette étagère contient des boîtes : supprimez-les d'abord", HttpStatus.CONFLICT);
        }
        etagereRepository.delete(e);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, id, e.getCode(), "Étagère supprimée : " + e.getCode());
    }

    /** Crée automatiquement les boîtes manquantes : pour chaque niveau, « boitesParNiveau » boîtes. */
    @Transactional
    public int genererBoites(Long etagereId, GenererBoitesRequest r) {
        ArchiveEtagere e = etagere(etagereId);
        int crees = 0;
        for (int niveau = 1; niveau <= e.getNombreNiveaux(); niveau++) {
            for (int rang = 1; rang <= r.boitesParNiveau(); rang++) {
                String code = String.format("%s-%s-N%d-B%02d", e.getDepot().getCode(), e.getCode(), niveau, rang);
                if (boiteRepository.existsByCodeIgnoreCaseAndIdNot(code, -1L)) continue;
                ArchiveBoite b = new ArchiveBoite();
                b.setEtagere(e);
                b.setCode(code);
                b.setNiveau(niveau);
                b.setRang(rang);
                b.setCapacite(r.capacite());
                boiteRepository.save(b);
                crees++;
            }
        }
        auditService.log(ActionAudit.CREATION, ENTITE, e.getId(), e.getCode(),
                crees + " boîte(s) générée(s) sur l'étagère " + e.getDepot().getCode() + " › " + e.getCode());
        return crees;
    }

    // ---------------------------------------------------------------- Boîtes
    @Transactional
    public void enregistrerBoite(Long id, BoiteRequest r) {
        ArchiveEtagere e = etagere(r.etagereId());
        String code = code(r.code());
        if (boiteRepository.existsByCodeIgnoreCaseAndIdNot(code, id == null ? -1L : id)) {
            throw new BusinessException("Le code de boîte « " + code + " » existe déjà", HttpStatus.CONFLICT);
        }
        if (r.niveau() > e.getNombreNiveaux()) {
            throw new BusinessException("L'étagère " + e.getCode() + " n'a que " + e.getNombreNiveaux() + " niveaux");
        }
        ArchiveBoite b = id == null ? new ArchiveBoite() : boite(id);
        if (id != null) {
            long occupes = dossierRepository.countByBoiteIdAndSupprimeFalse(id);
            if (r.capacite() < occupes) throw new BusinessException("La boîte contient déjà " + occupes + " dossiers");
        }
        b.setEtagere(e);
        b.setCode(code);
        b.setNiveau(r.niveau());
        b.setRang(r.rang());
        b.setCapacite(r.capacite());
        b.setLibelle(vide(r.libelle()));
        b.setActif(r.actif() == null || r.actif());
        boiteRepository.save(b);
        auditService.log(id == null ? ActionAudit.CREATION : ActionAudit.MODIFICATION, ENTITE, b.getId(), code,
                (id == null ? "Boîte créée : " : "Boîte modifiée : ") + code);
    }

    @Transactional
    public void supprimerBoite(Long id) {
        ArchiveBoite b = boite(id);
        if (dossierRepository.countByBoiteIdAndSupprimeFalse(id) > 0) {
            throw new BusinessException("Cette boîte contient des dossiers : déplacez-les d'abord", HttpStatus.CONFLICT);
        }
        boiteRepository.delete(b);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, id, b.getCode(), "Boîte supprimée : " + b.getCode());
    }

    // ---------------------------------------------------------------- Outils
    public ArchiveDepot depot(Long id) {
        return depotRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Dépôt", id));
    }

    public ArchiveEtagere etagere(Long id) {
        return etagereRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Étagère", id));
    }

    public ArchiveBoite boite(Long id) {
        return boiteRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Boîte", id));
    }

    private static String code(String c) {
        return c.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "-");
    }

    private static String vide(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
