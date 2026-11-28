package bi.gov.titres.security;

import bi.gov.titres.entity.JournalConnexion;
import bi.gov.titres.entity.UserSession;
import bi.gov.titres.entity.Utilisateur;
import bi.gov.titres.entity.enums.TypeEvenementConnexion;
import bi.gov.titres.repository.JournalConnexionRepository;
import bi.gov.titres.repository.UserSessionRepository;
import bi.gov.titres.service.ParametreService;
import bi.gov.titres.util.RequestUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Vérifie le jeton JWT, puis la session associée en base :
 * révoquée, expirée ou inactive => 401. Le compte devant changer son mot de passe
 * n'accède qu'aux routes /api/auth/**.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserSessionRepository sessionRepository;
    private final JournalConnexionRepository journalConnexionRepository;
    private final ParametreService parametreService;
    private final TransactionTemplate transactionTemplate;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }
        String token = header.substring(7);
        try {
            Claims claims = jwtService.lire(token);
            String sid = claims.get("sid", String.class);
            UserPrincipal principal = transactionTemplate.execute(status -> verifierSession(sid, request));
            if (principal == null) {
                chain.doFilter(request, response);
                return;
            }
            if (principal.isDoitChangerMdp() && !request.getRequestURI().startsWith("/api/auth/")) {
                SecurityJson.ecrire(response, 403, "MOT_DE_PASSE_A_CHANGER", request.getRequestURI());
                return;
            }
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (ExpiredJwtException e) {
            request.setAttribute("auth_erreur", "JETON_EXPIRE");
        } catch (JwtException | IllegalArgumentException e) {
            request.setAttribute("auth_erreur", "Jeton invalide");
        }
        chain.doFilter(request, response);
    }

    private UserPrincipal verifierSession(String sid, HttpServletRequest request) {
        if (sid == null) return null;
        Optional<UserSession> opt = sessionRepository.findById(sid);
        if (opt.isEmpty()) {
            request.setAttribute("auth_erreur", "Session inconnue");
            return null;
        }
        UserSession session = opt.get();
        LocalDateTime now = LocalDateTime.now();
        if (session.isRevoque()) {
            request.setAttribute("auth_erreur", "SESSION_REVOQUEE");
            return null;
        }
        int inactivite = parametreService.getInt("SESSION_INACTIVITE_MIN", 30);
        if (session.getExpireLe().isBefore(now) || session.getDerniereActivite().plusMinutes(inactivite).isBefore(now)) {
            session.revoquer("Expiration / inactivité");
            journaliser(session, TypeEvenementConnexion.EXPIRATION, "Session expirée par inactivité", request);
            request.setAttribute("auth_erreur", "SESSION_EXPIREE");
            return null;
        }
        Utilisateur u = session.getUtilisateur();
        if (!u.isActif() || u.isSupprime()) {
            session.revoquer("Compte désactivé");
            request.setAttribute("auth_erreur", "Compte désactivé");
            return null;
        }
        // Mise à jour de l'activité au plus une fois par minute
        if (session.getDerniereActivite().plusMinutes(1).isBefore(now)) {
            session.setDerniereActivite(now);
        }
        UserPrincipal principal = new UserPrincipal(u, sid);
        principal.getPermissions().size(); // force le chargement dans la transaction
        return principal;
    }

    private void journaliser(UserSession s, TypeEvenementConnexion type, String motif, HttpServletRequest request) {
        JournalConnexion j = new JournalConnexion();
        j.setUtilisateurId(s.getUtilisateur().getId());
        j.setUsername(s.getUtilisateur().getUsername());
        j.setTypeEvenement(type);
        j.setSucces(true);
        j.setMotif(motif);
        j.setSessionId(s.getId());
        j.setAdresseIp(RequestUtils.ip(request));
        j.setUserAgent(RequestUtils.userAgent(request));
        journalConnexionRepository.save(j);
    }
}
