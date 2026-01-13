package fr.grelu.security.api_gateway.configuration;

import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.KeyLengthException;
import com.nimbusds.jose.crypto.MACSigner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JWTConfiguration {

    @Value("${spring.security.jwt.secret}")
    private String jwtSecret;

    @Bean
    public JWSSigner signer() throws KeyLengthException {
        return new MACSigner(this.jwtSecret);
    }

}
