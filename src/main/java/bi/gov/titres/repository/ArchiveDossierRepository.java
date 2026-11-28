package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveDossier;
import bi.gov.titres.entity.enums.StatutArchive;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ArchiveDossierRepository extends JpaRepository<ArchiveDossier, Long> {

    /**
     * Recherche multi-critères : chaque mot saisi (t1..t6, déjà normalisé « %mot% ») doit apparaître
     * dans le texte de recherche (nom, prénom, n° cadastral, cote, Vol./folio, commune, localité, n° de dossier...).
     */
    @Query(value = """
            select d from ArchiveDossier d left join fetch d.boite b left join fetch b.etagere e left join fetch e.depot
            where d.supprime = false
            and (:t1 is null or d.texteRecherche like :t1) and (:t2 is null or d.texteRecherche like :t2)
            and (:t3 is null or d.texteRecherche like :t3) and (:t4 is null or d.texteRecherche like :t4)
            and (:t5 is null or d.texteRecherche like :t5) and (:t6 is null or d.texteRecherche like :t6)
            and (:statut is null or d.statut = :statut)
            and (:depotId is null or e.depot.id = :depotId)
            and (:etagereId is null or e.id = :etagereId)
            and (:boiteId is null or b.id = :boiteId)
            """, countQuery = """
            select count(d) from ArchiveDossier d left join d.boite b left join b.etagere e
            where d.supprime = false
            and (:t1 is null or d.texteRecherche like :t1) and (:t2 is null or d.texteRecherche like :t2)
            and (:t3 is null or d.texteRecherche like :t3) and (:t4 is null or d.texteRecherche like :t4)
            and (:t5 is null or d.texteRecherche like :t5) and (:t6 is null or d.texteRecherche like :t6)
            and (:statut is null or d.statut = :statut)
            and (:depotId is null or e.depot.id = :depotId)
            and (:etagereId is null or e.id = :etagereId)
            and (:boiteId is null or b.id = :boiteId)
            """)
    Page<ArchiveDossier> rechercher(@Param("t1") String t1, @Param("t2") String t2, @Param("t3") String t3,
                                   @Param("t4") String t4, @Param("t5") String t5, @Param("t6") String t6,
                                   @Param("statut") StatutArchive statut, @Param("depotId") Long depotId,
                                   @Param("etagereId") Long etagereId, @Param("boiteId") Long boiteId, Pageable pageable);


    Optional<ArchiveDossier> findByTitreIdAndSupprimeFalse(Long titreId);

    Optional<ArchiveDossier> findByTitreId(Long titreId);

    @Query("select max(d.id) from ArchiveDossier d")
    Long maxId();

    long countBySupprimeFalse();

    long countByStatutAndSupprimeFalse(StatutArchive statut);

    long countByBoiteIdAndSupprimeFalse(Long boiteId);

    @Query("select coalesce(max(d.position), 0) from ArchiveDossier d where d.boite.id = :boiteId and d.supprime = false")
    int dernierePosition(Long boiteId);

    /** Nombre de dossiers par boîte : [boiteId, nombre]. */
    @Query("select d.boite.id, count(d) from ArchiveDossier d where d.boite is not null and d.supprime = false group by d.boite.id")
    List<Object[]> occupation();

    @Query("select d from ArchiveDossier d where d.boite.id = :boiteId and d.supprime = false order by d.position")
    List<ArchiveDossier> parBoite(Long boiteId);

    @Query("select count(d) from ArchiveDossier d where d.statut = bi.gov.titres.entity.enums.StatutArchive.SORTI "
            + "and d.retourPrevu < CURRENT_DATE and d.supprime = false")
    long enRetard();
}
