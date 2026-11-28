package bi.gov.titres.repository;

import bi.gov.titres.entity.JournalAudit;
import bi.gov.titres.entity.enums.ActionAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface JournalAuditRepository extends JpaRepository<JournalAudit, Long> {

    @Query("""
            select a from JournalAudit a
            where (:username is null or lower(a.username) like lower(concat('%', :username, '%')))
            and (:action is null or a.action = :action)
            and (:entite is null or a.entite = :entite)
            and (:reference is null or lower(a.reference) like lower(concat('%', :reference, '%')))
            and (:debut is null or a.dateAction >= :debut)
            and (:fin is null or a.dateAction <= :fin)
            """)
    Page<JournalAudit> rechercher(@Param("username") String username, @Param("action") ActionAudit action,
                                  @Param("entite") String entite, @Param("reference") String reference,
                                  @Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin, Pageable pageable);

    List<JournalAudit> findByEntiteAndEntiteIdOrderByDateActionDesc(String entite, Long entiteId);

    /** Activité par utilisateur : [username, action, nombre] */
    @Query("""
            select a.username, a.action, count(a) from JournalAudit a
            where (:debut is null or a.dateAction >= :debut) and (:fin is null or a.dateAction <= :fin)
            group by a.username, a.action
            """)
    List<Object[]> activiteParUtilisateur(@Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin);

    List<JournalAudit> findTop10ByOrderByDateActionDesc();
}
