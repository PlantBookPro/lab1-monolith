package com.plantarena.plants.adapter.out.persistence;

import com.plantarena.plants.infrastructure.persistence.JdbcImageRestrictionRepository;
import com.plantarena.plants.ImageRestrictionRepositoryContractTest;
import com.plantarena.plants.application.gateway.ImageRestrictionRepository;
import com.plantarena.support.PostgresSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Контракт ImageRestrictionRepository на JDBC + PostgreSQL (Testcontainers,
 * раздела 14.2). Миграции выполняет Flyway (spring.flyway.*, application-test.yml).
 */
@DisplayName("Контракт ImageRestrictionRepository: JDBC + PostgreSQL (Testcontainers)")
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(JdbcImageRestrictionRepository.class)
class JdbcImageRestrictionRepositoryContractIT extends ImageRestrictionRepositoryContractTest {

    @DynamicPropertySource
    static void testcontainersPostgres(DynamicPropertyRegistry registry) {
        var postgres = PostgresSupport.postgres();
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private JdbcImageRestrictionRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void очистить_запреты_от_предыдущих_контекстов() {
        jdbcTemplate.update("delete from plants.image_restriction");
    }

    @Override
    protected ImageRestrictionRepository repository() {
        return repository;
    }
}
