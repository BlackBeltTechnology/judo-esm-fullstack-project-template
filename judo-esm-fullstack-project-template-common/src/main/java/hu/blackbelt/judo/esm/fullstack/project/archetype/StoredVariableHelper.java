package hu.blackbelt.judo.esm.fullstack.project.archetype;

import hu.blackbelt.judo.generator.commons.StaticMethodValueResolver;
import hu.blackbelt.judo.generator.commons.ThreadLocalContextHolder;
import hu.blackbelt.judo.generator.commons.annotations.ContextAccessor;
import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;

import java.util.Collection;
import java.util.Map;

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
    public static final String FRONTEND_TYPE = "frontendType";
    public static final String DEFAULT_FRONTEND = "defaultFrontend";
    public static final String BASE_URL = "baseUrl";
    public static final String AUTHENTICATION_URL = "authenticationUrl";
    public static final String SPECIFICATION_VERSION_NUMBER = "specificationVersionNumber";

    public static final String GENERATE_AGENT_CLI = "generateAgentCli";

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

    /**
     * Whether this project declares more than one frontend implementation. Surfaces that distinguish
     * between frontends — such as the landing page — only need to do so in that case, so a
     * single-frontend project keeps the output it had before frontend selection existed.
     *
     * @return {@code true} when more than one frontend implementation is declared
     */
    public static synchronized Boolean hasMultipleFrontends() {
        return EsmProjectHelper.resolveFrontendType((String) ThreadLocalContextHolder.getVariable(FRONTEND_TYPE))
                .size() > 1;
    }

    /**
     * The project's official frontend implementation: the {@code defaultFrontend} value when declared,
     * otherwise the first entry of the declared {@code frontendType} list.
     *
     * @return the official frontend implementation name
     * @throws IllegalArgumentException if the declared value is unknown or is not one of the declared frontend types
     */
    public static synchronized String getDefaultFrontend() {
        Collection<String> frontendTypes =
                EsmProjectHelper.resolveFrontendType((String) ThreadLocalContextHolder.getVariable(FRONTEND_TYPE));

        String declared = (String) ThreadLocalContextHolder.getVariable(DEFAULT_FRONTEND);
        if (declared == null || declared.trim().isEmpty()) {
            return frontendTypes.iterator().next();
        }

        String defaultFrontend = declared.trim();
        EsmProjectHelper.validateFrontendType(defaultFrontend);
        if (!frontendTypes.contains(defaultFrontend)) {
            throw new IllegalArgumentException("The 'defaultFrontend' value '" + defaultFrontend
                    + "' must be one of the declared 'frontendType' values: "
                    + String.join(", ", frontendTypes) + ".");
        }
        return defaultFrontend;
    }

    /**
     * Whether the given frontend implementation is the project's official frontend.
     *
     * @param frontendType a single frontend implementation name
     * @return {@code true} when it is the official frontend
     */
    public static synchronized Boolean isDefaultFrontend(String frontendType) {
        return getDefaultFrontend().equals(frontendType);
    }

    /**
     * Whether the React frontend is the one bound to the single-actor application root path. Only the
     * official frontend owns that path, so a second declared frontend keeps its own distinct path and
     * the deployment cannot start with two bundles claiming the root.
     *
     * @return {@code true} when the React frontend owns the root path
     */
    public static synchronized Boolean shouldReactFrontendOwnRootPath() {
        return shouldGenerateSingleActorApplication() && isDefaultFrontend(EsmProjectHelper.REACT_FRONTEND_TYPE);
    }

    /**
     * Whether the runtime frontend is the one bound to the single-actor application root path.
     *
     * @return {@code true} when the runtime frontend owns the root path
     */
    public static synchronized Boolean shouldRuntimeFrontendOwnRootPath() {
        return shouldGenerateSingleActorApplication() && isDefaultFrontend(EsmProjectHelper.RUNTIME_FRONTEND_TYPE);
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

    public static synchronized Boolean shouldGenerateAgentCli() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_AGENT_CLI) == null) {
            return false;
        }
        return Boolean.parseBoolean(
            (String) ThreadLocalContextHolder.getVariable(GENERATE_AGENT_CLI)
        );
    }
}
