package bi.gov.titres.repository;

import bi.gov.titres.entity.Proprietaire;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProprietaireRepository extends JpaRepository<Proprietaire, Long> {
}
