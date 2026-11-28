package bi.gov.titres.repository;

import bi.gov.titres.entity.JournalConnexion;
import bi.gov.titres.entity.enums.TypeEvenementConnexion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface JournalConnexionRepository extends JpaRepository<JournalConnexion, Long> {

    @Query("""
            select j from JournalConnexion j
            where (:username is null or lower(j.username) like lower(concat('%', :username, '%')))
            and (:type is null or j.typeEvenement = :type)
            and (:debut is null or j.dateEvenement >= :debut)
            and (:fin is null or j.dateEvenement <= :fin)
            """)
    Page<JournalConnexion> rechercher(@Param("username") String username, @Param("type") TypeEvenementConnexion type,
                                      @Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin, Pageable pageable);

    long countByTypeEvenementAndDateEvenementAfter(TypeEvenementConnexion type, LocalDateTime date);
}
