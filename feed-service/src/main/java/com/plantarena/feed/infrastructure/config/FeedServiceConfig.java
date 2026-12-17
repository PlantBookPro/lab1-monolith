package com.plantarena.feed.infrastructure.config;

import com.plantarena.feed.application.FeedCursorCodec;
import com.plantarena.feed.application.FeedSettings;
import com.plantarena.feed.application.gateway.FeedCardRepository;
import com.plantarena.feed.application.gateway.GuestSessions;
import com.plantarena.feed.application.gateway.OwnerDirectory;
import com.plantarena.feed.application.gateway.PlantCatalog;
import com.plantarena.feed.application.gateway.VotingDirectory;
import com.plantarena.feed.application.usecase.FeedProjectionService;
import com.plantarena.feed.application.usecase.FeedService;
import com.plantarena.feed.domain.FeedOrdering;
import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.shared.webflux.SpringTransactionExecutor;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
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
public class FeedServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public TransactionExecutor transactionExecutor(PlatformTransactionManager transactionManager) {
        return new SpringTransactionExecutor(transactionManager);
    }

    @Bean
    public FeedSettings feedSettings(
            @Value("${plantarena.feed.cursor-secret}") String cursorSecret,
            @Value("${plantarena.feed.cursor-ttl}") Duration cursorTtl) {
        return new FeedSettings(cursorSecret, cursorTtl);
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
    public FeedCursorCodec feedCursorCodec(FeedSettings settings) {
        return new FeedCursorCodec(settings.cursorSecret(), settings.cursorTtl());
    }

    @Bean
    public FeedOrdering feedOrdering() {
        return new FeedOrdering();
    }

    @Bean
    public FeedProjectionService feedProjectionService(FeedCardRepository cards,
                                                       PlantCatalog plantCatalog,
                                                       OwnerDirectory ownerDirectory,
                                                       Clock clock,
                                                       TransactionExecutor tx) {
        return new FeedProjectionService(cards, plantCatalog, ownerDirectory, clock, tx);
    }

    @Bean
    public FeedService feedService(FeedCardRepository cards,
                                   VotingDirectory votingDirectory,
                                   GuestSessions guestSessions,
                                   FeedOrdering ordering,
                                   FeedCursorCodec cursorCodec,
                                   Clock clock,
                                   TransactionExecutor tx) {
        return new FeedService(cards, votingDirectory, guestSessions, ordering, cursorCodec, clock, tx);
    }

    @Bean
    public OpenAPI feedOpenApi() {
        String securityScheme = "bearerAuth";
        return new OpenAPI()
            .info(new Info()
                .title("Plant Arena Feed Service API").version("1")
                .description("Лента карточек для голосования: проекция окон tournaments через Kafka, keyset-пагинация, курсор"))
            .addSecurityItem(new SecurityRequirement().addList(securityScheme))
            .components(new Components().addSecuritySchemes(securityScheme,
                new SecurityScheme()
                    .name(securityScheme)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")));
    }
}
