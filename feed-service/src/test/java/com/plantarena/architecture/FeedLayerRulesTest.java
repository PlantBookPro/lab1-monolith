package com.plantarena.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Правила слоёв Чистой архитектуры контекста feed внутри feed-service (WebFlux + JdbcClient).
 * Домен и application — чистый Java-код без Spring и Reactor: реактивность живёт
 * только в presentation/infrastructure и shared.webflux.
 */
@AnalyzeClasses(packages = "com.plantarena", importOptions = ImportOption.DoNotIncludeTests.class)
public class FeedLayerRulesTest {

    private static final String CTX = "com.plantarena.feed";

    @ArchTest
    static void слои_чистой_архитектуры_соблюдают_правило_зависимостей(JavaClasses classes) {
        ArchRule domainIsolated = noClasses()
            .that().resideInAPackage(CTX + ".domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                CTX + ".application..", CTX + ".presentation..", CTX + ".infrastructure..", CTX + ".api..");
        domainIsolated.check(classes);

        ArchRule applicationIsolated = noClasses()
            .that().resideInAPackage(CTX + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                CTX + ".presentation..", CTX + ".infrastructure..");
        applicationIsolated.check(classes);
    }

    @ArchTest
    static void домен_и_application_не_зависят_от_фреймворков(JavaClasses classes) {
        noClasses()
            .that().resideInAnyPackage(CTX + ".domain..", CTX + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "org.springframework..",
                "reactor..",
                "jakarta.persistence..",
                "com.fasterxml..",
                "tools.jackson..",
                "java.net.http..")
            .because("domain и application feed — чистая Java без Spring/Reactor")
            .check(classes);
    }

    @ArchTest
    static void jpa_полностью_отсутствует(JavaClasses classes) {
        noClasses()
            .should().dependOnClassesThat().resideInAnyPackage(
                "jakarta.persistence..", "org.springframework.data..", "org.hibernate..")
            .check(classes);
    }

    @ArchTest
    static void jdbc_доступен_только_в_infrastructure_persistence(JavaClasses classes) {
        noClasses()
            .that().resideInAPackage(CTX + "..")
            .and().resideOutsideOfPackage(CTX + ".infrastructure.persistence..")
            .should().dependOnClassesThat().areAssignableTo(JdbcClient.class)
            .orShould().dependOnClassesThat().areAssignableTo(JdbcTemplate.class)
            .check(classes);
    }

    @ArchTest
    static void контроллеры_не_обращаются_к_домену_и_persistence(JavaClasses classes) {
        noClasses()
            .that().resideInAPackage(CTX + ".presentation.web..")
            .should().dependOnClassesThat().resideInAnyPackage(
                CTX + ".domain..", CTX + ".infrastructure.persistence..")
            .check(classes);

        noClasses()
            .that().resideInAPackage(CTX + ".presentation.web..")
            .should().dependOnClassesThat().areAssignableTo(JdbcClient.class)
            .orShould().dependOnClassesThat().areAssignableTo(JdbcTemplate.class)
            .check(classes);
    }

    @ArchTest
    static void shared_не_зависит_от_контекста_feed(JavaClasses classes) {
        noClasses()
            .that().resideInAPackage("com.plantarena.shared..")
            .should().dependOnClassesThat().resideInAPackage(CTX + "..")
            .check(classes);
    }
}
