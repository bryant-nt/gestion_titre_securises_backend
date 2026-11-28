package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveMouvement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArchiveMouvementRepository extends JpaRepository<ArchiveMouvement, Long> {

    List<ArchiveMouvement> findByDossierIdOrderByEffectueLeDesc(Long dossierId);
}
