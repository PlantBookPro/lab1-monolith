package com.plantarena.tournaments.infrastructure.config;

import com.plantarena.shared.event.IntegrationEventPublisher;
import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.shared.webflux.SpringTransactionExecutor;
import com.plantarena.tournaments.application.FixedWindowRateLimiter;
import com.plantarena.tournaments.application.GlobalCompetitionSettings;
import com.plantarena.tournaments.application.GuestSessionsSettings;
import com.plantarena.tournaments.application.gateway.AbuseSignals;
import com.plantarena.tournaments.application.gateway.ClusteringGateway;
import com.plantarena.tournaments.application.gateway.GuestSessionRepository;
import com.plantarena.tournaments.application.gateway.InvitationRepository;
import com.plantarena.tournaments.application.gateway.ParticipantDirectoryGateway;
import com.plantarena.tournaments.application.gateway.ParticipantLocationsGateway;
import com.plantarena.tournaments.application.gateway.PlantDirectoryGateway;
import com.plantarena.tournaments.application.gateway.PlantEligibilityGateway;
import com.plantarena.tournaments.application.gateway.PlantLifecycleGateway;
import com.plantarena.tournaments.application.gateway.QualificationEpochRepository;
import com.plantarena.tournaments.application.gateway.TagRepository;
import com.plantarena.tournaments.application.gateway.TournamentEntryRepository;
import com.plantarena.tournaments.application.gateway.TournamentRepository;
import com.plantarena.tournaments.application.gateway.VotingWindowRepository;
import com.plantarena.tournaments.application.usecase.AdvanceGlobalCompetitionService;
import com.plantarena.tournaments.application.usecase.CloseVotingWindowService;
import com.plantarena.tournaments.application.usecase.EnsureGlobalCompetitionService;
import com.plantarena.tournaments.application.usecase.FeedDirectoryFacade;
import com.plantarena.tournaments.application.usecase.GlobalQueryService;
import com.plantarena.tournaments.application.usecase.GuestSessionDirectoryFacade;
import com.plantarena.tournaments.application.usecase.GuestSessionService;
import com.plantarena.tournaments.application.usecase.InvitationService;
import com.plantarena.tournaments.application.usecase.PlantModerationReactionService;
import com.plantarena.tournaments.application.usecase.StartTournamentService;
import com.plantarena.tournaments.application.usecase.SubmitGlobalEntryService;
import com.plantarena.tournaments.application.usecase.TagsService;
import com.plantarena.tournaments.application.usecase.TournamentAdministrationService;
import com.plantarena.tournaments.application.usecase.TournamentQueryService;
import com.plantarena.tournaments.application.usecase.VotingQueryService;
import com.plantarena.tournaments.application.usecase.VotingService;
import com.plantarena.tournaments.application.usecase.WithdrawGlobalEntryService;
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
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableScheduling
public class TournamentsServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public TransactionExecutor transactionExecutor(PlatformTransactionManager transactionManager) {
        return new SpringTransactionExecutor(transactionManager);
    }

    @Bean
    public GlobalCompetitionSettings globalCompetitionSettings(
            @Value("${plantarena.global.epoch-duration}") Duration epochDuration,
            @Value("${plantarena.global.final-window-duration}") Duration finalWindowDuration) {
        return new GlobalCompetitionSettings(epochDuration, finalWindowDuration);
    }

    @Bean
    public GuestSessionsSettings guestSessionsSettings(
            @Value("${plantarena.guests.session-ttl}") Duration sessionTtl,
            @Value("${plantarena.guests.session-creation-limit-per-minute}") int sessionCreationLimitPerMinute,
            @Value("${plantarena.guests.vote-limit-per-minute}") int voteLimitPerMinute) {
        return new GuestSessionsSettings(sessionTtl, sessionCreationLimitPerMinute, voteLimitPerMinute);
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
    public FixedWindowRateLimiter guestRateLimiter(Clock clock) {
        return new FixedWindowRateLimiter(clock);
    }

    @Bean
    public AdvanceGlobalCompetitionService advanceGlobalCompetitionService(
            VotingWindowRepository windows, QualificationEpochRepository epochs,
            TournamentEntryRepository entries, PlantEligibilityGateway eligibility,
            PlantLifecycleGateway plantLifecycle, ParticipantLocationsGateway locations,
            ClusteringGateway clustering, GlobalCompetitionSettings settings,
            IntegrationEventPublisher eventPublisher, TransactionExecutor tx) {
        return new AdvanceGlobalCompetitionService(windows, epochs, entries, eligibility,
            plantLifecycle, locations, clustering, settings, eventPublisher, tx);
    }

    @Bean
    public CloseVotingWindowService closeVotingWindowService(
            VotingWindowRepository windows, TournamentRepository tournaments,
            TournamentEntryRepository entries, PlantEligibilityGateway eligibility,
            PlantLifecycleGateway plantLifecycle, IntegrationEventPublisher eventPublisher,
            TransactionExecutor tx) {
        return new CloseVotingWindowService(windows, tournaments, entries, eligibility,
            plantLifecycle, eventPublisher, tx);
    }

    @Bean
    public EnsureGlobalCompetitionService ensureGlobalCompetitionService(
            TournamentRepository tournaments, Clock clock, TransactionExecutor tx) {
        return new EnsureGlobalCompetitionService(tournaments, clock, tx);
    }

    @Bean
    public FeedDirectoryFacade feedDirectoryFacade(
            VotingWindowRepository windows, TournamentEntryRepository entries, TransactionExecutor tx) {
        return new FeedDirectoryFacade(windows, entries, tx);
    }

    @Bean
    public GlobalQueryService globalQueryService(
            VotingWindowRepository windows, QualificationEpochRepository epochs,
            TournamentEntryRepository entries, GlobalCompetitionSettings settings,
            Clock clock, TransactionExecutor tx) {
        return new GlobalQueryService(windows, epochs, entries, settings, clock, tx);
    }

    @Bean
    public GuestSessionDirectoryFacade guestSessionDirectoryFacade(
            GuestSessionRepository sessions, Clock clock, TransactionExecutor tx) {
        return new GuestSessionDirectoryFacade(sessions, clock, tx);
    }

    @Bean
    public GuestSessionService guestSessionService(
            GuestSessionRepository sessions, GuestSessionsSettings settings,
            FixedWindowRateLimiter rateLimiter, AbuseSignals abuseSignals,
            Clock clock, TransactionExecutor tx) {
        return new GuestSessionService(sessions, settings, rateLimiter, abuseSignals, clock, tx);
    }

    @Bean
    public InvitationService invitationService(
            TournamentRepository tournaments, InvitationRepository invitations,
            PlantEligibilityGateway eligibility, PlantDirectoryGateway plantDirectory,
            ParticipantDirectoryGateway participants, IntegrationEventPublisher eventPublisher,
            Clock clock, TransactionExecutor tx) {
        return new InvitationService(tournaments, invitations, eligibility, plantDirectory,
            participants, eventPublisher, clock, tx);
    }

    @Bean
    public PlantModerationReactionService plantModerationReactionService(
            TournamentRepository tournaments, InvitationRepository invitations,
            PlantEligibilityGateway eligibility, Clock clock, TransactionExecutor tx) {
        return new PlantModerationReactionService(tournaments, invitations, eligibility, clock, tx);
    }

    @Bean
    public StartTournamentService startTournamentService(
            TournamentRepository tournaments, InvitationRepository invitations,
            TournamentEntryRepository entries, VotingWindowRepository windows,
            PlantEligibilityGateway eligibility, IntegrationEventPublisher eventPublisher,
            Clock clock, TransactionExecutor tx) {
        return new StartTournamentService(tournaments, invitations, entries, windows, eligibility,
            eventPublisher, clock, tx);
    }

    @Bean
    public SubmitGlobalEntryService submitGlobalEntryService(
            PlantDirectoryGateway plants, ParticipantLocationsGateway locations,
            PlantEligibilityGateway eligibility, TournamentEntryRepository entries,
            Clock clock, TransactionExecutor tx) {
        return new SubmitGlobalEntryService(plants, locations, eligibility, entries, clock, tx);
    }

    @Bean
    public TagsService tagsService(
            TagRepository tags, TournamentRepository tournaments, Clock clock, TransactionExecutor tx) {
        return new TagsService(tags, tournaments, clock, tx);
    }

    @Bean
    public TournamentAdministrationService tournamentAdministrationService(
            TournamentRepository tournaments, TagRepository tags,
            InvitationRepository invitations, PlantEligibilityGateway eligibility,
            Clock clock, TransactionExecutor tx) {
        return new TournamentAdministrationService(tournaments, tags, invitations, eligibility,
            clock, tx);
    }

    @Bean
    public TournamentQueryService tournamentQueryService(
            TournamentRepository tournaments, InvitationRepository invitations,
            TournamentEntryRepository entries, TransactionExecutor tx) {
        return new TournamentQueryService(tournaments, invitations, entries, tx);
    }

    @Bean
    public VotingQueryService votingQueryService(
            TournamentRepository tournaments, InvitationRepository invitations,
            TournamentEntryRepository entries, VotingWindowRepository windows,
            TransactionExecutor tx) {
        return new VotingQueryService(tournaments, invitations, entries, windows, tx);
    }

    @Bean
    public VotingService votingService(
            VotingWindowRepository windows, TournamentRepository tournaments,
            InvitationRepository invitations, TournamentEntryRepository entries,
            GuestSessionRepository guestSessions, FixedWindowRateLimiter rateLimiter,
            GuestSessionsSettings guestSettings, AbuseSignals abuseSignals,
            Clock clock, TransactionExecutor tx) {
        return new VotingService(windows, tournaments, invitations, entries, guestSessions,
            rateLimiter, guestSettings, abuseSignals, clock, tx);
    }

    @Bean
    public WithdrawGlobalEntryService withdrawGlobalEntryService(
            TournamentEntryRepository entries, PlantEligibilityGateway eligibility,
            TransactionExecutor tx) {
        return new WithdrawGlobalEntryService(entries, eligibility, tx);
    }

    @Bean
    public OpenAPI tournamentsOpenApi() {
        String securityScheme = "bearerAuth";
        return new OpenAPI()
            .info(new Info()
                .title("Plant Arena Tournaments Service API").version("1")
                .description("Турниры: закрытые соревнования, приглашения, голосование, глобальное соревнование, гостевые сессии"))
            .addSecurityItem(new SecurityRequirement().addList(securityScheme))
            .components(new Components().addSecuritySchemes(securityScheme,
                new SecurityScheme()
                    .name(securityScheme)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")));
    }
}
