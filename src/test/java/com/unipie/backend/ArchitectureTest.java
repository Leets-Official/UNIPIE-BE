package com.unipie.backend;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.slf4j.Logger;
import org.springframework.data.repository.Repository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

// ArchUnit의 JUnit 엔진이 @ArchTest 필드를 테스트로 실행합니다.
@SuppressWarnings("PMD.TestClassWithoutTestCases")
@AnalyzeClasses(packagesOf = UnipieApplication.class, importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule CONTROLLERS_DO_NOT_DEPEND_ON_REPOSITORIES = noClasses()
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
    static final ArchRule SERVICES_DO_NOT_DEPEND_ON_SERVER_HTTP_TYPES = noClasses()
            .that()
            .resideInAPackage("..service..")
            .should()
            .dependOnClassesThat()
            .haveNameMatching(
                    "(.*\\.controller\\..*|jakarta\\.servlet\\..*|org\\.springframework\\.web\\.(bind|servlet|context\\.request|multipart)\\..*|org\\.springframework\\.http\\.(HttpEntity|RequestEntity|ResponseEntity|HttpStatus|HttpStatusCode|ProblemDetail)|org\\.springframework\\.web\\.server\\.ResponseStatusException)")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule DOMAIN_SERVICES_HAVE_NO_CYCLES = slices().matching("com.unipie.backend.(*).service..")
            .should()
            .beFreeOfCycles()
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule NO_STANDARD_STREAMS = NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;

    @ArchTest
    static final ArchRule NO_JAVA_UTIL_LOGGING = noClasses()
            .should()
            .dependOnClassesThat()
            .resideInAPackage("java.util.logging..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule NO_DIRECT_LOGGING_IMPLEMENTATIONS = noClasses()
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "ch.qos.logback..",
                    "org.apache.log4j..",
                    "org.apache.logging.log4j..",
                    "org.apache.commons.logging..",
                    "org.jboss.logging..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule NO_FIELD_INJECTION = NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

    @ArchTest
    static final ArchRule LOGGERS_ARE_PRIVATE_STATIC_FINAL = fields().that()
            .haveRawType(Logger.class)
            .should()
            .bePrivate()
            .andShould()
            .beStatic()
            .andShould()
            .beFinal()
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule REST_CONTROLLERS_RESIDE_IN_CONTROLLER_PACKAGE_AND_END_WITH_CONTROLLER = classes()
            .that()
            .areAnnotatedWith(RestController.class)
            .should()
            .resideInAPackage("..controller..")
            .andShould()
            .haveSimpleNameEndingWith("Controller")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule SERVICES_RESIDE_IN_SERVICE_PACKAGE_AND_END_WITH_SERVICE = classes()
            .that()
            .areAnnotatedWith(Service.class)
            .should()
            .resideInAPackage("..service..")
            .andShould()
            .haveSimpleNameEndingWith("Service")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule REPOSITORIES_RESIDE_IN_REPOSITORY_PACKAGE_AND_END_WITH_REPOSITORY = classes()
            .that()
            .areAssignableTo(Repository.class)
            .or()
            .areAnnotatedWith(org.springframework.stereotype.Repository.class)
            .should()
            .resideInAPackage("..repository..")
            .andShould()
            .haveSimpleNameEndingWith("Repository")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule ENTITIES_RESIDE_IN_ENTITY_PACKAGE = classes()
            .that()
            .areAnnotatedWith(Entity.class)
            .should()
            .resideInAPackage("..entity..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule REST_CONTROLLERS_FOLLOW_API_V1_AND_KEBAB_CASE_PATHS = classes()
            .that()
            .areAnnotatedWith(RestController.class)
            .should(ArchitectureConditions.followApiV1AndKebabCasePaths())
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule REST_CONTROLLERS_DOCUMENT_SWAGGER_TAGS_AND_OPERATIONS = classes()
            .that()
            .areAnnotatedWith(RestController.class)
            .should(ArchitectureConditions.documentSwaggerTagsAndOperations())
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule ENTITIES_DO_NOT_EXPOSE_SETTERS = noMethods()
            .that()
            .areDeclaredInClassesThat()
            .areAnnotatedWith(Entity.class)
            .should()
            .haveNameMatching("set[A-Z].*")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule ENTITIES_HAVE_PROTECTED_NO_ARGS_CONSTRUCTOR = classes()
            .that()
            .areAnnotatedWith(Entity.class)
            .should(ArchitectureConditions.haveProtectedNoArgsConstructor())
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule ENTITIES_DECLARE_SNAKE_CASE_TABLE_NAME = classes()
            .that()
            .areAnnotatedWith(Entity.class)
            .should(ArchitectureConditions.declareSnakeCaseTableName())
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule CONTROLLERS_DO_NOT_EXPOSE_ENTITIES = classes()
            .that()
            .areAnnotatedWith(RestController.class)
            .should(ArchitectureConditions.notExposeEntitiesInEndpoints())
            .allowEmptyShould(true);
}
