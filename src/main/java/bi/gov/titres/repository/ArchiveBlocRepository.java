package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveBloc;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArchiveBlocRepository extends JpaRepository<ArchiveBloc, Long> {

    List<ArchiveBloc> findAllByOrderByCodeAsc();

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
