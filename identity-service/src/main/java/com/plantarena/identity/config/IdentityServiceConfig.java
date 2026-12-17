package com.plantarena.identity.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IdentityServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public OpenAPI identityOpenApi() {
        String securityScheme = "bearerAuth";
        return new OpenAPI()
            .info(new Info()
                .title("Plant Arena Identity Service API")
                .version("1")
                .description("Пользователи, роли, профиль, разрешение актёра (демо-режим ADR-005)"))
            .addSecurityItem(new SecurityRequirement().addList(securityScheme))
            .components(new Components().addSecuritySchemes(securityScheme,
                new SecurityScheme()
                    .name(securityScheme)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")));
    }

}
