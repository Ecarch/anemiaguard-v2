package com.anemiaguard.auth.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.anemiaguard", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchRulesTest {

    // Domain must not depend on Spring, JPA, or any framework
    @ArchTest
    static final ArchRule domainHasNoSpringDependency =
            noClasses().that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("org.springframework..");

    @ArchTest
    static final ArchRule domainHasNoJpaDependency =
            noClasses().that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("jakarta.persistence..");

    // Application must not depend on Infrastructure
    @ArchTest
    static final ArchRule applicationHasNoInfrastructureDependency =
            noClasses().that().resideInAPackage("..application..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..infrastructure..");

    // Controllers must only call input ports (use cases), not repositories or services directly
    @ArchTest
    static final ArchRule controllersDependOnlyOnInputPorts =
            classes().that().resideInAPackage("..infrastructure.inbound.rest")
                    .and().haveSimpleNameEndingWith("Controller")
                    .should().onlyDependOnClassesThat()
                    .resideInAnyPackage(
                            "..infrastructure.inbound.rest..",
                            "..application.port.input..",
                            "..application.port.output..",  // allowed for admin read-only controllers
                            "..domain.model..",
                            "org.springframework..",
                            "jakarta..",
                            "java..",
                            "lombok.."
                    );

    // JPA Entities must stay in the persistence subpackage
    @ArchTest
    static final ArchRule jpaEntitiesStayInPersistencePackage =
            classes().that().haveSimpleNameEndingWith("JpaEntity")
                    .should().resideInAPackage("..outbound.persistence.entity..");
}
