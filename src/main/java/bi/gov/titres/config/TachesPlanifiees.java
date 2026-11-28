package bi.gov.titres.config;

import bi.gov.titres.entity.JournalConnexion;
import bi.gov.titres.entity.UserSession;
import bi.gov.titres.entity.enums.TypeEvenementConnexion;
import bi.gov.titres.repository.JournalConnexionRepository;
import bi.gov.titres.repository.UserSessionRepository;
import bi.gov.titres.service.ParametreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Ferme automatiquement les sessions expirées ou inactives (toutes les 5 minutes). */
@Slf4j
@Component
@RequiredArgsConstructor
public class TachesPlanifiees {

    private final UserSessionRepository sessionRepository;
    private final JournalConnexionRepository journalRepository;
    private final ParametreService parametreService;

    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    @Transactional
    public void fermerSessionsExpirees() {
        LocalDateTime now = LocalDateTime.now();
        int inactivite = parametreService.getInt("SESSION_INACTIVITE_MIN", 30);
        List<UserSession> expirees = sessionRepository.findExpirees(now, now.minusMinutes(inactivite));
        for (UserSession s : expirees) {
            s.revoquer("Expiration automatique");
            JournalConnexion j = new JournalConnexion();
            j.setUtilisateurId(s.getUtilisateur().getId());
            j.setUsername(s.getUtilisateur().getUsername());
            j.setTypeEvenement(TypeEvenementConnexion.EXPIRATION);
            j.setSucces(true);
            j.setMotif("Session expirée (inactivité ou durée maximale)");
            j.setSessionId(s.getId());
            journalRepository.save(j);
        }
        if (!expirees.isEmpty()) log.info("{} session(s) expirée(s) fermée(s)", expirees.size());
    }
}
