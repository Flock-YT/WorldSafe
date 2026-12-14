package me.lele.worldSafe.core;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class FeatureGuideTest {
    private static final Pattern GROUP = Pattern.compile("<summary>.*Minecraft ([0-9.]+)\\+.*");
    private static final Pattern FEATURE = Pattern.compile("- \\*\\*`(\\w+)`\\*\\* - .+");

    @ParameterizedTest
    @ValueSource(strings = {"README.md", "README_CN.md"})
    void everyFeatureAppearsOnceUnderItsMinimumVersion(String guide) throws IOException {
        Map<String, String> expected = new HashMap<>();
        FeatureCatalog.all().forEach((key, spec) -> expected.put(key, spec.getMinimumVersion().toString()));
        Map<String, String> actual = new HashMap<>();
        String version = null;
        for (String line : Files.readAllLines(Paths.get("..", guide))) {
            Matcher group = GROUP.matcher(line);
            if (group.matches()) {
                version = group.group(1);
            }
            if (line.equals("</details>")) {
                version = null;
            }
            Matcher feature = FEATURE.matcher(line);
            if (feature.matches()) {
                String key = feature.group(1);
                assertNotNull(version, guide + " missing group for " + key);
                assertNull(actual.put(key, version), guide + " duplicate " + key);
            }
        }
        assertEquals(expected, actual, guide);
    }
}
