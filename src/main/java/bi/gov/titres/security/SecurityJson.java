package bi.gov.titres.security;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

final class SecurityJson {

    private SecurityJson() {
    }

    static void ecrire(HttpServletResponse response, int status, String message, String chemin) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String json = "{\"status\":" + status + ",\"message\":\"" + echapper(message) + "\",\"chemin\":\""
                + echapper(chemin) + "\",\"horodatage\":\"" + LocalDateTime.now() + "\"}";
        response.getWriter().write(json);
    }

    private static String echapper(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
