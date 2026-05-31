package com.anemiaguard.architecture;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.anemiaguard")
class PackageRulesTest {

    @ArchTest
    static final ArchRule domainEsPuro = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework.web..",
                    "org.springframework.data..",
                    "org.springframework.stereotype..",
                    "org.springframework.security..",
                    "feign.."
            )
            .because("el dominio solo puede importar jakarta.persistence, no Spring web/data/security ni Feign");

    @ArchTest
    static final ArchRule controllersNoLlamanARepos = noClasses()
            .that().resideInAPackage("..api..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure.persistence..")
            .because("los controllers deben llamar a use cases en application/, nunca a repositorios directamente");

    @ArchTest
    static final ArchRule apiNoAccedeAInfrastructura = noClasses()
            .that().resideInAPackage("..api..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
            .because("la capa api/ no debe conocer la implementación de infraestructura");
}
