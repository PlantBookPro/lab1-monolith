package com.plantarena.feed.config;

import com.plantarena.feed.application.FeedCursorCodec;
import com.plantarena.feed.application.FeedSettings;
import com.plantarena.feed.domain.FeedOrdering;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableConfigurationProperties(FeedSettings.class)
public class FeedServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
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
