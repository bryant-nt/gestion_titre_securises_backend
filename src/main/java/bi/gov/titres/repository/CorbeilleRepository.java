package bi.gov.titres.repository;

import bi.gov.titres.entity.Corbeille;
import bi.gov.titres.entity.enums.StatutCorbeille;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CorbeilleRepository extends JpaRepository<Corbeille, Long> {

    @Query("""
            select c from Corbeille c
            where (:statut is null or c.statut = :statut)
            and (:entite is null or c.entite = :entite)
            and (:q is null or lower(c.reference) like lower(concat('%', :q, '%'))
                 or lower(c.libelle) like lower(concat('%', :q, '%'))
                 or lower(c.motif) like lower(concat('%', :q, '%')))
            """)
    Page<Corbeille> rechercher(@Param("statut") StatutCorbeille statut, @Param("entite") String entite,
                               @Param("q") String q, Pageable pageable);

    long countByStatut(StatutCorbeille statut);
}
