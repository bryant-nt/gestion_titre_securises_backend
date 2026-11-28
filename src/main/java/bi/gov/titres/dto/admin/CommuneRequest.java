package bi.gov.titres.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CommuneRequest(@NotNull Long provinceId, @NotBlank String code, @NotBlank String nom, Boolean actif) {
}
