package bi.gov.titres.repository;

import bi.gov.titres.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByDestinataireIdOrderByCreeLeDesc(Long destinataireId, Pageable pageable);

    long countByDestinataireIdAndLuFalse(Long destinataireId);

    @Modifying
    @Query("update Notification n set n.lu = true, n.luLe = :now where n.destinataire.id = :uid and n.lu = false")
    int marquerToutesLues(@Param("uid") Long uid, @Param("now") LocalDateTime now);
}
