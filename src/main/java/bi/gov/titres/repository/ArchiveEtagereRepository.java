package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveEtagere;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ArchiveEtagereRepository extends JpaRepository<ArchiveEtagere, Long> {

    @Query("select e from ArchiveEtagere e join fetch e.magasin m join fetch m.bloc order by m.bloc.code, m.code, e.code")
    List<ArchiveEtagere> toutes();

    boolean existsByMagasinIdAndCodeIgnoreCaseAndIdNot(Long magasinId, String code, Long id);

    long countByMagasinId(Long magasinId);
}
