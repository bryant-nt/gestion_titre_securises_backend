package bi.gov.titres.repository;

import bi.gov.titres.entity.DocumentScanne;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentScanneRepository extends JpaRepository<DocumentScanne, Long> {
    List<DocumentScanne> findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(Long titreId);

    long countBySupprimeFalse();
}
