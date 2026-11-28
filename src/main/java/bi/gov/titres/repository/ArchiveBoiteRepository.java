package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveBoite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ArchiveBoiteRepository extends JpaRepository<ArchiveBoite, Long> {

    @Query("select b from ArchiveBoite b join fetch b.etagere e join fetch e.depot order by e.depot.code, e.code, b.niveau, b.rang")
    List<ArchiveBoite> toutes();

    @Query("select b from ArchiveBoite b where b.etagere.id = :etagereId order by b.niveau, b.rang")
    List<ArchiveBoite> parEtagere(Long etagereId);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    long countByEtagereId(Long etagereId);
}
