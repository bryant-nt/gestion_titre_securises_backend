package bi.gov.titres.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** 401 JSON lorsque l'utilisateur n'est pas authentifié. */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex) throws IOException {
        Object motif = request.getAttribute("auth_erreur");
        SecurityJson.ecrire(response, 401, motif != null ? motif.toString() : "Authentification requise", request.getRequestURI());
    }
}
