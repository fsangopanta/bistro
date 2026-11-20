package com.bistro.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaConstructor;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaParameter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Entity;
import java.util.Set;
import jakarta.validation.Constraint;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

@AnalyzeClasses(packages = "com.bistro", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule controllersMustNotDependOnRepositories = noClasses()
            .that()
            .areAnnotatedWith(RestController.class)
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..repository..");

    @ArchTest
    static final ArchRule controllersMustNotDependOnEntities = noClasses()
            .that()
            .areAnnotatedWith(RestController.class)
            .should()
            .dependOnClassesThat()
            .areAnnotatedWith(Entity.class);

    @ArchTest
    static final ArchRule servicesMustNotDependOnControllers = noClasses()
            .that()
            .areAnnotatedWith(Service.class)
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..controller..");

    @ArchTest
    static final ArchRule reservationsMayOnlyUseTablesPublicApi = noClasses()
            .that()
            .resideInAPackage("com.bistro.reservations..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "com.bistro.tables.domain..",
                    "com.bistro.tables.repository..",
                    "com.bistro.tables.service..");

    @ArchTest
    static final ArchRule validationAnnotationsLiveOnlyInDtos = noClasses()
            .that()
            .resideOutsideOfPackage("..dto..")
            .should(notDeclareConstraintAnnotations());

    private static ArchCondition<JavaClass> notDeclareConstraintAnnotations() {
        return new ArchCondition<>("no declarar anotaciones de validación fuera de los DTOs") {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                checkAnnotations(javaClass, javaClass.getAnnotations(), events);
                for (JavaField field : javaClass.getFields()) {
                    checkAnnotations(field, field.getAnnotations(), events);
                }
                for (JavaMethod method : javaClass.getMethods()) {
                    checkAnnotations(method, method.getAnnotations(), events);
                    for (JavaParameter parameter : method.getParameters()) {
                        checkAnnotations(parameter, parameter.getAnnotations(), events);
                    }
                }
                for (JavaConstructor constructor : javaClass.getConstructors()) {
                    checkAnnotations(constructor, constructor.getAnnotations(), events);
                    for (JavaParameter parameter : constructor.getParameters()) {
                        checkAnnotations(parameter, parameter.getAnnotations(), events);
                    }
                }
            }
        };
    }

    private static void checkAnnotations(
            Object owner, Set<? extends JavaAnnotation<?>> annotations, ConditionEvents events) {
        for (JavaAnnotation<?> annotation : annotations) {
            if (annotation.getRawType().isAnnotatedWith(Constraint.class)) {
                String message = String.format(
                        "%s usa la anotación de validación %s fuera de un DTO",
                        owner, annotation.getRawType().getName());
                events.add(SimpleConditionEvent.violated(owner, message));
            }
        }
    }
}
