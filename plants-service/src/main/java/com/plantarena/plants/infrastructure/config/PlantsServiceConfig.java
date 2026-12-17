package com.plantarena.plants.infrastructure.config;

import com.plantarena.plants.application.gateway.ImageRestrictionRepository;
import com.plantarena.plants.application.gateway.MediaAssetClaimsGateway;
import com.plantarena.plants.application.gateway.MediaAssetsGateway;
import com.plantarena.plants.application.gateway.PlantRepository;
import com.plantarena.plants.application.gateway.PlantReservationRepository;
import com.plantarena.plants.application.usecase.PendingPlantsQueryService;
import com.plantarena.plants.application.usecase.PlantDirectoryFacade;
import com.plantarena.plants.application.usecase.PlantEligibilityService;
import com.plantarena.plants.application.usecase.PlantLifecycleService;
import com.plantarena.plants.application.usecase.PlantModerationService;
import com.plantarena.plants.application.usecase.PlantService;
import com.plantarena.shared.event.IntegrationEventPublisher;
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
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableScheduling
public class PlantsServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public TransactionExecutor transactionExecutor(PlatformTransactionManager transactionManager) {
        return new SpringTransactionExecutor(transactionManager);
    }

    @Bean
    public PendingPlantsQueryService pendingPlantsQueryService(PlantRepository plants,
                                                               TransactionExecutor tx) {
        return new PendingPlantsQueryService(plants, tx);
    }

    @Bean
    public PlantDirectoryFacade plantDirectoryFacade(PlantRepository plants, TransactionExecutor tx) {
        return new PlantDirectoryFacade(plants, tx);
    }

    @Bean
    public PlantEligibilityService plantEligibilityService(PlantRepository plants,
                                                           ImageRestrictionRepository restrictions,
                                                           PlantReservationRepository reservations,
                                                           Clock clock,
                                                           TransactionExecutor tx) {
        return new PlantEligibilityService(plants, restrictions, reservations, clock, tx);
    }

    @Bean
    public PlantLifecycleService plantLifecycleService(PlantRepository plants,
                                                       ImageRestrictionRepository restrictions,
                                                       IntegrationEventPublisher eventPublisher,
                                                       Clock clock,
                                                       TransactionExecutor tx) {
        return new PlantLifecycleService(plants, restrictions, eventPublisher, clock, tx);
    }

    @Bean
    public PlantModerationService plantModerationService(PlantRepository plants,
                                                         MediaAssetClaimsGateway mediaClaims,
                                                         IntegrationEventPublisher eventPublisher,
                                                         Clock clock,
                                                         TransactionExecutor tx) {
        return new PlantModerationService(plants, mediaClaims, eventPublisher, clock, tx);
    }

    @Bean
    public PlantService plantService(PlantRepository plants,
                                     ImageRestrictionRepository restrictions,
                                     PlantReservationRepository reservations,
                                     MediaAssetsGateway mediaAssets,
                                     MediaAssetClaimsGateway mediaClaims,
                                     IntegrationEventPublisher eventPublisher,
                                     Clock clock,
                                     TransactionExecutor tx) {
        return new PlantService(plants, restrictions, reservations, mediaAssets, mediaClaims,
            eventPublisher, clock, tx);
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
    public OpenAPI plantsOpenApi() {
        String securityScheme = "bearerAuth";
        return new OpenAPI()
            .info(new Info()
                .title("Plant Arena Plants Service API").version("1")
                .description("Растения: отправка, модерация, жизненный цикл, резервы, внутренние эндпоинты"))
            .addSecurityItem(new SecurityRequirement().addList(securityScheme))
            .components(new Components().addSecuritySchemes(securityScheme,
                new SecurityScheme()
                    .name(securityScheme)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")));
    }
}
