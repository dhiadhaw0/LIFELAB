package com.lifelab.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the modular-monolith boundaries described in docs/architecture.md. */
@AnalyzeClasses(packages = "com.lifelab", importOptions = ImportOption.DoNotIncludeTests.class)
class ModuleBoundaryTest {

    @ArchTest
    static final ArchRule common_does_not_depend_on_feature_modules =
            noClasses().that().resideInAPackage("com.lifelab.common..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.lifelab.auth..", "com.lifelab.user..", "com.lifelab.write..",
                            "com.lifelab.read..", "com.lifelab.create..", "com.lifelab.explore..",
                            "com.lifelab.grow..", "com.lifelab.inspire..", "com.lifelab.connect..", "com.lifelab.journey..",
                            "com.lifelab.notification..", "com.lifelab.storage..", "com.lifelab.search..", "com.lifelab.stats..", "com.lifelab.assistant..");

    /** Feature modules talk to other modules only through their services and DTOs, never their persistence. */
    @ArchTest
    static final ArchRule feature_modules_do_not_reach_into_other_modules_persistence =
            noClasses().that().resideInAnyPackage("com.lifelab.write..", "com.lifelab.read..", "com.lifelab.create..",
                    "com.lifelab.explore..", "com.lifelab.grow..", "com.lifelab.inspire..", "com.lifelab.journey..", "com.lifelab.connect..",
                    "com.lifelab.notification..", "com.lifelab.search..", "com.lifelab.stats..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.lifelab.user.repository..", "com.lifelab.user.entity..",
                            "com.lifelab.storage.repository..", "com.lifelab.storage.entity..",
                            "com.lifelab.auth.repository..", "com.lifelab.auth.entity..")
                    .allowEmptyShould(true);

    /** The timeline is assembled from {@code common.journey.MomentSource}s: it knows no module, and no module knows it. */
    @ArchTest
    static final ArchRule journey_knows_no_other_feature_module =
            noClasses().that().resideInAPackage("com.lifelab.journey..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.lifelab.write..", "com.lifelab.read..", "com.lifelab.create..", "com.lifelab.explore..",
                            "com.lifelab.grow..", "com.lifelab.inspire..", "com.lifelab.connect..")
                    .allowEmptyShould(true);

    /** Connect reads public content only through {@code common.connect.PublicContentSource}. */
    @ArchTest
    static final ArchRule connect_knows_no_content_module =
            noClasses().that().resideInAnyPackage("com.lifelab.connect..", "com.lifelab.notification..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.lifelab.write..", "com.lifelab.read..", "com.lifelab.create..", "com.lifelab.explore..",
                            "com.lifelab.grow..", "com.lifelab.inspire..", "com.lifelab.journey..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule no_content_module_depends_on_connect =
            noClasses().that().resideInAnyPackage("com.lifelab.write..", "com.lifelab.read..", "com.lifelab.create..",
                    "com.lifelab.explore..", "com.lifelab.grow..", "com.lifelab.inspire..", "com.lifelab.journey..")
                    .should().dependOnClassesThat().resideInAnyPackage("com.lifelab.connect..", "com.lifelab.notification..")
                    .allowEmptyShould(true);

    /** Search and statistics are assembled from {@code common.search} and {@code common.stats} sources, like the timeline. */
    @ArchTest
    static final ArchRule search_and_stats_know_no_content_module =
            noClasses().that().resideInAnyPackage("com.lifelab.search..", "com.lifelab.stats..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.lifelab.write..", "com.lifelab.read..", "com.lifelab.create..", "com.lifelab.explore..",
                            "com.lifelab.grow..", "com.lifelab.inspire..", "com.lifelab.journey..", "com.lifelab.connect..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule no_content_module_depends_on_search_or_stats =
            noClasses().that().resideInAnyPackage("com.lifelab.write..", "com.lifelab.read..", "com.lifelab.create..",
                    "com.lifelab.explore..", "com.lifelab.grow..", "com.lifelab.inspire..", "com.lifelab.journey..", "com.lifelab.connect..")
                    .should().dependOnClassesThat().resideInAnyPackage("com.lifelab.search..", "com.lifelab.stats..")
                    .allowEmptyShould(true);

    /** The assistant sees only the text a person submits: it knows no content module, and no module knows it. */
    @ArchTest
    static final ArchRule assistant_knows_no_other_feature_module =
            noClasses().that().resideInAPackage("com.lifelab.assistant..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.lifelab.write..", "com.lifelab.read..", "com.lifelab.create..", "com.lifelab.explore..",
                            "com.lifelab.grow..", "com.lifelab.inspire..", "com.lifelab.journey..", "com.lifelab.connect..",
                            "com.lifelab.search..", "com.lifelab.stats..", "com.lifelab.user..", "com.lifelab.storage..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule no_module_depends_on_assistant =
            noClasses().that().resideOutsideOfPackages("com.lifelab.assistant..")
                    .should().dependOnClassesThat().resideInAPackage("com.lifelab.assistant..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule no_module_depends_on_journey =
            noClasses().that().resideInAnyPackage("com.lifelab.write..", "com.lifelab.read..", "com.lifelab.create..",
                    "com.lifelab.explore..", "com.lifelab.grow..", "com.lifelab.inspire..")
                    .should().dependOnClassesThat().resideInAPackage("com.lifelab.journey..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule controllers_do_not_touch_repositories_or_entities_directly =
            noClasses().that().resideInAPackage("..controller..")
                    .should().dependOnClassesThat().resideInAnyPackage("..repository..", "..entity..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule services_never_depend_on_controllers =
            noClasses().that().resideInAPackage("..service..")
                    .should().dependOnClassesThat().resideInAPackage("..controller..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule entities_are_not_exposed_in_dtos =
            noClasses().that().resideInAPackage("..dto..")
                    .should().dependOnClassesThat().resideInAPackage("..entity..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule controllers_live_in_controller_packages =
            classes().that().areAnnotatedWith(org.springframework.web.bind.annotation.RestController.class)
                    .should().resideInAPackage("..controller..")
                    .allowEmptyShould(true);
}
