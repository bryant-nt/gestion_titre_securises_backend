package bi.gov.titres.repository;

import bi.gov.titres.entity.enums.TypeTitre;

import bi.gov.titres.entity.Impression;
import bi.gov.titres.entity.enums.TypeImpression;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ImpressionRepository extends JpaRepository<Impression, Long> {

    List<Impression> findByTitreIdOrderByImprimeLeDesc(Long titreId);

    @Query("select i from Impression i join fetch i.titre where i.codeVerification = :code")
    Optional<Impression> findByCodeVerification(@Param("code") String code);

    @Modifying
    @Query("update Impression i set i.valide = false where i.titre.id = :titreId and i.exemplaire = :exemplaire and i.valide = true")
    int invaliderPrecedentes(@Param("titreId") Long titreId, @Param("exemplaire") TypeTitre exemplaire);

    long countByTitreIdAndExemplaire(Long titreId, TypeTitre exemplaire);

    @Query("""
            select i from Impression i join fetch i.titre t
            where (:type is null or i.typeImpression = :type)
            and (:q is null or lower(i.numeroSerie) like lower(concat('%', :q, '%'))
                 or lower(t.numeroDossier) like lower(concat('%', :q, '%'))
                 or lower(i.imprimePar) like lower(concat('%', :q, '%')))
            and (:debut is null or i.imprimeLe >= :debut)
            and (:fin is null or i.imprimeLe <= :fin)
            """)
    Page<Impression> rechercher(@Param("type") TypeImpression type, @Param("q") String q,
                                @Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin, Pageable pageable);

    long countByTypeImpression(TypeImpression type);

    @Query("select i.imprimeLe from Impression i where i.imprimeLe >= :depuis")
    List<LocalDateTime> datesImpressionDepuis(@Param("depuis") LocalDateTime depuis);

    @Query("select max(i.id) from Impression i")
    Long maxId();
}
