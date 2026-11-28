package bi.gov.titres.repository;

import bi.gov.titres.entity.Commune;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommuneRepository extends JpaRepository<Commune, Long> {
    List<Commune> findAllByOrderByNomAsc();

    List<Commune> findByActifTrueOrderByNomAsc();

    boolean existsByCode(String code);
}
