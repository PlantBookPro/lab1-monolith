package com.plantarena.identity.infrastructure.config;

import com.plantarena.identity.application.gateway.PasswordHasher;
import com.plantarena.identity.application.gateway.UserRepository;
import com.plantarena.identity.application.usecase.AuthenticateUserService;
import com.plantarena.identity.application.usecase.BootstrapAdminService;
import com.plantarena.identity.application.usecase.MyProfileService;
import com.plantarena.identity.application.usecase.ResolveActorService;
import com.plantarena.identity.application.usecase.UserAdministrationService;
import com.plantarena.identity.application.usecase.UserDirectoryFacade;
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
public class IdentityServiceConfig {

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public TransactionExecutor transactionExecutor(PlatformTransactionManager transactionManager) {
        return new SpringTransactionExecutor(transactionManager);
    }

    @Bean
    public AuthenticateUserService authenticateUserService(UserRepository users,
                                                           PasswordHasher passwords,
                                                           TransactionExecutor tx) {
        return new AuthenticateUserService(users, passwords, tx);
    }

    @Bean
    public BootstrapAdminService bootstrapAdminService(UserRepository users,
                                                       PasswordHasher passwordHasher,
                                                       TransactionExecutor tx) {
        return new BootstrapAdminService(users, passwordHasher, tx);
    }

    @Bean
    public MyProfileService myProfileService(UserRepository users, TransactionExecutor tx) {
        return new MyProfileService(users, tx);
    }

    @Bean
    public ResolveActorService resolveActorService(UserRepository users, TransactionExecutor tx) {
        return new ResolveActorService(users, tx);
    }

    @Bean
    public UserAdministrationService userAdministrationService(UserRepository users,
                                                               PasswordHasher passwordHasher,
                                                               TransactionExecutor tx) {
        return new UserAdministrationService(users, passwordHasher, tx);
    }

    @Bean
    public UserDirectoryFacade userDirectoryFacade(UserRepository users, TransactionExecutor tx) {
        return new UserDirectoryFacade(users, tx);
    }

    @Bean
    public OpenAPI identityOpenApi() {
        String securityScheme = "bearerAuth";
        return new OpenAPI()
            .info(new Info()
                .title("Plant Arena Identity Service API")
                .version("1")
                .description("Пользователи, роли, профиль, разрешение актёра (демо-режим ADR-005)"))
            .addSecurityItem(new SecurityRequirement().addList(securityScheme))
            .components(new Components().addSecuritySchemes(securityScheme,
                new SecurityScheme()
                    .name(securityScheme)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")));
    }

}
