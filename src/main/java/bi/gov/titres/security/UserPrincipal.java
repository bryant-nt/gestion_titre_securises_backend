package bi.gov.titres.security;

import bi.gov.titres.entity.Permission;
import bi.gov.titres.entity.Utilisateur;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Utilisateur authentifié : autorités = ROLE_xxx + codes de permission. */
@Getter
public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String username;
    private final String password;
    private final String nomComplet;
    private final String role;
    private final boolean actif;
    private final boolean verrouille;
    private final boolean doitChangerMdp;
    private final Set<String> permissions;
    private final String sessionId;

    public UserPrincipal(Utilisateur u, String sessionId) {
        this.id = u.getId();
        this.username = u.getUsername();
        this.password = u.getPasswordHash();
        this.nomComplet = u.getNomComplet();
        this.role = u.getRole().getCode();
        this.actif = u.isActif() && !u.isSupprime();
        this.verrouille = u.estVerrouille();
        this.doitChangerMdp = u.isDoitChangerMdp();
        this.permissions = u.getRole().getPermissions().stream().map(Permission::getCode).collect(Collectors.toSet());
        this.sessionId = sessionId;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> list = new ArrayList<>();
        list.add(new SimpleGrantedAuthority("ROLE_" + role));
        permissions.forEach(p -> list.add(new SimpleGrantedAuthority(p)));
        return list;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !verrouille;
    }

    @Override
    public boolean isEnabled() {
        return actif;
    }
}
