package bi.gov.titres.repository;

import bi.gov.titres.entity.ModeleTexte;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ModeleTexteRepository extends JpaRepository<ModeleTexte, Long> {
    Optional<ModeleTexte> findByCodeAndSupprimeFalse(String code);

    List<ModeleTexte> findBySupprimeFalseOrderByCategorieAscIdAsc();

    List<ModeleTexte> findByCategorieAndSupprimeFalseAndActifTrueOrderByIdAsc(String categorie);

    boolean existsByCode(String code);
}
