package com.unipie.backend;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.unipie.backend.archfixture.controller.ControllerFixtures;
import com.unipie.backend.archfixture.entity.EntityFixtures;
import com.unipie.backend.archfixture.misc.MisplacedFixtures;
import com.unipie.backend.archfixture.repository.RepositoryFixtures;
import com.unipie.backend.archfixture.service.ServiceFixtures;
import org.apache.commons.logging.LogFactory;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

class ArchitectureRulesTest {

    private final ClassFileImporter importer = new ClassFileImporter();

    @Test
    void fieldInjectionIsRejectedWhileConstructorInjectionIsAllowed() {
        assertRejected(ArchitectureTest.NO_FIELD_INJECTION, FieldInjectedFixture.class);
        assertAllowed(ArchitectureTest.NO_FIELD_INJECTION, ConstructorInjectedFixture.class);
    }

    @Test
    void javaUtilLoggingIsRejectedEvenInsideMethods() {
        assertAllowed(ArchitectureTest.NO_JAVA_UTIL_LOGGING, Slf4jLoggingFixture.class);
        assertRejected(ArchitectureTest.NO_JAVA_UTIL_LOGGING, JulLocalCallFixture.class);
    }

    @Test
    void directLoggingImplementationsAreRejectedWhileSlf4jIsAllowed() {
        assertAllowed(ArchitectureTest.NO_DIRECT_LOGGING_IMPLEMENTATIONS, Slf4jLoggingFixture.class);
        assertEachRejected(
                ArchitectureTest.NO_DIRECT_LOGGING_IMPLEMENTATIONS,
                LogbackDirectFixture.class,
                CommonsLoggingFixture.class,
                Log4jDirectFixture.class);
    }

    @Test
    void layerTypesMustLiveInMatchingPackagesWithConsistentSuffixes() {
        assertAllowed(
                ArchitectureTest.REST_CONTROLLERS_RESIDE_IN_CONTROLLER_PACKAGE_AND_END_WITH_CONTROLLER,
                ControllerFixtures.SampleController.class);
        assertEachRejected(
                ArchitectureTest.REST_CONTROLLERS_RESIDE_IN_CONTROLLER_PACKAGE_AND_END_WITH_CONTROLLER,
                ControllerFixtures.SampleEndpoint.class,
                MisplacedFixtures.MisplacedController.class);

        assertAllowed(
                ArchitectureTest.SERVICES_RESIDE_IN_SERVICE_PACKAGE_AND_END_WITH_SERVICE,
                ServiceFixtures.SampleService.class,
                ServiceFixtures.SampleHelper.class);
        assertEachRejected(
                ArchitectureTest.SERVICES_RESIDE_IN_SERVICE_PACKAGE_AND_END_WITH_SERVICE,
                ServiceFixtures.SampleUseCase.class,
                MisplacedFixtures.MisplacedService.class);

        assertAllowed(
                ArchitectureTest.REPOSITORIES_RESIDE_IN_REPOSITORY_PACKAGE_AND_END_WITH_REPOSITORY,
                RepositoryFixtures.SampleRepository.class,
                RepositoryFixtures.SampleRepository.SummaryProjection.class);
        assertEachRejected(
                ArchitectureTest.REPOSITORIES_RESIDE_IN_REPOSITORY_PACKAGE_AND_END_WITH_REPOSITORY,
                RepositoryFixtures.SampleStore.class,
                MisplacedFixtures.MisplacedRepository.class);

        assertAllowed(ArchitectureTest.ENTITIES_RESIDE_IN_ENTITY_PACKAGE, EntityFixtures.ValidEntity.class);
        assertRejected(ArchitectureTest.ENTITIES_RESIDE_IN_ENTITY_PACKAGE, MisplacedFixtures.MisplacedEntity.class);
    }

    @Test
    void controllerPathsMustStartWithApiV1AndUseKebabCaseSegments() {
        assertAllowed(
                ArchitectureTest.REST_CONTROLLERS_FOLLOW_API_V1_AND_KEBAB_CASE_PATHS,
                ControllerFixtures.SampleController.class,
                ControllerFixtures.PathAttributeController.class);

        assertEachRejected(
                ArchitectureTest.REST_CONTROLLERS_FOLLOW_API_V1_AND_KEBAB_CASE_PATHS,
                ControllerFixtures.MissingRequestMappingController.class,
                ControllerFixtures.NonApiV1Controller.class,
                ControllerFixtures.CamelCaseClassPathController.class,
                ControllerFixtures.SnakeCaseClassPathController.class,
                ControllerFixtures.TrailingSlashClassPathController.class,
                ControllerFixtures.CamelCaseMethodPathController.class,
                ControllerFixtures.InvalidPathVariableController.class,
                ControllerFixtures.MissingLeadingSlashMethodPathController.class,
                ControllerFixtures.TrailingSlashMethodPathController.class);
    }

    @Test
    void restControllersAndEndpointsMustDeclareSwaggerAnnotations() {
        assertAllowed(
                ArchitectureTest.REST_CONTROLLERS_DOCUMENT_SWAGGER_TAGS_AND_OPERATIONS,
                ControllerFixtures.SampleController.class);
        assertEachRejected(
                ArchitectureTest.REST_CONTROLLERS_DOCUMENT_SWAGGER_TAGS_AND_OPERATIONS,
                ControllerFixtures.MissingTagController.class,
                ControllerFixtures.MissingOperationController.class);
    }

    @Test
    void entitiesMustForbidSettersAndRequireProtectedNoArgsConstructorAndSnakeCaseTable() {
        assertAllowed(ArchitectureTest.ENTITIES_DO_NOT_EXPOSE_SETTERS, EntityFixtures.ValidEntity.class);
        assertAllowed(ArchitectureTest.ENTITIES_HAVE_PROTECTED_NO_ARGS_CONSTRUCTOR, EntityFixtures.ValidEntity.class);
        assertAllowed(ArchitectureTest.ENTITIES_DECLARE_SNAKE_CASE_TABLE_NAME, EntityFixtures.ValidEntity.class);

        assertRejected(ArchitectureTest.ENTITIES_DO_NOT_EXPOSE_SETTERS, EntityFixtures.SetterEntity.class);

        assertEachRejected(
                ArchitectureTest.ENTITIES_HAVE_PROTECTED_NO_ARGS_CONSTRUCTOR,
                EntityFixtures.PublicNoArgsEntity.class,
                EntityFixtures.MissingNoArgsEntity.class);

        assertEachRejected(
                ArchitectureTest.ENTITIES_DECLARE_SNAKE_CASE_TABLE_NAME,
                EntityFixtures.MissingTableEntity.class,
                EntityFixtures.EmptyTableNameEntity.class,
                EntityFixtures.CamelCaseTableEntity.class,
                EntityFixtures.KebabCaseTableEntity.class,
                EntityFixtures.TrailingUnderscoreTableEntity.class,
                EntityFixtures.DoubleUnderscoreTableEntity.class);
    }

    @Test
    void controllersMustNotExposeEntitiesInReturnTypesOrParameters() {
        assertAllowed(
                ArchitectureTest.CONTROLLERS_DO_NOT_EXPOSE_ENTITIES,
                ControllerFixtures.SafeDtoController.class,
                ControllerFixtures.SafeStatusResponse.class,
                EntityFixtures.ValidEntity.class,
                EntityFixtures.ValidEntity.Status.class);

        var invalidControllers = new Class<?>[] {
            ControllerFixtures.DirectEntityReturnController.class,
            ControllerFixtures.GenericEntityReturnController.class,
            ControllerFixtures.EntityParameterController.class
        };
        for (Class<?> invalidController : invalidControllers) {
            assertRejected(
                    ArchitectureTest.CONTROLLERS_DO_NOT_EXPOSE_ENTITIES,
                    invalidController,
                    EntityFixtures.ValidEntity.class);
        }
    }

    private void assertAllowed(ArchRule rule, Class<?>... classes) {
        assertThatCode(() -> rule.check(importer.importClasses(classes))).doesNotThrowAnyException();
    }

    private void assertRejected(ArchRule rule, Class<?>... classes) {
        assertThatThrownBy(() -> rule.check(importer.importClasses(classes)))
                .as(classes[0].getSimpleName())
                .isInstanceOf(AssertionError.class);
    }

    private void assertEachRejected(ArchRule rule, Class<?>... invalidClasses) {
        for (Class<?> invalidClass : invalidClasses) {
            assertRejected(rule, invalidClass);
        }
    }

    static class FieldInjectedFixture {
        @Autowired
        String dependency;
    }

    static class ConstructorInjectedFixture {
        final String dependency;

        @Autowired
        ConstructorInjectedFixture(String dependency) {
            this.dependency = dependency;
        }
    }

    static class Slf4jLoggingFixture {
        private static final Logger LOGGER = LoggerFactory.getLogger(Slf4jLoggingFixture.class);

        void record(String message) {
            LOGGER.info("{}", message);
        }
    }

    static class JulLocalCallFixture {
        void record(String message) {
            java.util.logging.Logger.getLogger(JulLocalCallFixture.class.getName())
                    .info(message);
        }
    }

    static class LogbackDirectFixture {
        Class<?> rawType() {
            return ch.qos.logback.classic.Logger.class;
        }
    }

    static class CommonsLoggingFixture {
        Object rawLogger() {
            return LogFactory.getLog(CommonsLoggingFixture.class);
        }
    }

    static class Log4jDirectFixture {
        Class<?> rawType() {
            return org.apache.logging.log4j.Logger.class;
        }
    }
}
