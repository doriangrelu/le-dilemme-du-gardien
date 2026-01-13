package fr.grelu.security.mon_service.configuration.filter;

import fr.grelu.security.mon_service.configuration.principal.GatewayAuthentication;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationConverter;

import java.util.Collections;
import java.util.List;

public class GatewayAuthenticationConverter implements AuthenticationConverter {

    @Override
    public @Nullable Authentication convert(final HttpServletRequest request) {
        final String signature = request.getHeader("x-user-signature");
        final String userId = request.getHeader("x-user-id");
        final List<String> rawAuthorities = Collections.list(request.getHeaders("x-user-authorities"));

        if (signature == null || userId == null) {
            return null;
        }

        final var authorities = rawAuthorities.stream().map(SimpleGrantedAuthority::new).toList();

        return new GatewayAuthentication(userId, signature, authorities);
    }

}
