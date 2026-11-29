package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveDivision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArchiveDivisionRepository extends JpaRepository<ArchiveDivision, Long> {

    List<ArchiveDivision> findAllByOrderByCodeAsc();

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
