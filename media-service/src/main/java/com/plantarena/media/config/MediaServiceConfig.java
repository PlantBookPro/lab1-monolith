package com.plantarena.media.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MediaServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public OpenAPI mediaOpenApi() {
        String securityScheme = "bearerAuth";
        return new OpenAPI()
            .info(new Info()
                .title("Plant Arena Media Service API").version("1")
                .description("Загрузка/скачивание/удаление изображений, клеймы ассетов"))
            .addSecurityItem(new SecurityRequirement().addList(securityScheme))
            .components(new Components().addSecuritySchemes(securityScheme,
                new SecurityScheme()
                    .name(securityScheme)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")));
    }
}
