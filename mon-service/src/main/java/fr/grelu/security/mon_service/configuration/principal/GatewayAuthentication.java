package fr.grelu.security.mon_service.configuration.principal;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

import java.io.Serial;
import java.util.Collection;
import java.util.Comparator;
import java.util.Objects;

public class GatewayAuthentication extends AbstractAuthenticationToken {

    @Serial
    private static final long serialVersionUID = -2046971439748001133L;
    private final String userId;
    private final String credentials; // Le JWT

    public GatewayAuthentication(final String userId, final String jwt, final Collection<? extends GrantedAuthority> authorities) {
        super(authorities);
        this.userId = userId;
        this.credentials = jwt;
    }

    public Collection<String> getSortedAuthorities() {
        return this.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(Objects::nonNull)
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    public String jwt() {
        return this.credentials;
    }

    @Override
    public Object getCredentials() {
        return this.jwt();
    }

    @Override
    public Object getPrincipal() {
        return this.userId;
    }

}
