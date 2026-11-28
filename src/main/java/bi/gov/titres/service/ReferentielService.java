package bi.gov.titres.service;

import bi.gov.titres.dto.admin.CommuneRequest;
import bi.gov.titres.dto.admin.CommuneResponse;
import bi.gov.titres.dto.admin.ProvinceRequest;
import bi.gov.titres.entity.Commune;
import bi.gov.titres.entity.Province;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.CommuneRepository;
import bi.gov.titres.repository.ProvinceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReferentielService {

    private final ProvinceRepository provinceRepository;
    private final CommuneRepository communeRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<Province> provinces() {
        return provinceRepository.findAllByOrderByNomAsc();
    }

    @Transactional(readOnly = true)
    public List<CommuneResponse> communes(boolean actifsSeulement) {
        return (actifsSeulement ? communeRepository.findByActifTrueOrderByNomAsc() : communeRepository.findAllByOrderByNomAsc())
                .stream().map(ReferentielService::toResponse).toList();
    }

    @Transactional
    public Province creerProvince(ProvinceRequest req) {
        String code = req.code().trim().toUpperCase();
        if (provinceRepository.existsByCode(code)) throw new BusinessException("Ce code de province existe déjà");
        Province p = new Province();
        p.setCode(code);
        p.setNom(req.nom().trim());
        provinceRepository.save(p);
        auditService.log(ActionAudit.CREATION, "PROVINCE", p.getId(), p.getCode(), "Création de la province " + p.getNom());
        return p;
    }

    @Transactional
    public Province modifierProvince(Long id, ProvinceRequest req) {
        Province p = provinceRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Province", id));
        p.setNom(req.nom().trim());
        auditService.log(ActionAudit.MODIFICATION, "PROVINCE", p.getId(), p.getCode(), "Modification de la province " + p.getNom());
        return p;
    }

    @Transactional
    public CommuneResponse creerCommune(CommuneRequest req) {
        String code = req.code().trim().toUpperCase();
        if (communeRepository.existsByCode(code)) throw new BusinessException("Ce code de commune existe déjà");
        Commune c = new Commune();
        c.setCode(code);
        appliquer(c, req);
        communeRepository.save(c);
        auditService.log(ActionAudit.CREATION, "COMMUNE", c.getId(), c.getCode(), "Création de la commune " + c.getNom());
        return toResponse(c);
    }

    @Transactional
    public CommuneResponse modifierCommune(Long id, CommuneRequest req) {
        Commune c = communeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Commune", id));
        appliquer(c, req);
        auditService.log(ActionAudit.MODIFICATION, "COMMUNE", c.getId(), c.getCode(), "Modification de la commune " + c.getNom());
        return toResponse(c);
    }

    private void appliquer(Commune c, CommuneRequest req) {
        c.setProvince(provinceRepository.findById(req.provinceId())
                .orElseThrow(() -> new ResourceNotFoundException("Province", req.provinceId())));
        c.setNom(req.nom().trim());
        c.setActif(req.actif() == null || req.actif());
    }

    private static CommuneResponse toResponse(Commune c) {
        return new CommuneResponse(c.getId(), c.getCode(), c.getNom(), c.isActif(), c.getProvince().getId(), c.getProvince().getNom());
    }
}
