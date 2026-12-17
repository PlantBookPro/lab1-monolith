package com.plantarena.architecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Правила слоёв Чистой архитектуры контекста plants внутри plants-service.
 */
@AnalyzeClasses(packages = "com.plantarena", importOptions = ImportOption.DoNotIncludeTests.class)
public class PlantsLayerRulesTest {

    private static final String CTX = "com.plantarena.plants";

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
    static void домен_и_application_не_зависят_от_фреймворков(JavaClasses classes) {
        noClasses()
            .that().resideInAnyPackage(CTX + ".domain..", CTX + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "org.springframework..",
                "jakarta.persistence..",
                "com.fasterxml..",
                "tools.jackson..",
                "java.net.http..")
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
        DescribedPredicate<JavaClass> domainExceptExceptions =
            JavaClass.Predicates.resideInAnyPackage(CTX + "..domain..")
                .and(new DescribedPredicate<JavaClass>("не являются исключениями") {
                    @Override
                    public boolean test(JavaClass javaClass) {
                        return !javaClass.isAssignableTo(Throwable.class);
                    }
                });
        DescribedPredicate<JavaClass> forbidden =
            domainExceptExceptions.or(JavaClass.Predicates.resideInAPackage(
                CTX + ".infrastructure.persistence.."));
        noClasses()
            .that().resideInAPackage(CTX + ".presentation.web..")
            .should().dependOnClassesThat(forbidden)
            .check(classes);

        noClasses()
            .that().resideInAPackage(CTX + ".presentation.web..")
            .should().dependOnClassesThat().areAssignableTo(JdbcClient.class)
            .orShould().dependOnClassesThat().areAssignableTo(JdbcTemplate.class)
            .check(classes);
    }

    @ArchTest
    static void shared_не_зависит_от_контекста_plants(JavaClasses classes) {
        noClasses()
            .that().resideInAPackage("com.plantarena.shared..")
            .should().dependOnClassesThat().resideInAPackage(CTX + "..")
            .check(classes);
    }
}
