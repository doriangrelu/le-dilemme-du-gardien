package fr.grelu.security.mon_service.configuration;

import fr.grelu.security.mon_service.configuration.filter.GatewayAuthenticationConverter;
import fr.grelu.security.mon_service.configuration.filter.GatewayAuthenticationManager;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@EnableWebSecurity(debug = true)
@Configuration
public class SecurityConfiguration {

    @Bean
    public SecurityFilterChain filterChain(final HttpSecurity http, final GatewayAuthenticationManager authManager) throws Exception {
        final AuthenticationFilter gatewayFilter = buildAuthenticationFilter(authManager);
        return http
                .formLogin(AbstractHttpConfigurer::disable)
                .cors(AbstractHttpConfigurer::disable)
                .csrf(AbstractHttpConfigurer::disable)
                .anonymous(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/a").hasRole("UN_ROLE_A")
                        .requestMatchers("/b").hasRole("UN_ROLE_B")
                        .requestMatchers("/c").hasRole("UN_ROLE_C")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(gatewayFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private static @NonNull AuthenticationFilter buildAuthenticationFilter(final GatewayAuthenticationManager authManager) {
        final AuthenticationFilter gatewayFilter = new AuthenticationFilter(authManager, new GatewayAuthenticationConverter());
        gatewayFilter.setFailureHandler((request, response, exception) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(exception.getMessage());
        });
        gatewayFilter.setSuccessHandler((request, response, authentication) -> {
            // ⚠️ NE RIEN FAIRE
            // Surtout PAS de redirect
        });
        return gatewayFilter;
    }

}
