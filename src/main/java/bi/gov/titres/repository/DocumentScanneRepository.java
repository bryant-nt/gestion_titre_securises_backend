package bi.gov.titres.repository;

import bi.gov.titres.entity.DocumentScanne;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentScanneRepository extends JpaRepository<DocumentScanne, Long> {
    List<DocumentScanne> findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(Long titreId);

    long countBySupprimeFalse();

    long countByTypeDocument(String typeDocument);

    /** Nombre de documents par type : [code, nombre]. */
    @org.springframework.data.jpa.repository.Query("select d.typeDocument, count(d) from DocumentScanne d where d.supprime = false group by d.typeDocument")
    List<Object[]> compterParType();
}
