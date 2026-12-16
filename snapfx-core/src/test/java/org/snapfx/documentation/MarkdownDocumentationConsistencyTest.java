package org.snapfx.documentation;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;

class MarkdownDocumentationConsistencyTest {
    private static final List<String> STATUS_DOCS = List.of("STATUS.md", "DONE.md", "ROADMAP.md", "CHANGELOG.md");
    private static final Path PROJECT_ROOT = locateProjectRoot();

    private static final List<String> MOJIBAKE_MARKERS = List.of(
        "\u00E2\u0153",  // "âœ"
        "\u00F0\u0178",  // "ðŸ"
        "\u00E2\u0161",  // "âš"
        "\u00E2\u2020",  // "â†"
        "\u00C3\u00A2",  // "Ã¢"
        "\u00C3\u00B0",  // "Ã°"
        "\u00C3\u00AF",  // "Ã¯"
        "\u00EF\u00BF\u00BD", // "ï¿½"
        "\uFFFD"
    );

    @Test
    void testStatusDocumentationContainsNoKnownMojibakeMarkers() throws IOException {
        for (String fileName : STATUS_DOCS) {
            String content = Files.readString(PROJECT_ROOT.resolve(fileName), StandardCharsets.UTF_8);
            for (String marker : MOJIBAKE_MARKERS) {
                assertFalse(
                    content.contains(marker),
                    () -> fileName + " contains mojibake marker: " + marker
                );
            }
        }
    }

    private static Path locateProjectRoot() {
        Path current = Path.of("").toAbsolutePath().normalize();
        while (current != null) {
            if (Files.exists(current.resolve("settings.gradle.kts"))
                && Files.exists(current.resolve("README.md"))
                && Files.exists(current.resolve("ROADMAP.md"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate repository root for markdown documentation tests.");
    }
}
