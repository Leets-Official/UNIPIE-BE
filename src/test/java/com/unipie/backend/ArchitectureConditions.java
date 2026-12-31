package com.unipie.backend;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaGenericArrayType;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.JavaParameterizedType;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.core.domain.JavaTypeVariable;
import com.tngtech.archunit.core.domain.JavaWildcardType;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

final class ArchitectureConditions {
    private static final String API_V1_PREFIX = "/api/v1";
    private static final Pattern KEBAB_SEGMENT = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");
    private static final Pattern PATH_VARIABLE = Pattern.compile("^\\{[a-z][a-zA-Z0-9]*\\}$");
    private static final Pattern SNAKE_CASE = Pattern.compile("^[a-z][a-z0-9]*(_[a-z0-9]+)*$");
    private static final Set<String> HTTP_MAPPING_ANNOTATION_NAMES = Set.of(
            GetMapping.class.getName(),
            PostMapping.class.getName(),
            PatchMapping.class.getName(),
            PutMapping.class.getName(),
            DeleteMapping.class.getName(),
            RequestMapping.class.getName());

    private ArchitectureConditions() {}

    static ArchCondition<JavaClass> followApiV1AndKebabCasePaths() {
        return new ArchCondition<>("declare /api/v1 @RequestMapping and kebab-case endpoint paths") {
            @Override
            public void check(JavaClass controller, ConditionEvents events) {
                var classMapping = controller.getAnnotations().stream()
                        .filter(annotation -> RequestMapping.class
                                .getName()
                                .equals(annotation.getRawType().getName()))
                        .findFirst();
                if (classMapping.isEmpty()) {
                    events.add(SimpleConditionEvent.violated(
                            controller,
                            controller.getFullName() + " must declare class-level @RequestMapping(\"/api/v1...\")"));
                } else {
                    var classPaths = extractAnnotationPaths(classMapping.get());
                    if (classPaths.isEmpty()) {
                        events.add(SimpleConditionEvent.violated(
                                controller,
                                controller.getFullName()
                                        + " @RequestMapping must specify a path starting with /api/v1"));
                    }
                    for (String path : classPaths) {
                        if (!isValidClassPath(path)) {
                            events.add(SimpleConditionEvent.violated(
                                    controller,
                                    controller.getFullName() + " has invalid class-level path: '" + path + "'"));
                        }
                    }
                }

                for (JavaMethod method : controller.getMethods()) {
                    for (String path : extractMethodPaths(method)) {
                        if (!isValidRelativePath(path)) {
                            events.add(SimpleConditionEvent.violated(
                                    method, method.getFullName() + " has invalid endpoint path: '" + path + "'"));
                        }
                    }
                }
            }
        };
    }

    static ArchCondition<JavaClass> documentSwaggerTagsAndOperations() {
        return new ArchCondition<>("declare @Tag on controller and @Operation on every HTTP endpoint method") {
            @Override
            public void check(JavaClass controller, ConditionEvents events) {
                if (!controller.isAnnotatedWith(Tag.class)) {
                    events.add(
                            SimpleConditionEvent.violated(controller, controller.getFullName() + " must declare @Tag"));
                }
                for (JavaMethod method : controller.getMethods()) {
                    if (isHttpEndpoint(method) && !method.isAnnotatedWith(Operation.class)) {
                        events.add(SimpleConditionEvent.violated(
                                method, method.getFullName() + " must declare @Operation"));
                    }
                }
            }
        };
    }

    static ArchCondition<JavaClass> haveProtectedNoArgsConstructor() {
        return new ArchCondition<>("declare a protected no-args constructor") {
            @Override
            public void check(JavaClass entity, ConditionEvents events) {
                boolean hasProtectedNoArgs = entity.getConstructors().stream()
                        .anyMatch(constructor ->
                                constructor.getRawParameterTypes().isEmpty()
                                        && constructor.getModifiers().contains(JavaModifier.PROTECTED));
                if (!hasProtectedNoArgs) {
                    events.add(SimpleConditionEvent.violated(
                            entity, entity.getFullName() + " must declare a protected no-args constructor"));
                }
            }
        };
    }

    static ArchCondition<JavaClass> declareSnakeCaseTableName() {
        return new ArchCondition<>("declare @Table with a snake_case name") {
            @Override
            public void check(JavaClass entity, ConditionEvents events) {
                var table = entity.tryGetAnnotationOfType(Table.class);
                if (table.isEmpty() || !SNAKE_CASE.matcher(table.get().name()).matches()) {
                    String currentName = table.map(Table::name).orElse("<missing @Table>");
                    events.add(SimpleConditionEvent.violated(
                            entity,
                            entity.getFullName() + " must declare @Table(name = \"snake_case\"), found: '" + currentName
                                    + "'"));
                }
            }
        };
    }

    static ArchCondition<JavaClass> notExposeEntitiesInEndpoints() {
        return new ArchCondition<>("not expose @Entity types in endpoint return types or parameters") {
            @Override
            public void check(JavaClass controller, ConditionEvents events) {
                for (JavaMethod method : controller.getMethods()) {
                    if (!isHttpEndpoint(method)) {
                        continue;
                    }
                    checkTypeDoesNotContainEntity(method, "return type", method.getReturnType(), events);
                    for (JavaType parameterType : method.getParameterTypes()) {
                        checkTypeDoesNotContainEntity(method, "parameter", parameterType, events);
                    }
                }
            }
        };
    }

    private static void checkTypeDoesNotContainEntity(
            JavaMethod method, String location, JavaType rootType, ConditionEvents events) {
        Set<JavaClass> referencedClasses = new HashSet<>();
        collectReferencedClasses(rootType, new HashSet<>(), referencedClasses);
        for (JavaClass referenced : referencedClasses) {
            if (referenced.isAnnotatedWith(Entity.class)) {
                events.add(SimpleConditionEvent.violated(
                        method,
                        method.getFullName() + " exposes @Entity " + referenced.getFullName() + " in " + location));
            }
        }
    }

    private static void collectReferencedClasses(JavaType type, Set<JavaType> visited, Set<JavaClass> collected) {
        if (type == null || !visited.add(type)) {
            return;
        }
        if (type instanceof JavaClass javaClass) {
            if (javaClass.isArray()) {
                collectReferencedClasses(javaClass.getComponentType(), visited, collected);
            } else {
                collected.add(javaClass);
            }
        } else if (type instanceof JavaParameterizedType parameterized) {
            collectReferencedClasses(parameterized.toErasure(), visited, collected);
            for (JavaType argument : parameterized.getActualTypeArguments()) {
                collectReferencedClasses(argument, visited, collected);
            }
        } else if (type instanceof JavaWildcardType wildcard) {
            for (JavaType bound : wildcard.getUpperBounds()) {
                collectReferencedClasses(bound, visited, collected);
            }
            for (JavaType bound : wildcard.getLowerBounds()) {
                collectReferencedClasses(bound, visited, collected);
            }
        } else if (type instanceof JavaGenericArrayType genericArray) {
            collectReferencedClasses(genericArray.getComponentType(), visited, collected);
        } else if (type instanceof JavaTypeVariable<?> typeVariable) {
            for (JavaType bound : typeVariable.getBounds()) {
                collectReferencedClasses(bound, visited, collected);
            }
        }
    }

    private static boolean isHttpEndpoint(JavaMethod method) {
        return method.getAnnotations().stream()
                .anyMatch(annotation -> HTTP_MAPPING_ANNOTATION_NAMES.contains(
                        annotation.getRawType().getName()));
    }

    private static boolean isValidClassPath(String path) {
        if (API_V1_PREFIX.equals(path)) {
            return true;
        }
        if (!path.startsWith(API_V1_PREFIX + "/")) {
            return false;
        }
        return isValidRelativePath(path.substring(API_V1_PREFIX.length()));
    }

    private static boolean isValidRelativePath(String path) {
        if (path.isEmpty() || !path.startsWith("/") || path.endsWith("/") || path.contains("//")) {
            return false;
        }
        for (String segment : path.substring(1).split("/")) {
            if (!KEBAB_SEGMENT.matcher(segment).matches()
                    && !PATH_VARIABLE.matcher(segment).matches()) {
                return false;
            }
        }
        return true;
    }

    private static List<String> extractMethodPaths(JavaMethod method) {
        List<String> paths = new ArrayList<>();
        for (JavaAnnotation<JavaMethod> annotation : method.getAnnotations()) {
            if (HTTP_MAPPING_ANNOTATION_NAMES.contains(annotation.getRawType().getName())) {
                paths.addAll(extractAnnotationPaths(annotation));
            }
        }
        return paths;
    }

    private static List<String> extractAnnotationPaths(JavaAnnotation<?> annotation) {
        List<String> paths = new ArrayList<>();
        addStringArrayAttribute(annotation, "value", paths);
        addStringArrayAttribute(annotation, "path", paths);
        return paths;
    }

    private static void addStringArrayAttribute(JavaAnnotation<?> annotation, String attribute, List<String> target) {
        annotation.tryGetExplicitlyDeclaredProperty(attribute).ifPresent(raw -> {
            if (raw instanceof String[] values) {
                target.addAll(List.of(values));
            }
        });
    }
}
