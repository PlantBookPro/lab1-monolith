package com.plantarena.geo.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.plantarena", importOptions = ImportOption.DoNotIncludeTests.class)
public class GeoLayerRulesTest {

    private static final String CTX = "com.plantarena.geo";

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

        ArchRule apiIsolated = noClasses()
            .that().resideInAPackage(CTX + ".api..")
            .should().dependOnClassesThat().resideInAnyPackage(
                CTX + ".domain..", CTX + ".presentation..", CTX + ".infrastructure..");
        apiIsolated.check(classes);
    }

    @ArchTest
    static void домен_и_application_не_зависят_от_spring(JavaClasses classes) {
        noClasses()
            .that().resideInAnyPackage(CTX + ".domain..", CTX + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "org.springframework..",
                "jakarta.persistence..",
                "com.fasterxml..",
                "java.net.http..")
            .because("domain и application не зависят от фреймворков; reactor.core разрешён application в реактивном стеке")
            .check(classes);
    }

    @ArchTest
    static void jdbc_и_jpa_полностью_отсутствуют(JavaClasses classes) {
        noClasses()
            .should().dependOnClassesThat().resideInAnyPackage(
                "jakarta.persistence..", "org.hibernate..", "org.springframework.jdbc..")
            .check(classes);
    }

    @ArchTest
    static void r2dbc_доступен_только_в_infrastructure_persistence(JavaClasses classes) {
        noClasses()
            .that().resideInAPackage(CTX + "..")
            .and().resideOutsideOfPackage(CTX + ".infrastructure.persistence..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "org.springframework.r2dbc..", "org.springframework.data..")
            .check(classes);
    }

    @ArchTest
    static void контроллеры_не_обращаются_к_репозиториям(JavaClasses classes) {
        noClasses()
            .that().resideInAPackage(CTX + ".presentation.web..")
            .should().dependOnClassesThat().resideInAPackage(CTX + ".infrastructure.persistence..")
            .check(classes);
    }

    @ArchTest
    static void shared_не_зависит_от_контекста_geo(JavaClasses classes) {
        noClasses()
            .that().resideInAPackage("com.plantarena.shared..")
            .should().dependOnClassesThat().resideInAPackage(CTX + "..")
            .check(classes);
    }
}
