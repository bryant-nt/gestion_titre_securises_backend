package bi.gov.titres.exception;

import java.time.LocalDateTime;
import java.util.Map;

public record ApiError(int status, String erreur, String message, String chemin,
                       Map<String, String> champs, LocalDateTime horodatage) {
}
