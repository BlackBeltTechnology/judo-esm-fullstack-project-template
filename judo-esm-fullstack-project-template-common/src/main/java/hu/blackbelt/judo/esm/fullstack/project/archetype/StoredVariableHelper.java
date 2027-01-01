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
    /**
     * What runs the application (JNG-6055): {@code karaf} (default) or {@code guice}, the standalone Java process of
     * {@code judo-platform-standalone}. A project has one target at a time.
     */
    public static final String TARGET_PLATFORM = "targetPlatform";
    public static final String TARGET_PLATFORM_KARAF = "karaf";
    public static final String TARGET_PLATFORM_GUICE = "guice";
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

    /**
     * Opt-in custom frontend of the ESM {@code web-root} module (change project-local-toolchain, master D7): the
     * directory relative to {@code application/}; empty/unset = off. {@code customFrontendDist} is its build output
     * relative to that directory (default {@code dist}); ignored while the custom frontend is off.
     */
    public static final String CUSTOM_FRONTEND_DIR = "customFrontendDir";
    public static final String CUSTOM_FRONTEND_DIST = "customFrontendDist";

    /** Toolchain parameters (change project-local-toolchain, master D1/D4/D6); one default each, defined here only. */
    public static final String MAVEN_VERSION = "mavenVersion";
    public static final String MAVEN_REPO_URL = "mavenRepoUrl";
    public static final String NODE_VERSION = "nodeVersion";
    public static final String PNPM_VERSION = "pnpmVersion";
    public static final String SDKMAN_JAVA = "sdkmanJava";
    public static final String SDKMAN_MVND = "sdkmanMvnd";

    public static final String DEFAULT_MAVEN_VERSION = "3.9.10";
    public static final String DEFAULT_MAVEN_REPO_URL = "https://repo.maven.apache.org/maven2";
    public static final String DEFAULT_NODE_VERSION = "24.13.1";
    public static final String DEFAULT_PNPM_VERSION = "10.15.0";
    public static final String DEFAULT_FRONTEND_PLUGIN_VERSION = "1.12.1";
    public static final String DEFAULT_SDKMAN_JAVA = "21.0.7-zulu";
    public static final String DEFAULT_SDKMAN_MVND = "1.0.2";
    public static final String DEFAULT_CUSTOM_FRONTEND_DIST = "dist";

    /** Directories of {@code application/} the templates generate: a custom frontend must not lie in or equal them. */
    static final List<String> GENERATED_APPLICATION_DIRECTORIES = List.of("model", "sdk", "internal", "rest", "app",
            "interceptors", "schema", "docker", "karaf-features", "karaf-offline", "keycloak-theme", "launcher",
            "integration-test", "frontend-react", "e2e", "web-root", "generator-overrides");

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

    /**
     * Whether the application runs without Karaf ({@code targetPlatform=guice}). The message of an invalid value is logged
     * at ERROR first, because the engine rethrows a failed template expression without its cause.
     */
    public static synchronized Boolean isStandaloneTarget() {
        Object value = ThreadLocalContextHolder.getVariable(TARGET_PLATFORM);
        String target = value == null ? "" : String.valueOf(value).trim();
        if (target.isEmpty() || TARGET_PLATFORM_KARAF.equals(target)) {
            return false;
        }
        String problem = null;
        if (!TARGET_PLATFORM_GUICE.equals(target)) {
            problem = "Invalid " + TARGET_PLATFORM + ": '" + target + "' (supported: " + TARGET_PLATFORM_KARAF + ", " + TARGET_PLATFORM_GUICE + ")";
        } else if (ThreadLocalContextHolder.getVariable(GENERATE_GUICE_MODULES) != null
                && !Boolean.parseBoolean(String.valueOf(ThreadLocalContextHolder.getVariable(GENERATE_GUICE_MODULES)))) {
            problem = TARGET_PLATFORM + "=" + TARGET_PLATFORM_GUICE + " needs the Guice modules, but " + GENERATE_GUICE_MODULES + "=" + ThreadLocalContextHolder.getVariable(GENERATE_GUICE_MODULES);
        }
        if (problem != null) {
            LOG.error(problem);
            throw new IllegalArgumentException(problem);
        }
        return true;
    }

    /** The Karaf modules; never generated for the standalone target, whatever {@code generateKarafModule} says. */
    public static synchronized Boolean shouldGenerateKarafModule() {
        if (isStandaloneTarget()) {
            return false;
        }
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
        validateCustomFrontend();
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
        validateCustomFrontend();
        if (shouldGenerateSingleActorApplication()) {
            return false;
        }
        if (ThreadLocalContextHolder.getVariable(GENERATE_WEBROOT_MODULE) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_WEBROOT_MODULE));
    }

    /** The default web-root content (bootstrap, index page, ...): off while a custom frontend is configured. */
    public static synchronized Boolean shouldGenerateDefaultWebrootContent() {
        validateCustomFrontend();
        if (!shouldGenerateWebrootModule()) {
            return false;
        }
        if (isCustomFrontendConfigured()) {
            return false;
        }
        if (ThreadLocalContextHolder.getVariable(GENERATE_DEFAULT_WEBROOT_CONTENT) == null) {
            return true;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_DEFAULT_WEBROOT_CONTENT));
    }

    // ---------- custom frontend of the web-root module (master D7) ----------

    private static String variable(String name) {
        Object value = ThreadLocalContextHolder.getVariable(name);
        return value == null ? null : String.valueOf(value);
    }

    /** {@code customFrontendDir} is set (non-empty, also when blank: that is rejected by the validation). */
    private static boolean isCustomFrontendConfigured() {
        String dir = variable(CUSTOM_FRONTEND_DIR);
        return dir != null && !dir.isEmpty();
    }

    /**
     * Whether the {@code web-root} module builds a custom frontend ({@code customFrontendDir} set). Validated like every
     * web-root accessor. For SpEL conditions and templates.
     */
    public static synchronized Boolean shouldUseCustomFrontend() {
        validateCustomFrontend();
        return isCustomFrontendConfigured();
    }

    /** The validated {@code customFrontendDir} (relative to {@code application/}, no trailing slash); {@code ""} when off. */
    public static synchronized String customFrontendDirectory() {
        validateCustomFrontend();
        return isCustomFrontendConfigured() ? normalisePath(variable(CUSTOM_FRONTEND_DIR)) : "";
    }

    /** The validated {@code customFrontendDist} (relative to the custom frontend); {@code dist} when unset or off. */
    public static synchronized String customFrontendDistDirectory() {
        validateCustomFrontend();
        String dist = variable(CUSTOM_FRONTEND_DIST);
        if (!isCustomFrontendConfigured() || dist == null || dist.isEmpty()) {
            return DEFAULT_CUSTOM_FRONTEND_DIST;
        }
        return normalisePath(dist);
    }

    private static String normalisePath(String value) {
        String path = value.trim();
        while (path.endsWith("/") && path.length() > 1) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }

    /** Why a relative path parameter is not acceptable, or {@code null}. */
    private static String pathProblem(String value, boolean checkGeneratedDirectories) {
        String path = value.trim();
        if (path.isEmpty()) {
            return "is blank";
        }
        if (path.startsWith("/") || path.startsWith("~") || path.matches("^[A-Za-z]:.*")) {
            return "must be relative, not absolute or drive-qualified";
        }
        if (path.contains("\\")) {
            return "must not contain a backslash (use '/')";
        }
        String normalised = normalisePath(path);
        for (String segment : normalised.split("/", -1)) {
            if (segment.equals("..")) {
                return "must not contain '..'";
            }
            if (segment.isEmpty() || segment.equals(".")) {
                return "must be a plain relative path without empty or '.' segments";
            }
        }
        if (checkGeneratedDirectories) {
            String first = normalised.split("/", -1)[0];
            if (GENERATED_APPLICATION_DIRECTORIES.contains(first) || ("standalone".equals(first) && isStandaloneTarget())) {
                return "must not lie in or equal the generated directory '" + first + "'";
            }
        }
        return null;
    }

    /**
     * The shared validation of the custom frontend settings, run first by every web-root / single-actor accessor
     * (templates render concurrently and several evaluate those accessors, so whichever evaluates first throws the same
     * message). Only when {@code customFrontendDir} is non-empty: it must not be combined with
     * {@code generateSingleActorApplication=true}, {@code generateWebrootModule=false} or an explicit
     * {@code generateWebrootContent=true}, and both path parameters must be plain relative paths. The message is
     * logged at ERROR first, because the engine rethrows a failed template expression without its cause.
     */
    private static void validateCustomFrontend() {
        if (!isCustomFrontendConfigured()) {
            return;
        }
        List<String> problems = new ArrayList<>();
        String dir = variable(CUSTOM_FRONTEND_DIR);
        if (Boolean.parseBoolean(variable(GENERATE_SINGLE_ACTOR_APPLICATION))) {
            problems.add(CUSTOM_FRONTEND_DIR + " cannot be combined with " + GENERATE_SINGLE_ACTOR_APPLICATION
                    + "=true: the single actor application has no web-root module");
        }
        String webrootModule = variable(GENERATE_WEBROOT_MODULE);
        if (webrootModule != null && !Boolean.parseBoolean(webrootModule)) {
            problems.add(CUSTOM_FRONTEND_DIR + " needs the web-root module, but " + GENERATE_WEBROOT_MODULE
                    + "=false");
        }
        if (Boolean.parseBoolean(variable(GENERATE_DEFAULT_WEBROOT_CONTENT))) {
            problems.add(CUSTOM_FRONTEND_DIR + " replaces the default web-root content, but "
                    + GENERATE_DEFAULT_WEBROOT_CONTENT + "=true");
        }
        String dirProblem = pathProblem(dir, true);
        if (dirProblem != null) {
            problems.add(CUSTOM_FRONTEND_DIR + "='" + dir + "' " + dirProblem);
        }
        String dist = variable(CUSTOM_FRONTEND_DIST);
        if (dist != null && !dist.isEmpty()) {
            String distProblem = pathProblem(dist, false);
            if (distProblem != null) {
                problems.add(CUSTOM_FRONTEND_DIST + "='" + dist + "' " + distProblem);
            }
        }
        if (!problems.isEmpty()) {
            String message = "Invalid custom frontend settings: " + String.join("; ", problems);
            LOG.error(message);
            throw new IllegalArgumentException(message);
        }
    }

    // ---------- toolchain defaults and parameters (master D1/D4/D6) ----------

    private static String parameterOrDefault(String name, String defaultValue) {
        String value = variable(name);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    /** Maven version the generated wrapper downloads: {@code mavenVersion}, default {@value #DEFAULT_MAVEN_VERSION}. */
    public static synchronized String toolchainMavenVersion() {
        return parameterOrDefault(MAVEN_VERSION, DEFAULT_MAVEN_VERSION);
    }

    /** Repository the wrapper downloads Maven from: {@code mavenRepoUrl} without trailing slash, default Maven Central. */
    public static synchronized String toolchainMavenRepoUrl() {
        String url = parameterOrDefault(MAVEN_REPO_URL, DEFAULT_MAVEN_REPO_URL);
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    /** Node version of every generated pin: {@code nodeVersion}, default {@value #DEFAULT_NODE_VERSION}. */
    public static synchronized String toolchainNodeVersion() {
        return parameterOrDefault(NODE_VERSION, DEFAULT_NODE_VERSION);
    }

    /** pnpm version of every generated pin: {@code pnpmVersion}, default {@value #DEFAULT_PNPM_VERSION}. */
    public static synchronized String toolchainPnpmVersion() {
        return parameterOrDefault(PNPM_VERSION, DEFAULT_PNPM_VERSION);
    }

    /** The frontend-maven-plugin version used by every pom and by {@code pnpmw} (one literal, defined here). */
    public static synchronized String toolchainFrontendPluginVersion() {
        return DEFAULT_FRONTEND_PLUGIN_VERSION;
    }

    /** JDK pinned in {@code .sdkmanrc}: {@code sdkmanJava}, default {@value #DEFAULT_SDKMAN_JAVA}. */
    public static synchronized String toolchainSdkmanJava() {
        return parameterOrDefault(SDKMAN_JAVA, DEFAULT_SDKMAN_JAVA);
    }

    /** mvnd pinned in {@code .sdkmanrc}: {@code sdkmanMvnd}, default {@value #DEFAULT_SDKMAN_MVND}. */
    public static synchronized String toolchainSdkmanMvnd() {
        return parameterOrDefault(SDKMAN_MVND, DEFAULT_SDKMAN_MVND);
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
