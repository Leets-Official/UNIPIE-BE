package com.unipie.backend;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

// ArchUnit의 JUnit 엔진이 @ArchTest 필드를 테스트로 실행합니다.
@SuppressWarnings("PMD.TestClassWithoutTestCases")
@AnalyzeClasses(packagesOf = UnipieApplication.class, importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule controllersDoNotDependOnRepositories = noClasses()
            .that()
            .resideInAPackage("..controller..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "..repository..",
                    "org.springframework.data.repository..",
                    "org.springframework.data.jpa.repository..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule servicesDoNotDependOnServerHttpTypes = noClasses()
            .that()
            .resideInAPackage("..service..")
            .should()
            .dependOnClassesThat()
            .haveNameMatching(
                    "(.*\\.controller\\..*|jakarta\\.servlet\\..*|org\\.springframework\\.web\\.(bind|servlet|context\\.request|multipart)\\..*|org\\.springframework\\.http\\.(HttpEntity|RequestEntity|ResponseEntity|HttpStatus|HttpStatusCode|ProblemDetail)|org\\.springframework\\.web\\.server\\.ResponseStatusException)")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule domainServicesHaveNoCycles = slices().matching("com.unipie.backend.(*).service..")
            .should()
            .beFreeOfCycles()
            .allowEmptyShould(true);
}
