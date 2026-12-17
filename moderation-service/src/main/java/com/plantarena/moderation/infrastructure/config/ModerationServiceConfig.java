package com.plantarena.moderation.infrastructure.config;

import com.plantarena.moderation.application.gateway.MediaContentGateway;
import com.plantarena.moderation.application.gateway.ModerationJobRepository;
import com.plantarena.moderation.application.gateway.PlantClassifier;
import com.plantarena.moderation.application.gateway.PlantModerationGateway;
import com.plantarena.moderation.application.usecase.ApplyModerationResultService;
import com.plantarena.moderation.application.usecase.CreateModerationJobService;
import com.plantarena.moderation.application.usecase.ProcessModerationJobsService;
import com.plantarena.moderation.infrastructure.classifier.OnnxPlantClassifier;
import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.shared.web.SpringTransactionExecutor;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import java.nio.file.Path;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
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
public class ModerationServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public TransactionExecutor transactionExecutor(PlatformTransactionManager transactionManager) {
        return new SpringTransactionExecutor(transactionManager);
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
    public PlantClassifier plantClassifier(
            @Value("${plantarena.moderation.model-path}") String modelPath) {
        return new OnnxPlantClassifier(Path.of(modelPath));
    }

    @Bean
    public ApplyModerationResultService applyModerationResultService(ModerationJobRepository jobs,
                                                                     PlantModerationGateway plantModeration,
                                                                     TransactionExecutor tx,
                                                                     Clock clock) {
        return new ApplyModerationResultService(jobs, plantModeration, tx, clock);
    }

    @Bean
    public CreateModerationJobService createModerationJobService(ModerationJobRepository jobs, Clock clock) {
        return new CreateModerationJobService(jobs, clock);
    }

    @Bean
    public ProcessModerationJobsService processModerationJobsService(ModerationJobRepository jobs,
                                                                     MediaContentGateway mediaContent,
                                                                     PlantClassifier classifier,
                                                                     ApplyModerationResultService applyResult,
                                                                     Clock clock) {
        return new ProcessModerationJobsService(jobs, mediaContent, classifier, applyResult, clock);
    }

    @Bean
    public OpenAPI moderationOpenApi() {
        return new OpenAPI().info(new Info()
            .title("Plant Arena Moderation Service API").version("1")
            .description("Автоматическая модерация растений: ONNX-классификатор, задания, Kafka-потребитель"));
    }
}
