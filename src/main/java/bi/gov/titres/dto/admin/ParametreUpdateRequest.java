package bi.gov.titres.dto.admin;

import jakarta.validation.constraints.NotBlank;

public record ParametreUpdateRequest(@NotBlank String cle, String valeur) {
}
