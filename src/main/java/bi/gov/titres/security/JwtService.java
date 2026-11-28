package bi.gov.titres.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final long accessMinutes;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.access-token-minutes}") long accessMinutes) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.accessMinutes = accessMinutes;
    }

    public String genererAccessToken(Long userId, String username, String role, String sessionId) {
        Date maintenant = new Date();
        return Jwts.builder()
                .subject(username)
                .claim("uid", userId)
                .claim("role", role)
                .claim("sid", sessionId)
                .issuer("SITFS")
                .issuedAt(maintenant)
                .expiration(new Date(maintenant.getTime() + accessMinutes * 60_000))
                .signWith(key)
                .compact();
    }

    /** Lève une exception JwtException si le jeton est invalide ou expiré. */
    public Claims lire(String token) {
        return Jwts.parser().verifyWith(key).requireIssuer("SITFS").build().parseSignedClaims(token).getPayload();
    }

    public long getAccessSeconds() {
        return accessMinutes * 60;
    }
}
