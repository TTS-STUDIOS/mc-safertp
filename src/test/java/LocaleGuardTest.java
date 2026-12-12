import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class LocaleGuardTest {

    private static final Path SOURCES = Path.of("src", "main", "java");

    @Test
    @DisplayName("ningun numero que ve el jugador depende del idioma del sistema")
    void numbersDoNotFollowTheSystemLocale() throws IOException {
        List<String> culpables = new ArrayList<>();
        try (Stream<Path> files = Files.walk(SOURCES)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String codigo = Files.readString(p, StandardCharsets.UTF_8);
                if (codigo.contains("String.format(\"")) culpables.add(p.toString());
            }
        }
        assertTrue(culpables.isEmpty(),
            "String.format sin Locale (usa java.util.Locale.ROOT) en: " + culpables);
    }
}
