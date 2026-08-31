package hu.blackbelt.judo.esm.fullstack.project.archetype;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The runtime actor is served by the same host that serves its backend API, so its
 * API base URL must resolve to that host. Defaulting to the project's configured
 * base URL makes every non-production deployment call a foreign backend.
 */
class RuntimeActorConfigTemplateTest {

    private static final String CONFIG_TEMPLATE = "/frontend-runtime/actor/src/config.ts.hbs";

    @Test
    void apiBaseUrlDefaultsToTheServingOrigin() throws IOException {
        String template = loadTemplate(CONFIG_TEMPLATE);

        assertTrue(template.contains("function servingOrigin()"),
                "the runtime actor config must derive an origin from the served document");
        assertTrue(template.contains("baseUrl: import.meta.env.VITE_API_DEFAULT_BASE_URL || servingOrigin()"),
                "the API base URL must default to the serving origin with an environment override");
        assertTrue(!template.contains("VITE_API_DEFAULT_BASE_URL || \"{{"),
                "the API base URL must not default to the project-configured host");
    }

    private static String loadTemplate(String path) throws IOException {
        try (InputStream input = RuntimeActorConfigTemplateTest.class.getResourceAsStream(path)) {
            assertNotNull(input, "Missing template resource: " + path);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
