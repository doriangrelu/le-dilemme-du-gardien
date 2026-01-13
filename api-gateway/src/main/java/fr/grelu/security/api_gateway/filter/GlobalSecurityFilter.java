package fr.grelu.security.api_gateway.filter;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import fr.grelu.security.api_gateway.filter.servlet.CustomHeaderHttpServletRequestWrapper;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.bouncycastle.util.encoders.Hex;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthentication;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Principal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
public class GlobalSecurityFilter implements Filter {

    private final String applicationId;
    private final String issuer;
    private final JWSSigner signer;

    public GlobalSecurityFilter(final @Value("${spring.security.jwt.application-id}") String applicationId,
                                final @Value("${spring.security.jwt.issuer}") String issuer,
                                final JWSSigner signer) {
        this.applicationId = applicationId;
        this.issuer = issuer;
        this.signer = signer;
    }

    @Override
    public void doFilter(final ServletRequest servletRequest, final ServletResponse servletResponse, final FilterChain filterChain) throws IOException, ServletException {
        final HttpServletRequest httpRequest = (HttpServletRequest) servletRequest;
        final Principal principal = SecurityContextHolder.getContext().getAuthentication();

        if (principal instanceof final BearerTokenAuthentication bearerTokenAuthentication) {
            final String userIdentifier = bearerTokenAuthentication.getName();
            final Collection<String> authorities = extractAutorities(bearerTokenAuthentication);
            final String digest = digest(userIdentifier, authorities);
            final String jwt = this.generateJWT(digest);
            final HttpServletRequestWrapper wrappedRequest = CustomHeaderHttpServletRequestWrapper.from(httpRequest, userIdentifier, jwt, authorities);

            filterChain.doFilter(wrappedRequest, servletResponse);
        } else {
            filterChain.doFilter(servletRequest, servletResponse);
        }
    }

    private static @NonNull List<@Nullable String> extractAutorities(final BearerTokenAuthentication bearerTokenAuthentication) {
        return bearerTokenAuthentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(Objects::nonNull)
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    private String generateJWT(final String digest) {
        final var builder = new JWTClaimsSet.Builder();
        final Instant expiration = Instant.now().plus(1, ChronoUnit.MINUTES);
        final var claims = builder.subject(digest)
                .issuer(this.issuer)
                .jwtID(this.applicationId)
                .expirationTime(Date.from(expiration))
                .issueTime(new Date())
                .build();

        final SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            signedJWT.sign(this.signer);
            return signedJWT.serialize();
        } catch (final JOSEException e) {
            throw new IllegalStateException("Cannot sign JWT token", e);
        }
    }

    private static String digest(final String userId, final Collection<String> authorities) {
        final String value = userId + '-' + String.join(",", authorities);
        try {
            final MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(value.getBytes());
            final byte[] digest = md.digest();
            return new String(Hex.encode(digest));
        } catch (final NoSuchAlgorithmException e) {
            throw new IllegalStateException("Missing SHA256 alg", e);
        }
    }

}
