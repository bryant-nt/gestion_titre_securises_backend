package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveEtagere;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ArchiveEtagereRepository extends JpaRepository<ArchiveEtagere, Long> {

    @Query("select e from ArchiveEtagere e join fetch e.depot order by e.depot.code, e.code")
    List<ArchiveEtagere> toutes();

    List<ArchiveEtagere> findByDepotIdOrderByCodeAsc(Long depotId);

    boolean existsByDepotIdAndCodeIgnoreCaseAndIdNot(Long depotId, String code, Long id);

    long countByDepotId(Long depotId);
}
