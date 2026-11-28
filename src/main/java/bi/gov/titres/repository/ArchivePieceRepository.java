package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchivePiece;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ArchivePieceRepository extends JpaRepository<ArchivePiece, Long> {

    @Query("select p from ArchivePiece p join fetch p.document d where p.dossier.id = :dossierId and p.retire = false "
            + "and d.supprime = false order by d.typeDocument, p.verseLe")
    List<ArchivePiece> actives(Long dossierId);

    Optional<ArchivePiece> findByDossierIdAndDocumentId(Long dossierId, Long documentId);

    @Query("select count(p) from ArchivePiece p where p.retire = false and p.document.supprime = false and p.dossier.supprime = false")
    long totalActives();

    @Query("select p.dossier.id, count(p) from ArchivePiece p where p.retire = false and p.document.supprime = false "
            + "and p.dossier.id in :ids group by p.dossier.id")
    List<Object[]> compter(List<Long> ids);
}
