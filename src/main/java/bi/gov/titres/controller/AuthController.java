package bi.gov.titres.controller;

import bi.gov.titres.common.dto.MessageResponse;
import bi.gov.titres.dto.auth.AuthResponse;
import bi.gov.titres.dto.auth.ChangerMotDePasseRequest;
import bi.gov.titres.dto.auth.LoginRequest;
import bi.gov.titres.dto.auth.ProfilResponse;
import bi.gov.titres.dto.auth.RefreshRequest;
import bi.gov.titres.service.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Authentification")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        return authService.login(req, http);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest req, HttpServletRequest http) {
        return authService.rafraichir(req.refreshToken(), http);
    }

    @PostMapping("/logout")
    public MessageResponse logout(HttpServletRequest http) {
        authService.logout(http);
        return MessageResponse.of("Déconnexion effectuée");
    }

    @GetMapping("/moi")
    public ProfilResponse moi() {
        return authService.moi();
    }

    @PostMapping("/changer-mot-de-passe")
    public MessageResponse changerMotDePasse(@Valid @RequestBody ChangerMotDePasseRequest req) {
        authService.changerMotDePasse(req);
        return MessageResponse.of("Mot de passe modifié avec succès");
    }
}
