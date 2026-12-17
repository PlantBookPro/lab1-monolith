package com.plantarena.moderation.adapter.out.persistence;

import com.plantarena.moderation.application.gateway.ConcurrentJobModificationException;
import com.plantarena.moderation.infrastructure.persistence.JdbcModerationJobRepository;
import com.plantarena.moderation.ModerationJobRepositoryContractTest;
import com.plantarena.moderation.domain.ModerationJob;
import com.plantarena.moderation.application.gateway.ModerationJobRepository;
import com.plantarena.support.PostgresSupport;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Контракт ModerationJobRepository на JDBC + PostgreSQL (Testcontainers,
 * раздел 14.2). Миграции выполняет Flyway (spring.flyway.*, application-test.yml),
 * H2 не используется.
 */
@DisplayName("Контракт ModerationJobRepository: JDBC + PostgreSQL (Testcontainers)")
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(JdbcModerationJobRepository.class)
class JdbcModerationJobRepositoryContractIT extends ModerationJobRepositoryContractTest {

    @DynamicPropertySource
    static void testcontainersPostgres(DynamicPropertyRegistry registry) {
        var postgres = PostgresSupport.postgres();
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private JdbcModerationJobRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void очистить_задания_от_предыдущих_контекстов() {
        jdbcTemplate.update("delete from moderation.moderation_job");
    }

    @Override
    protected ModerationJobRepository repository() {
        return repository;
    }

    @Test
    void onlyOneWorkerCanClaimTheSameJob() {
        Instant now = Instant.now();
        var original = repository.save(ModerationJob.create(UUID.randomUUID(), UUID.randomUUID(), now));
        var first = repository.findById(original.id()).orElseThrow();
        var second = repository.findById(original.id()).orElseThrow();
        first.claim(now);
        var claimed = repository.save(first);
        second.claim(now);

        assertThat(claimed.version()).isEqualTo(first.version() + 1);
        assertThatThrownBy(() -> repository.save(second))
            .isInstanceOf(ConcurrentJobModificationException.class);
    }

    @Test
    void savedVersionSupportsRetryAndAnotherClaim() {
        Instant now = Instant.now();
        var job = repository.save(ModerationJob.create(UUID.randomUUID(), UUID.randomUUID(), now));
        job.claim(now);
        job = repository.save(job);
        job.retry(now);
        job = repository.save(job);
        job.claim(now.plusSeconds(2));
        var saved = repository.save(job);

        assertThat(saved.attempts()).isEqualTo(2);
        assertThat(saved.version()).isEqualTo(3);
    }
}
