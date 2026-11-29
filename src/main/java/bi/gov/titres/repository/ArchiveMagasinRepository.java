package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveMagasin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ArchiveMagasinRepository extends JpaRepository<ArchiveMagasin, Long> {

    @Query("select m from ArchiveMagasin m join fetch m.bloc order by m.bloc.code, m.code")
    List<ArchiveMagasin> tous();

    boolean existsByBlocIdAndCodeIgnoreCaseAndIdNot(Long blocId, String code, Long id);

    long countByBlocId(Long blocId);
}
