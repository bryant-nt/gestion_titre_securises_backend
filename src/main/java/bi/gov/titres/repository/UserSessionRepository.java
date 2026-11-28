package bi.gov.titres.repository;

import bi.gov.titres.entity.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface UserSessionRepository extends JpaRepository<UserSession, String> {

    @Query("select s from UserSession s join fetch s.utilisateur where s.revoque = false and s.expireLe > :now order by s.derniereActivite desc")
    List<UserSession> findActives(@Param("now") LocalDateTime now);

    @Query("select s from UserSession s where s.utilisateur.id = :uid and s.revoque = false")
    List<UserSession> findActivesByUtilisateur(@Param("uid") Long utilisateurId);

    @Query("select s from UserSession s join fetch s.utilisateur where s.revoque = false and (s.expireLe < :now or s.derniereActivite < :limiteInactivite)")
    List<UserSession> findExpirees(@Param("now") LocalDateTime now, @Param("limiteInactivite") LocalDateTime limiteInactivite);
}
