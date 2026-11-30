package bi.gov.titres.repository;

import bi.gov.titres.entity.Zone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ZoneRepository extends JpaRepository<Zone, Long> {
    List<Zone> findAllByOrderByCommuneNomAscNomAsc();

    List<Zone> findByCommuneIdOrderByNomAsc(Long communeId);

    List<Zone> findByCommuneIdAndActifTrueOrderByNomAsc(Long communeId);

    boolean existsByCommuneIdAndNomIgnoreCase(Long communeId, String nom);

    boolean existsByCommuneIdAndNomIgnoreCaseAndIdNot(Long communeId, String nom, Long id);
}
