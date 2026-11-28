package bi.gov.titres.dto.admin;

import jakarta.validation.constraints.NotBlank;

public record ProvinceRequest(@NotBlank String code, @NotBlank String nom) {
}
