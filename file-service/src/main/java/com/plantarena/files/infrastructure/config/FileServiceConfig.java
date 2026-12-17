package com.plantarena.files.infrastructure.config;

import com.plantarena.files.application.gateway.ObjectStorage;
import com.plantarena.files.application.gateway.StoredFileRepository;
import com.plantarena.files.application.usecase.FileStorageService;
import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.shared.web.SpringTransactionExecutor;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class FileServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public TransactionExecutor transactionExecutor(PlatformTransactionManager transactionManager) {
        return new SpringTransactionExecutor(transactionManager);
    }

    @Bean
    public FileStorageService fileStorageService(StoredFileRepository repository,
                                                 ObjectStorage objectStorage,
                                                 TransactionExecutor tx,
                                                 Clock clock) {
        return new FileStorageService(repository, objectStorage, tx, clock);
    }

    @Bean
    public OpenAPI fileOpenApi() {
        String securityScheme = "bearerAuth";
        return new OpenAPI()
            .info(new Info()
                .title("Plant Arena File Service API").version("1")
                .description("Микросервис загрузки, хранения и получения файлов"))
            .addSecurityItem(new SecurityRequirement().addList(securityScheme))
            .components(new Components().addSecuritySchemes(securityScheme,
                new SecurityScheme()
                    .name(securityScheme)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")));
    }
}
