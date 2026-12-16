package hu.blackbelt.judo.esm.fullstack.project.archetype;

import hu.blackbelt.judo.generator.commons.StaticMethodValueResolver;
import hu.blackbelt.judo.generator.commons.ThreadLocalContextHolder;
import hu.blackbelt.judo.generator.commons.annotations.ContextAccessor;
import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;
import hu.blackbelt.judo.meta.esm.accesspoint.ActorKind;
import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.resource.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The handlebars context inaccessible in helpers / value resolvers
 * because there is no state for them. The ThreadLocal is used
 * to init variable values from template execution.
 */
@TemplateHelper
@ContextAccessor
public class StoredVariableHelper extends StaticMethodValueResolver {
    public static final String GENERATE_MODEL_MODULE = "generateModelModule";
    public static final String GENERATE_SDK_MODULE = "generateSdkModule";
    public static final String GENERATE_APPLICATION_MODULE = "generateApplicationModule";
    public static final String GENERATE_REST_MODULE = "generateRestModule";
    public static final String GENERATE_INTERNAL_MODULE = "generateInternalModule";
    /** Guice DAO modules in the internal SDK (JNG-6467, change backport-rackinspect-generic-fixes D5). */
    public static final String GENERATE_GUICE_MODULES = "generateGuiceModules";
    public static final String GENERATE_FRONTEND_MODULE = "generateFrontendModule";
    public static final String GENERATE_E2E_MODULE = "generateE2eModule";

    public static final String GENERATE_INTEGRATION_TEST_MODULE = "generateIntegrationTestModule";
    public static final String GENERATE_DOCKER_MODULE = "generateDockerModule";
    public static final String GENERATE_INTERCEPTOR_MODULE = "generateInterceptorModule";
    public static final String GENERATE_SCHEMA_MODULE = "generateSchemaModule";
    public static final String GENERATE_KEYCLOAK_THEME = "generateKeycloakTheme";
    public static final String GENERATE_KARAF_MODULE = "generateKarafModule";
    public static final String GENERATE_LAUNCHER_MODULE = "generateLauncherModule";
    public static final String GENERATE_SINGLE_ACTOR_APPLICATION = "generateSingleActorApplication";
    public static final String GENERATE_WEBROOT_MODULE = "generateWebrootModule";
    public static final String GENERATE_DEFAULT_WEBROOT_CONTENT = "generateWebrootContent";
    public static final String GENERATE_OPEN_API_ANNOTATIONS = "generateOpenApiAnnotations";
    public static final String FRONTEND_TYPE = "frontendType";
    public static final String BASE_URL = "baseUrl";
    public static final String AUTHENTICATION_URL = "authenticationUrl";
    public static final String SPECIFICATION_VERSION_NUMBER = "specificationVersionNumber";

    public static final String GENERATE_AGENT_CLI = "generateAgentCli";

    /** Pipeline layout switch (master change adopt-yaml-pipeline, D1). */
    public static final String USE_PIPELINE = "usePipeline";

    /** Comma-separated fully qualified names of the SYSTEM actors that get a frontend (JNG-6466, design D3). */
    public static final String SYSTEM_ACTOR_FRONTENDS = "systemActorFrontends";

    private static final Logger LOG = LoggerFactory.getLogger(StoredVariableHelper.class);

    static final String DEFAULT_DIALECT = "hsqldb";
    static final String DEFAULT_PIPELINE_OVERRIDE_DIRECTORY = "../frontend-react/generator-overrides";

    public static void bindContext(Map<String, ?> context) {
        ThreadLocalContextHolder.bindContext(context);
    }

    public static synchronized Boolean shouldGenerateE2EModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_E2E_MODULE) == null) {
            return false;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_E2E_MODULE));
    }

    public static synchronized Boolean shouldGenerateIntegrationTestModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_INTEGRATION_TEST_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_INTEGRATION_TEST_MODULE));
    }

    public static synchronized Boolean shouldGenerateDockerModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_DOCKER_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_DOCKER_MODULE));
    }

    public static synchronized Boolean shouldGenerateInterceptorModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_INTERCEPTOR_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_INTERCEPTOR_MODULE));
    }

    public static synchronized Boolean shouldGenerateSchemaModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_SCHEMA_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_SCHEMA_MODULE));
    }

    public static synchronized Boolean shouldGenerateKeycloakTheme() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_KEYCLOAK_THEME) == null) {
            return false;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_KEYCLOAK_THEME));
    }

    public static synchronized Boolean shouldGenerateKarafModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_KARAF_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_KARAF_MODULE));
    }

    public static synchronized Boolean shouldGenerateLauncherModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_LAUNCHER_MODULE) == null) {
            return false;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_LAUNCHER_MODULE));
    }

    public static synchronized Boolean shouldGenerateModelModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_MODEL_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_MODEL_MODULE));
    }

    public static synchronized Boolean shouldGenerateSdkModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_SDK_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_SDK_MODULE));
    }

    public static synchronized Boolean shouldGenerateApplicationModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_APPLICATION_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_APPLICATION_MODULE));
    }

    public static synchronized Boolean shouldGenerateRestModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_REST_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_REST_MODULE));
    }

    public static synchronized Boolean shouldGenerateInternalModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_INTERNAL_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_INTERNAL_MODULE));
    }

    /**
     * Whether the internal SDK generation also produces the Guice DAO modules ({@code judo-psm-generator-sdk-core-guice}).
     * Default {@code true}; always {@code false} without the internal module.
     */
    public static synchronized Boolean shouldGenerateGuiceModules() {
        if (!shouldGenerateInternalModule()) {
            return false;
        }
        if (ThreadLocalContextHolder.getVariable(GENERATE_GUICE_MODULES) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_GUICE_MODULES));
    }

    public static synchronized Boolean shouldGenerateFrontendModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_FRONTEND_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_FRONTEND_MODULE));
    }

    public static synchronized Boolean shouldGenerateSingleActorApplication() {
            if (ThreadLocalContextHolder.getVariable(GENERATE_WEBROOT_MODULE) != null &&
                Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_DEFAULT_WEBROOT_CONTENT))) {
            throw new IllegalArgumentException("Do not use 'generateSingleActorApplication' with 'generateWebrootModule'");
        }

        if (ThreadLocalContextHolder.getVariable(GENERATE_SINGLE_ACTOR_APPLICATION) == null) {
            return false;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_SINGLE_ACTOR_APPLICATION));
    }

    public static synchronized Boolean shouldGenerateWebrootModule() {
        if (shouldGenerateSingleActorApplication()) {
            return false;
        }
        if (ThreadLocalContextHolder.getVariable(GENERATE_WEBROOT_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_WEBROOT_MODULE));
    }

    public static synchronized Boolean shouldGenerateDefaultWebrootContent() {
        if (!shouldGenerateWebrootModule()) {
            return false;
        }
        if (ThreadLocalContextHolder.getVariable(GENERATE_DEFAULT_WEBROOT_CONTENT) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_DEFAULT_WEBROOT_CONTENT));
    }

    public static synchronized Boolean isGenerateOpenApiAnnotations() {
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_OPEN_API_ANNOTATIONS));
    }

    /**
     * The declared frontend implementations, resolved from the {@code frontendType} context variable.
     *
     * @return the declared implementations, in declaration order
     */
    public static synchronized Collection<String> frontendTypes() {
        return EsmProjectHelper.resolveFrontendType((String) ThreadLocalContextHolder.getVariable(FRONTEND_TYPE));
    }

    /**
     * Whether the classic generated React frontend is generated: it must be declared and frontend generation
     * must be enabled.
     *
     * @return {@code true} when the React frontend is generated
     */
    public static synchronized Boolean shouldGenerateReactFrontend() {
        return shouldGenerateFrontendModule() && frontendTypes().contains(EsmProjectHelper.REACT_FRONTEND_TYPE);
    }

    /**
     * Whether the model-driven runtime frontend is generated: it must be declared and frontend generation
     * must be enabled. It is never enabled implicitly.
     *
     * @return {@code true} when the runtime frontend is generated
     */
    public static synchronized Boolean shouldGenerateRuntimeFrontend() {
        return shouldGenerateFrontendModule() && frontendTypes().contains(EsmProjectHelper.RUNTIME_FRONTEND_TYPE);
    }

    public static synchronized String getBaseUrl() {
        return (String) ThreadLocalContextHolder.getVariable(BASE_URL);
    }

    public static synchronized String getAuthenticationUrl() {
        return (String) ThreadLocalContextHolder.getVariable(AUTHENTICATION_URL);
    }

    public static synchronized String getSpecificationVersionNumber() {
        return (String) ThreadLocalContextHolder.getVariable(SPECIFICATION_VERSION_NUMBER);
    }

    /**
     * Whether the generated project builds models and runs the code generators in one
     * {@code judo-pipeline-maven-plugin:execute} run (application/model/pipeline.yaml). Default {@code true};
     * always {@code false} without the model module, which hosts the pipeline run.
     */
    public static synchronized Boolean shouldUsePipeline() {
        if (!shouldGenerateModelModule()) {
            return false;
        }
        if (ThreadLocalContextHolder.getVariable(USE_PIPELINE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(USE_PIPELINE));
    }

    /**
     * The {@code sqlDialects} parameter as a list: split on {@code ,}, trimmed, empty entries dropped, order kept;
     * {@code [hsqldb]} (today's {@code dialectList} default) when nothing is left.
     */
    public static List<String> dialects(String sqlDialects) {
        List<String> result = sqlDialects == null ? new ArrayList<>() : Arrays.stream(sqlDialects.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
        return result.isEmpty() ? List.of(DEFAULT_DIALECT) : result;
    }

    /**
     * The frontend override directory seen from application/model (where pipeline.yaml paths resolve). Only a plain
     * path relative to frontend-react is taken over; blank, absolute or Maven-expression values
     * (e.g. {@code ${project.parent.basedir}/...}, which do not resolve in the model module) give the default
     * {@code ../frontend-react/generator-overrides}.
     */
    public static String pipelineOverrideDirectory(String overrideDirectory) {
        if (overrideDirectory == null) {
            return DEFAULT_PIPELINE_OVERRIDE_DIRECTORY;
        }
        String value = overrideDirectory.trim();
        if (value.isEmpty() || value.contains("${") || value.startsWith("/") || value.startsWith("~")
                || value.contains("\\") || value.matches("^[A-Za-z]:.*")) {
            return DEFAULT_PIPELINE_OVERRIDE_DIRECTORY;
        }
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return "../frontend-react/" + value;
    }

    public static synchronized Boolean shouldGenerateAgentCli() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_AGENT_CLI) == null) {
            return false;
        }
        return Boolean.parseBoolean(
            (String) ThreadLocalContextHolder.getVariable(GENERATE_AGENT_CLI)
        );
    }

    /**
     * A {@code systemActorFrontends} value as a list: split on {@code ,}, trimmed, empty entries dropped,
     * duplicates collapsed, first-seen order kept. Pure.
     */
    public static List<String> parseSystemActorFrontends(String systemActorFrontends) {
        if (systemActorFrontends == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.stream(systemActorFrontends.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new)));
    }

    /** The {@code systemActorFrontends} generator parameter as a list ({@code []} when unset). Pure. */
    public static synchronized List<String> systemActorFrontends() {
        return parseSystemActorFrontends((String) ThreadLocalContextHolder.getVariable(SYSTEM_ACTOR_FRONTENDS));
    }

    /**
     * Whether the actor gets frontend-side artifacts: any {@code HUMAN} actor, and a {@code SYSTEM} actor only when
     * its fully qualified name is listed in {@code systemActorFrontends}. Pure: never throws (the template engine
     * renders every Handlebars template, also those whose condition is false); validation of the list is
     * {@link #systemActorFrontendsValid(Model)}.
     */
    public static Boolean isFrontendActor(ActorType actorType) {
        if (actorType == null) {
            return false;
        }
        return actorType.getKind() != ActorKind.SYSTEM || systemActorFrontends().contains(actorType.getFQName());
    }

    /** The frontend actors of the collection, input order kept. Pure; {@code null} gives an empty list. */
    public static List<ActorType> frontendActorTypes(Collection<? extends ActorType> actorTypes) {
        if (actorTypes == null) {
            return new ArrayList<>();
        }
        return actorTypes.stream()
                .filter(StoredVariableHelper::isFrontendActor)
                .collect(Collectors.toList());
    }

    /**
     * Model-level: {@code false} only when the model has at least one {@code SYSTEM} actor and no frontend actor.
     * Decided on all actor types of the model's ResourceSet (never on the {@code actors}-filtered subset a template
     * gets), so a run limited to one actor cannot switch the frontend/e2e aggregators off. A model without any
     * actor keeps today's output ({@code true}). Pure: never throws.
     */
    public static Boolean hasFrontendActors(Model model) {
        List<ActorType> actors = allActorTypes(model);
        boolean hasSystemActor = actors.stream().anyMatch(a -> a.getKind() == ActorKind.SYSTEM);
        return !hasSystemActor || actors.stream().anyMatch(StoredVariableHelper::isFrontendActor);
    }

    /**
     * Validating gate, for SpEL {@code conditionExpression}s only (after the module flag): {@code true} when every
     * {@code systemActorFrontends} entry is the fully qualified name of a {@code SYSTEM} actor among all actor types
     * of the model's ResourceSet; otherwise throws {@link IllegalArgumentException} naming the offending entries and
     * listing the model's SYSTEM actors. The message is logged at ERROR first because the engine rethrows a failed
     * condition without its cause. No caching: the result depends on a generator parameter.
     */
    public static Boolean systemActorFrontendsValid(Model model) {
        List<String> listed = systemActorFrontends();
        if (listed.isEmpty()) {
            return true;
        }
        List<String> systemActors = allActorTypes(model).stream()
                .filter(a -> a.getKind() == ActorKind.SYSTEM)
                .map(ActorType::getFQName)
                .collect(Collectors.toList());
        List<String> invalid = listed.stream().filter(e -> !systemActors.contains(e)).collect(Collectors.toList());
        if (invalid.isEmpty()) {
            return true;
        }
        String message = SYSTEM_ACTOR_FRONTENDS + " names " + invalid.stream().collect(Collectors.joining(", ", "[", "]"))
                + ", which "
                + (invalid.size() == 1 ? "is not a SYSTEM actor" : "are not SYSTEM actors")
                + " of the model. SYSTEM actors of the model: " + systemActors;
        LOG.error(message);
        throw new IllegalArgumentException(message);
    }

    /** All actor types of the model's ResourceSet (or its resource / its own content when detached). */
    private static List<ActorType> allActorTypes(Model model) {
        if (model == null) {
            return new ArrayList<>();
        }
        Iterator<? extends Notifier> contents;
        Resource resource = model.eResource();
        if (resource == null) {
            contents = model.eAllContents();
        } else if (resource.getResourceSet() != null) {
            contents = resource.getResourceSet().getAllContents();
        } else {
            contents = resource.getAllContents();
        }
        List<ActorType> result = new ArrayList<>();
        while (contents.hasNext()) {
            Notifier next = contents.next();
            if (next instanceof ActorType) {
                result.add((ActorType) next);
            }
        }
        return result;
    }
}
