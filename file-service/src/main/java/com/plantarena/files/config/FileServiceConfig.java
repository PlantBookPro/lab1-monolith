package com.plantarena.files.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FileServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public OpenAPI fileOpenApi() {
        return new OpenAPI().info(new Info()
            .title("Plant Arena File Service API").version("1")
            .description("Микросервис загрузки, хранения и получения файлов"));
    }
}
