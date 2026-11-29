package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveClasseur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ArchiveClasseurRepository extends JpaRepository<ArchiveClasseur, Long> {

    @Query("select c from ArchiveClasseur c join fetch c.etagere e join fetch e.magasin m join fetch m.bloc left join fetch c.division "
            + "order by m.bloc.code, m.code, e.code, c.niveau, c.rang")
    List<ArchiveClasseur> tous();

    @Query("select c from ArchiveClasseur c where c.etagere.id = :etagereId order by c.niveau, c.rang")
    List<ArchiveClasseur> parEtagere(Long etagereId);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    long countByEtagereId(Long etagereId);

    long countByDivisionId(Long divisionId);
}
