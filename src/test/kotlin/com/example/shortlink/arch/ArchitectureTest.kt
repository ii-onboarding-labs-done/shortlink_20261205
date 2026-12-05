package com.example.shortlink.arch

import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.junit.AnalyzeClasses
import com.tngtech.archunit.junit.ArchTest
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses

@AnalyzeClasses(
    packages = ["com.example.shortlink"],
    importOptions = [ImportOption.DoNotIncludeTests::class],
)
class ArchitectureTest {

    @ArchTest
    val domainHasNoFrameworkDependencies = noClasses()
        .that().resideInAPackage("..domain..")
        .should().dependOnClassesThat()
        .resideInAnyPackage(
            "org.springframework..",
            "jakarta.persistence..",
            "com.fasterxml.jackson..",
            "org.apache.kafka..",
        )

    @ArchTest
    val domainDoesNotDependOnOuterLayers = noClasses()
        .that().resideInAPackage("..domain..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("..application..", "..adapter..", "..config..")

    @ArchTest
    val applicationDoesNotDependOnAdaptersOrConfig = noClasses()
        .that().resideInAPackage("..application..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("..adapter..", "..config..")

    @ArchTest
    val noInfrastructurePackage = noClasses()
        .should().resideInAPackage("..infrastructure..")

    @ArchTest
    val inboundAdaptersDoNotDependOnOutbound = noClasses()
        .that().resideInAPackage("..adapter.inbound..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("..port.outbound..", "..adapter.outbound..")

    @ArchTest
    val inboundAdaptersDependOnlyOnUseCaseInterfaces = noClasses()
        .that().resideInAPackage("..adapter.inbound..")
        .should().dependOnClassesThat()
        .resideInAPackage("..application.usecase..")
}
