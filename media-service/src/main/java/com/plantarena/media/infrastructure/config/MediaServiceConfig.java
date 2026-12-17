package com.plantarena.media.infrastructure.config;

import com.plantarena.media.application.gateway.AssetClaimRepository;
import com.plantarena.media.application.gateway.FileStorage;
import com.plantarena.media.application.gateway.ImageAnalyzer;
import com.plantarena.media.application.gateway.MediaAssetRepository;
import com.plantarena.media.application.usecase.MediaAssetClaimsFacade;
import com.plantarena.media.application.usecase.MediaAssetService;
import com.plantarena.media.application.usecase.MediaAssetsFacade;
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
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class MediaServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public TransactionExecutor transactionExecutor(PlatformTransactionManager transactionManager) {
        return new SpringTransactionExecutor(transactionManager);
    }

    @Bean
    public MediaAssetService mediaAssetService(MediaAssetRepository repository,
                                               ImageAnalyzer imageAnalyzer,
                                               FileStorage fileStorage,
                                               AssetClaimRepository claims,
                                               Clock clock) {
        return new MediaAssetService(repository, imageAnalyzer, fileStorage, claims, clock);
    }

    @Bean
    public MediaAssetClaimsFacade mediaAssetClaimsFacade(AssetClaimRepository claims,
                                                         Clock clock,
                                                         TransactionExecutor tx) {
        return new MediaAssetClaimsFacade(claims, clock, tx);
    }

    @Bean
    public MediaAssetsFacade mediaAssetsFacade(MediaAssetRepository repository,
                                               FileStorage fileStorage,
                                               TransactionExecutor tx) {
        return new MediaAssetsFacade(repository, fileStorage, tx);
    }

    @Bean
    public ObjectMapper objectMapper() {
        return JsonMapper.builder().findAndAddModules().build();
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
        return new DefaultErrorHandler(
            new DeadLetterPublishingRecoverer(kafkaTemplate),
            new FixedBackOff(1000L, 2L));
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
