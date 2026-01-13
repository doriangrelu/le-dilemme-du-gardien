package fr.grelu.security.api_gateway.introspector;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.core.OAuth2TokenIntrospectionClaimAccessor;
import org.springframework.security.oauth2.server.resource.introspection.OAuth2IntrospectionAuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.SpringOpaqueTokenIntrospector;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Stream;

@Configuration
public class KeycloakTokenIntrospector {

    private static final String CLIENT_ROLES_CLAIM = "%s.roles";
    private static final String ROLES_PATH = "roles";
    private static final String REALM_ACCESS_CLAIM_NAME = "realm_access";
    private static final String RESOURCE_ACCESS_CLAIM_NAME = "resource_access";

    private final SpringOpaqueTokenIntrospector delegate;
    private final String client;

    public KeycloakTokenIntrospector(final SpringOpaqueTokenIntrospector delegate, final @Value("${spring.security.oauth2.resource server.opaque token.client-id}") String client) {
        this.delegate = delegate;
        this.client = client;
    }

    @PostConstruct
    public void start() {
        this.delegate.setAuthenticationConverter(this.converter());
    }

    private Converter<OAuth2TokenIntrospectionClaimAccessor, ? extends OAuth2AuthenticatedPrincipal> converter() {
        return source -> {
            final Collection<GrantedAuthority> authorities = this.decode(source);
            final Map<String, Object> claims = source.getClaims();

            return new OAuth2IntrospectionAuthenticatedPrincipal(claims, authorities);
        };
    }

    private Collection<GrantedAuthority> decode(final OAuth2TokenIntrospectionClaimAccessor principal) {
        return Stream.of(
                        ClaimResolver.resolveRoles(CLIENT_ROLES_CLAIM.formatted(this.client), principal.getClaim(RESOURCE_ACCESS_CLAIM_NAME)),
                        ClaimResolver.resolveRoles(ROLES_PATH, principal.getClaim(REALM_ACCESS_CLAIM_NAME)),
                        ClaimResolver.resolveScopes(principal.getScopes())
                )
                .flatMap(Collection::stream)
                .map(GrantedAuthority.class::cast)
                .toList();
    }

}
