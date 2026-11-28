package bi.gov.titres.dto.auth;

public record AuthResponse(String accessToken, String refreshToken, long expiresIn, ProfilResponse utilisateur) {
}
