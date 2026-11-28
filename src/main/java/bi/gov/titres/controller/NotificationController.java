package bi.gov.titres.controller;

import bi.gov.titres.common.dto.MessageResponse;
import bi.gov.titres.common.dto.PageResponse;
import bi.gov.titres.dto.admin.NotificationResponse;
import bi.gov.titres.service.NotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Notifications")
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService service;

    @GetMapping
    public PageResponse<NotificationResponse> mesNotifications(@RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "15") int size) {
        return service.mesNotifications(page, size);
    }

    @GetMapping("/non-lues")
    public Map<String, Long> nonLues() {
        return Map.of("nombre", service.nonLues());
    }

    @PostMapping("/{id}/lue")
    public MessageResponse lue(@PathVariable Long id) {
        service.marquerLue(id);
        return MessageResponse.of("OK");
    }

    @PostMapping("/tout-lu")
    public MessageResponse toutLu() {
        service.toutMarquerLu();
        return MessageResponse.of("Toutes les notifications sont marquées comme lues");
    }
}
