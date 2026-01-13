package fr.grelu.security.mon_service.configuration.filter;

import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jwt.SignedJWT;
import fr.grelu.security.mon_service.configuration.principal.GatewayAuthentication;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.codec.Hex;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;

@Component
public class GatewayAuthenticationManager implements AuthenticationManager {

    private final String applicationId;
    private final String issuer;
    private final JWSVerifier verifier;

    public GatewayAuthenticationManager(final @Value("${spring.security.jwt.application-id}") String applicationId,
                                        final @Value("${spring.security.jwt.issuer}") String issuer,
                                        final JWSVerifier verifier) {
        this.applicationId = applicationId;
        this.issuer = issuer;
        this.verifier = verifier;
    }

    @Override
    public Authentication authenticate(final @NonNull Authentication authentication) throws AuthenticationException {
        final GatewayAuthentication token = (GatewayAuthentication) authentication;
        try {
            final SignedJWT signedJWT = SignedJWT.parse(token.jwt());
            if (!signedJWT.verify(this.verifier)) {
                throw new BadCredentialsException("Invalid JWT Signature");
            }
            if (!this.issuer.equals(signedJWT.getJWTClaimsSet().getIssuer())) {
                throw new BadCredentialsException("Invalid issuer");
            }
            if (!this.applicationId.equals(signedJWT.getJWTClaimsSet().getJWTID())) {
                throw new BadCredentialsException("Invalid application ID");
            }
            if (!checkHash(signedJWT.getJWTClaimsSet().getSubject(), token.getName(), token.getSortedAuthorities())) {
                throw new BadCredentialsException("Invalid Digest signature");
            }

            authentication.setAuthenticated(true);
            return authentication;
        } catch (final Exception e) {
            throw new BadCredentialsException("JWT validation failed", e);
        }
    }

    private static boolean checkHash(final String hash, final String userId, final Collection<String> authorities) {
        final String value = userId + '-' + String.join(",", authorities);
        try {
            final MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(value.getBytes());
            final byte[] digest = md.digest();
            final String generatedHash = new String(Hex.encode(digest));
            return generatedHash.equals(hash);
        } catch (final NoSuchAlgorithmException e) {
            throw new IllegalStateException("Missing SHA256 alg", e);
        }
    }

}
