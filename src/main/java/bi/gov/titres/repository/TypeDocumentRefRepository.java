package bi.gov.titres.repository;

import bi.gov.titres.entity.TypeDocumentRef;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TypeDocumentRefRepository extends JpaRepository<TypeDocumentRef, Long> {

    List<TypeDocumentRef> findAllByOrderByOrdreAscLibelleAsc();

    Optional<TypeDocumentRef> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
