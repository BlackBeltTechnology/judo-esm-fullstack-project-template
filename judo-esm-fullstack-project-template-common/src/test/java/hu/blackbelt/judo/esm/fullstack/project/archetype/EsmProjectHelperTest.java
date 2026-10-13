package hu.blackbelt.judo.esm.fullstack.project.archetype;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EsmProjectHelperTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"agent-docs", "backend"})
    void docLinkAlwaysReturnsPlainMarkdownLink(String context) {
        assertEquals("[Guide](./guide.md)", EsmProjectHelper.docLink("./guide.md", "Guide", context));
    }

    @Test
    void docLinkKeepsCrossDirectoryLinkAsLink() {
        assertEquals("[Frontend](../frontend/README.md)",
                EsmProjectHelper.docLink("../frontend/README.md", "Frontend", "backend"));
    }

    @Test
    void docLinkNeverRewritesReadmeToSkill() {
        assertEquals("[Hub](./README.md)", EsmProjectHelper.docLink("./README.md", "Hub", "backend"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"agent-docs", "backend"})
    void localHubLinkAlwaysPointsAtReadme(String context) {
        assertEquals("[Hub](./README.md)", EsmProjectHelper.localHubLink("Hub", context));
    }
}
