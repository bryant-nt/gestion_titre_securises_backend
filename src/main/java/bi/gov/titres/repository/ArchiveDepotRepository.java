package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveDepot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArchiveDepotRepository extends JpaRepository<ArchiveDepot, Long> {

    List<ArchiveDepot> findAllByOrderByCodeAsc();

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
