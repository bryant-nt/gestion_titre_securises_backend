package bi.gov.titres.dto.admin;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, String titre, String message, String type, String lien,
                                   boolean lu, LocalDateTime creeLe) {
}
