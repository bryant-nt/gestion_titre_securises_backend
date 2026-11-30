package bi.gov.titres.dto.admin;

public record ZoneResponse(Long id, String code, String nom, boolean actif, Long communeId, String communeNom, String provinceNom) {
}
