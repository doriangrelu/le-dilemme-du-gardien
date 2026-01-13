package fr.grelu.security.mon_service.configuration;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACVerifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JWTConfiguration {

    @Value("${spring.security.jwt.secret}")
    private String jwtSecret;

    @Bean
    public JWSVerifier signer() throws JOSEException {
        return new MACVerifier(this.jwtSecret);
    }

}
