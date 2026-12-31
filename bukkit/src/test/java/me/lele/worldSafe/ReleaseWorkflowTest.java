package me.lele.worldSafe;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ReleaseWorkflowTest {
    @TempDir
    Path temporary;

    @Test
    void invalidReleaseInputsCannotInvokeGitHub() throws Exception {
        assertNotEquals(0, runRelease("../bad", temporary, digest(new byte[0])));
        assertFalse(Files.exists(temporary.resolve("gh-args")));
        assertNotEquals(0, runRelease("1.2.3", temporary, "invalid"));
        assertFalse(Files.exists(temporary.resolve("gh-args")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"bash", "/bin/bash"})
    void releaseChannelsAndArtifactDigestAreCheckedBeforeCallingGitHub(String shell) throws Exception {
        for (String version : Arrays.asList("2026.12.31", "2026.12.31.2", "2026.12.31-beta.1",
                "2026.12.31-alpha.1", "2026.12.31-rc.1",
                "1.2.3-SNAPSHOT", "1.2.3-preview.1")) {
            Path dir = Files.createDirectory(temporary.resolve(version));
            String artifact = "WorldSafe-bukkit-" + version + ".jar";
            byte[] bytes = "verified build".getBytes(StandardCharsets.UTF_8);
            Files.write(dir.resolve(artifact), bytes);
            String digest = digest(bytes);
            prepareFabric(dir, version);
            assertEquals(0, runRelease(shell, version, dir, digest), shell + " / " + version + ":\n"
                    + new String(Files.readAllBytes(dir.resolve("process.log")), StandardCharsets.UTF_8));
            List<String> args = Files.readAllLines(dir.resolve("gh-args"), StandardCharsets.UTF_8);
            assertEquals(Arrays.asList("release", "create", "v" + version, artifact,
                    "WorldSafe-fabric-" + version + ".jar", "--target"), args.subList(0, 6));
            assertTrue(args.stream().noneMatch(arg -> arg.endsWith(".sha256") || arg.endsWith(".json")));
            assertEquals("0123456789abcdef0123456789abcdef01234567", args.get(args.indexOf("--target") + 1));
            boolean prerelease = version.contains("-");
            assertEquals(prerelease, args.contains("--prerelease"));
            assertEquals(prerelease, args.contains("--latest=false"));
            assertEquals(!prerelease, args.contains("--latest"));
            assertTrue(args.contains("--notes-file"));
            assertFalse(args.contains("--generate-notes"));
            String notes = new String(Files.readAllBytes(dir.resolve("body")), StandardCharsets.UTF_8);
            assertTrue(notes.startsWith("更新 " + version));
            assertTrue(notes.contains("/test/WorldSafe/compare/v1.2.2...v" + version + ")"));

            Path changelog = dir.resolve("changelog/" + version + ".md");
            Files.delete(dir.resolve("gh-args"));
            writeText(changelog, "  \n");
            assertNotEquals(0, runRelease(shell, version, dir, digest));
            Files.delete(changelog);
            assertNotEquals(0, runRelease(shell, version, dir, digest));
            assertFalse(Files.exists(dir.resolve("gh-args")));
            prepareFabric(dir, version);

            Files.write(dir.resolve(artifact), "tampered".getBytes(StandardCharsets.UTF_8));
            assertNotEquals(0, runRelease(shell, version, dir, digest));
            assertFalse(Files.exists(dir.resolve("gh-args")));
            Files.delete(dir.resolve(artifact));
            assertNotEquals(0, runRelease(version, dir, digest));
            assertFalse(Files.exists(dir.resolve("gh-args")));
        }
    }

    @Test
    void fabricDigestAndAcceptanceReportMustMatchBeforePublishing() throws Exception {
        String version = "1.2.3";
        String artifact = "WorldSafe-bukkit-" + version + ".jar";
        byte[] bytes = "verified build".getBytes(StandardCharsets.UTF_8);
        String digest = digest(bytes);
        Files.write(temporary.resolve(artifact), bytes);
        prepareFabric(temporary, version);
        Path fabric = temporary.resolve("WorldSafe-fabric-" + version + ".jar");
        Files.write(fabric, "tampered".getBytes(StandardCharsets.UTF_8));
        assertNotEquals(0, runRelease(version, temporary, digest));
        assertFalse(Files.exists(temporary.resolve("gh-args")));
        prepareFabric(temporary, version);
        Path report = temporary.resolve("code-report.json");
        Files.write(report, "{\"scope\":\"code\",\"passed\":false}".getBytes(StandardCharsets.UTF_8));
        assertNotEquals(0, runRelease(version, temporary, digest));
        assertFalse(Files.exists(temporary.resolve("gh-args")));
        Files.delete(report);
        assertNotEquals(0, runRelease(version, temporary, digest));
        assertFalse(Files.exists(temporary.resolve("gh-args")));
    }

    @Test
    void releaseRequiresVerifiedArtifactsFromBothPlatforms() throws Exception {
        Map<?, ?> workflow = yaml(".github/workflows/build-and-release.yml");
        Map<?, ?> triggers = map(workflow.containsKey("on") ? workflow.get("on") : workflow.get(Boolean.TRUE));
        Map<?, ?> inputs = map(map(triggers.get("workflow_dispatch")).get("inputs"));
        assertEquals(false, map(inputs.get("release")).get("default"));
        Map<?, ?> jobs = map(workflow.get("jobs"));
        Map<?, ?> release = map(jobs.get("release"));
        assertEquals(Arrays.asList("detect-version", "bukkit", "fabric"), release.get("needs"));
        assertEquals("needs.detect-version.outputs.should_release == 'true'", release.get("if"));
        assertEquals("write", map(release.get("permissions")).get("contents"));
        assertEquals("read", map(workflow.get("permissions")).get("contents"));
        List<?> detection = (List<?>) map(jobs.get("detect-version")).get("steps");
        Map<?, ?> detector = detection.stream().map(step -> map(step))
                .filter(step -> "version".equals(step.get("id"))).findFirst().orElseThrow(AssertionError::new);
        assertEquals("python3 scripts/detect-release.py", detector.get("run"));
        assertTrue(detection.stream().map(step -> map(step)).anyMatch(step ->
                "python3 scripts/calver.py --check \"$TAG\"".equals(step.get("run"))
                        && "steps.version.outputs.should_release == 'true'".equals(step.get("if"))));
        for (String platform : Arrays.asList("bukkit", "fabric")) {
            String file = platform.equals("bukkit") ? "compatibility-matrix" : "fabric-compatibility";
            String path = ".github/workflows/" + file + ".yml";
            Map<?, ?> caller = map(jobs.get(platform));
            assertEquals("./" + path, caller.get("uses"));
            assertFalse(caller.containsKey("continue-on-error"));
            Map<?, ?> called = yaml(path);
            Map<?, ?> events = map(called.containsKey("on") ? called.get("on") : called.get(Boolean.TRUE));
            assertEquals(1, events.size());
            Map<?, ?> outputs = map(map(events.get("workflow_call")).get("outputs"));
            assertEquals("${{ jobs.verify.outputs.sha256 }}", map(outputs.get("sha256")).get("value"));
            Map<?, ?> checks = map(called.get("jobs"));
            for (Object value : checks.values()) {
                Map<?, ?> check = map(value);
                assertFalse(check.containsKey("continue-on-error"));
                assertFalse(check.containsKey("if"));
                for (Object step : (List<?>) check.get("steps")) {
                    Map<?, ?> required = map(step);
                    assertFalse(required.containsKey("continue-on-error"));
                    if (String.valueOf(required.get("uses")).startsWith("actions/checkout@")) {
                        assertFalse(required.containsKey("with"), "Checkout must use the caller commit");
                    }
                    if (required.containsKey("run")) {
                        assertFalse(required.containsKey("if"));
                        assertFalse(required.get("run").toString().contains("architecture-probe"));
                    }
                }
            }
            Map<?, ?> verify = map(checks.get("verify"));
            assertEquals("${{ steps.build.outputs.sha256 }}", map(verify.get("outputs")).get("sha256"));
            List<?> steps = (List<?>) verify.get("steps");
            Map<?, ?> build = map(steps.get(2));
            assertEquals("build", build.get("id"));
            assertEquals("python3 scripts/ci.py " + platform + "Build", build.get("run"));
            Map<?, ?> upload = map(steps.get(3));
            assertFalse(upload.containsKey("if"));
            assertTrue(upload.get("uses").toString().startsWith("actions/upload-artifact@"));
            assertEquals("error", map(upload.get("with")).get("if-no-files-found"));
            assertEquals("build/libs/${{ steps.build.outputs.artifact }}", map(upload.get("with")).get("path"));
            if (platform.equals("bukkit")) {
                Map<?, ?> strategy = map(map(checks.get("compile")).get("strategy"));
                assertEquals(Arrays.asList(17, 21, 25), map(strategy.get("matrix")).get("java"));
                assertEquals(false, strategy.get("fail-fast"));
            } else {
                assertEquals("fabric/build/code-report.json", map(map(steps.get(4)).get("with")).get("path"));
            }
        }
        List<?> releaseSteps = (List<?>) release.get("steps");
        Map<?, ?> create = map(releaseSteps.get(releaseSteps.size() - 1));
        assertEquals("${{ needs.bukkit.outputs.sha256 }}", map(create.get("env")).get("EXPECTED_SHA256"));
        assertEquals("${{ needs.fabric.outputs.sha256 }}", map(create.get("env")).get("EXPECTED_FABRIC_SHA256"));
        assertTrue(String.valueOf(create.get("run")).contains("bash scripts/create-release.sh"));
    }

    private int runRelease(String version, Path directory, String digest) throws Exception {
        return runRelease("bash", version, directory, digest);
    }

    private int runRelease(String shell, String version, Path directory, String digest) throws Exception {
        Path bin = Files.createDirectories(directory.resolve("bin"));
        Path gh = bin.resolve("gh");
        writeText(gh, "#!/usr/bin/env bash\n"
                + "if [[ $2 == list ]]; then echo v1.2.2; exit 0; fi\n"
                + "printf '%s\\n' \"$@\" > \"$GH_ARGUMENT_LOG\"\n"
                + "while [[ $# -gt 0 ]]; do if [[ $1 == --notes-file ]]; then cp \"$2\" body; exit; fi; shift; done\n");
        Path script = Files.createDirectories(directory.resolve("scripts")).resolve("create-release.sh");
        Files.write(script, Files.readAllBytes(Paths.get("scripts/create-release.sh")));
        assertTrue(gh.toFile().setExecutable(true));
        ProcessBuilder builder = new ProcessBuilder(shell, script.toAbsolutePath().toString(),
                version, directory.toString(), digest, digest("verified Fabric build".getBytes(StandardCharsets.UTF_8)));
        builder.environment().put("GITHUB_REPOSITORY", "test/WorldSafe");
        builder.environment().put("PATH", bin + java.io.File.pathSeparator + System.getenv("PATH"));
        builder.environment().put("GH_ARGUMENT_LOG", directory.resolve("gh-args").toString());
        builder.environment().put("GITHUB_SHA", "0123456789abcdef0123456789abcdef01234567");
        builder.environment().remove("GH_TOKEN");
        builder.environment().remove("GITHUB_TOKEN");
        builder.redirectErrorStream(true).redirectOutput(directory.resolve("process.log").toFile());
        Process process = builder.start();
        if (!process.waitFor(20, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            fail("Release script timed out");
        }
        return process.exitValue();
    }

    private void writeText(Path path, String text) throws Exception {
        Files.write(path, text.getBytes(StandardCharsets.UTF_8));
    }

    private void prepareFabric(Path directory, String version) throws Exception {
        writeText(Files.createDirectories(directory.resolve("changelog")).resolve(version + ".md"),
                "更新 " + version);
        String artifact = "WorldSafe-fabric-" + version + ".jar";
        byte[] bytes = "verified Fabric build".getBytes(StandardCharsets.UTF_8);
        String hash = digest(bytes);
        Files.write(directory.resolve(artifact), bytes);
        String report = "{\"scope\":\"code\",\"passed\":true,\"jarSha256\":\"" + hash + "\",\"version\":\"" + version + "\"}";
        Files.write(directory.resolve("code-report.json"), report.getBytes(StandardCharsets.UTF_8));
    }

    private String digest(byte[] bytes) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte value : MessageDigest.getInstance("SHA-256").digest(bytes)) {
            hex.append(String.format("%02x", value & 0xff));
        }
        return hex.toString();
    }

    private Map<?, ?> yaml(String path) throws Exception {
        try (InputStream input = Files.newInputStream(Paths.get(path))) {
            return map(new Yaml().load(input));
        }
    }

    private Map<?, ?> map(Object value) {
        return (Map<?, ?>) value;
    }
}
