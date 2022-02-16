package hu.blackbelt.judo.esm.archetype.generator;

import com.google.common.collect.ImmutableMap;
import hu.blackbelt.epsilon.runtime.execution.api.Log;
import hu.blackbelt.epsilon.runtime.execution.impl.Slf4jLog;
import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.*;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.buildEsmModel;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.assertj.core.api.Assertions.*;

@Slf4j
public class Northwind2UiApplicationTest {

    public static final String NORTHWIND_TEST = "northwind-test";
    public static final String OVERRIDE_1 = "override1";
    public static final String OVERRIDE_2 = "override2";
    private final String TEST_SOURCE_MODEL_NAME = "urn:test.judo-meta-esm";
    private final String TEST = "northwind";
    private final String TARGET_TEST_CLASSES = "target/test-classes";

    Log slf4jlog;
    EsmModel esmModel;

    String testName;
    Map<EObject, List<EObject>> resolvedTrace;

    @BeforeEach
    void setUp() throws Exception {
        slf4jlog = new Slf4jLog(log);
        esmModel = buildEsmModel().uri(URI.createURI(TEST_SOURCE_MODEL_NAME)).name(TEST).build();
    }

    @AfterEach
    void tearDown() throws Exception {
        final String traceFileName = testName + "-esm2ui.model";
        esmModel.saveEsmModel(esmSaveArgumentsBuilder().file(new File(TARGET_TEST_CLASSES, testName + "-esm.model")));
    }

    @Test
    void testCreateFlutterApplication() throws Exception {
        testName = "Northwind";

        esmModel = NorthwindEsmModel.fullDemo();
        File backendOutput =  new File(TARGET_TEST_CLASSES, NORTHWIND_TEST);
        EsmGenerator.executeEsmGenerationToDirectory(EsmGenerator.EsmGeneratorParameter.esmGeneratorParameter()
                        .projectGenerator(EsmGenerator.createGeneratorContext(esmModel, "backend-project",
                                Arrays.asList(
                                        new File(TARGET_TEST_CLASSES, OVERRIDE_1).toURI(),
                                        new File(TARGET_TEST_CLASSES, OVERRIDE_2).toURI()),
                                Arrays.asList(TestHelper.class),
                                null,
                                null))
                        .targetDirectoryResolver(() -> backendOutput)
                        .actorTypeTargetDirectoryResolver( a -> backendOutput)
                        .extraContextVariables(() -> ImmutableMap.of("extra", "extra"))
                );


        final Optional<ActorType> application = allEsm(ActorType.class)
                .findAny();
        assertTrue(application.isPresent());

        assertTrue(new File(backendOutput, "Admin").isDirectory());
        assertTrue(new File(backendOutput, "AuthExternalUser").isDirectory());
        assertTrue(new File(backendOutput, "AuthInternalUser").isDirectory());
        assertTrue(new File(backendOutput, "ExternalUser").isDirectory());
        assertTrue(new File(backendOutput, "InternalUser").isDirectory());

        assertThat(linesOf(new File(backendOutput, "Admin/actorname"))).containsExactly(
                "DECORATED Name: Admin",
                "Extra: extra",
                "FQName: northwind::Admin",
                "PlainName: admin",
                "Plain FQ: northwind__admin",
                "Path FQ: northwind__admin",
                "ModelName FQ: Northwind",
                "Package Name FQ: ",
                ""
        );

        assertThat(linesOf(new File(backendOutput, "Admin/actornameOverride1"))).containsExactly(
                "Name: Admin",
                "FQName: northwind::Admin",
                "PlainName: admin",
                "Plain FQ: northwind__admin",
                "Path FQ: northwind__admin",
                "ModelName FQ: Northwind",
                "Package Name FQ: "
        );

    }

    static <T> Stream<T> asStream(Iterator<T> sourceIterator, boolean parallel) {
        Iterable<T> iterable = () -> sourceIterator;
        return StreamSupport.stream(iterable.spliterator(), parallel);
    }

    <T> Stream<T> allEsm() {
        return asStream((Iterator<T>) esmModel.getResourceSet().getAllContents(), false);
    }

    private <T> Stream<T> allEsm(final Class<T> clazz) {
        return allEsm().filter(e -> clazz.isAssignableFrom(e.getClass())).map(e -> (T) e);
    }

}
