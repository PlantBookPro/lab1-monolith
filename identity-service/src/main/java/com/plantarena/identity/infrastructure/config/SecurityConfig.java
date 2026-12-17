package com.plantarena.identity.infrastructure.config;

import com.plantarena.shared.security.JwtTokens;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    JwtTokens jwtTokens(@Value("${JWT_SECRET:}") String secret) {
        return new JwtTokens(secret);
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, JwtTokens tokens) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            .oauth2ResourceServer(resource -> resource.jwt(jwt -> jwt.decoder(tokens.decoder())))
            .build();
    }
}
