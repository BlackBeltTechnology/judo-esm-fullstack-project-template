package hu.blackbelt.judo.esm.fullstack.project.archetype;

import hu.blackbelt.judo.generator.commons.StaticMethodValueResolver;
import hu.blackbelt.judo.generator.commons.ThreadLocalContextHolder;
import hu.blackbelt.judo.generator.commons.annotations.ContextAccessor;
import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;

import java.util.Map;

/**
 * The handlebars context inaccessible in helpers / value resolvers
 * because there is no state for them. The ThreadLocal is used
 * to init variable values from template execution.
 */
@TemplateHelper
@ContextAccessor
public class StoredVariableHelper extends StaticMethodValueResolver {

    public static final String GENERATE_E2E_MODULE = "generateE2EModule";
    public static final String GENERATE_DOCKER_MODULE = "generateDockerModule";
    public static final String GENERATE_INTERCEPTOR_MODULE = "generateInterceptorModule";
    public static final String GENERATE_SCHEMA_MODULE = "generateSchemaModule";

    public static final String GENERATE_KARAF_MODULE = "generateKarafModule";

    public static final String GENERATE_LAUNCHER_MODULE = "generateLauncherModule";

    public static void bindContext(Map<String, ?> context) {
        ThreadLocalContextHolder.bindContext(context);
    }

    public static synchronized Boolean shouldGenerateE2EModule() {
        if (ThreadLocalContextHolder.getVariable(GENERATE_E2E_MODULE) == null) {
            return false;
        }
        return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_E2E_MODULE));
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
}
