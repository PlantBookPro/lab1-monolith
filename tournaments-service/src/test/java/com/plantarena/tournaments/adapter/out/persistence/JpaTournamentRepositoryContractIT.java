package com.plantarena.tournaments.adapter.out.persistence;

import com.plantarena.tournaments.infrastructure.persistence.JpaTagRepository;
import com.plantarena.tournaments.infrastructure.persistence.JpaTournamentRepository;
import com.plantarena.support.PostgresSupport;
import com.plantarena.tournaments.TournamentRepositoryContractTest;
import com.plantarena.tournaments.domain.InvitationStatus;
import com.plantarena.tournaments.application.gateway.TagRepository;
import com.plantarena.tournaments.application.gateway.TournamentRepository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Контракт TournamentRepository на JPA + PostgreSQL (Testcontainers, раздел
 * 14.2, ADR-014). Миграции выполняет Flyway (spring.flyway.*, application-test.yml),
 * H2 не используется. Слайс @DataJpaTest включает и JdbcClient — оставшиеся
 * JDBC-репозитории контекста работают на том же DataSource.
 */
@DisplayName("Контракт TournamentRepository: JPA + PostgreSQL (Testcontainers)")
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({JpaTournamentRepository.class, JpaTagRepository.class})
class JpaTournamentRepositoryContractIT extends TournamentRepositoryContractTest {

    @DynamicPropertySource
    static void testcontainersPostgres(DynamicPropertyRegistry registry) {
        var postgres = PostgresSupport.postgres();
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private JpaTournamentRepository repository;

    @Autowired
    private JpaTagRepository tags;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void очистить_турниры_от_предыдущих_контекстов() {
        jdbcTemplate.update("delete from tournaments.vote");
        jdbcTemplate.update("delete from tournaments.window_participant");
        jdbcTemplate.update("delete from tournaments.voting_window");
        jdbcTemplate.update("delete from tournaments.tournament_tag");
        jdbcTemplate.update("delete from tournaments.invitation");
        jdbcTemplate.update("delete from tournaments.tournament_entry");
        jdbcTemplate.update("delete from tournaments.qualification_epoch");
        jdbcTemplate.update("delete from tournaments.tournament");
        jdbcTemplate.update("delete from tournaments.tag");
    }

    @Override
    protected TournamentRepository repository() {
        return repository;
    }

    @Override
    protected TagRepository tags() {
        return tags;
    }

    @Override
    protected void givenInvitation(UUID tournamentId, UUID userId, InvitationStatus status) {
        jdbcTemplate.update("""
                insert into tournaments.invitation (id, tournament_id, user_id, invited_by,
                    status, invited_at, version)
                values (?, ?, ?, ?, ?, ?, 0)
                """,
            UUID.randomUUID(), tournamentId, userId, UUID.randomUUID(), status.name(),
            Timestamp.from(Instant.now()));
    }

    @Override
    protected void givenEntry(UUID tournamentId, UUID userId) {
        jdbcTemplate.update("""
                insert into tournaments.tournament_entry (id, tournament_id, user_id, plant_id,
                    reservation_id, status, joined_at)
                values (?, ?, ?, ?, ?, 'ACTIVE', ?)
                """,
            UUID.randomUUID(), tournamentId, userId, UUID.randomUUID(), UUID.randomUUID(),
            Timestamp.from(Instant.now()));
    }
}
