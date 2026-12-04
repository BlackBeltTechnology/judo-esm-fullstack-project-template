package hu.blackbelt.judo.esm.fullstack.project.archetype;

import hu.blackbelt.judo.generator.commons.StaticMethodValueResolver;
import hu.blackbelt.judo.generator.commons.ThreadLocalContextHolder;
import hu.blackbelt.judo.generator.commons.annotations.ContextAccessor;
import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;

import java.util.ArrayList;
import java.util.Arrays;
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
    public static final String BASE_URL = "baseUrl";
    public static final String AUTHENTICATION_URL = "authenticationUrl";
    public static final String SPECIFICATION_VERSION_NUMBER = "specificationVersionNumber";

    public static final String GENERATE_AGENT_CLI = "generateAgentCli";

    /** Pipeline layout switch (master change adopt-yaml-pipeline, D1). */
    public static final String USE_PIPELINE = "usePipeline";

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
}
