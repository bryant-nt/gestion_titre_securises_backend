package bi.gov.titres.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<UserPrincipal> principal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal p) {
            return Optional.of(p);
        }
        return Optional.empty();
    }

    public static String username() {
        return principal().map(UserPrincipal::getUsername).orElse("system");
    }

    public static Long userId() {
        return principal().map(UserPrincipal::getId).orElse(null);
    }

    public static boolean aPermission(String code) {
        return principal().map(p -> p.getPermissions().contains(code)).orElse(false);
    }
}
