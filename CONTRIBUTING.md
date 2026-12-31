# Building WorldSafe

Run the Gradle Wrapper from the repository root. Install Git, Python 3, Bash and a JDK 17 toolchain for Bukkit. Use JDK 25 as the Gradle JVM for Fabric or the combined build. The full Spigot matrix also needs JDK 21. Check detected JDKs with `./gradlew -q javaToolchains`.

| IntelliJ IDEA configuration | Command | Result |
| --- | --- | --- |
| WorldSafe [check] | `./gradlew :check` | Run Bukkit, shared and repository checks, including Bukkit JAR verification |
| WorldSafe [bukkitBuild] | `./gradlew bukkitBuild` | Verify and stage Bukkit |
| WorldSafe [fabricBuild] | `./gradlew fabricBuild` | Verify and stage Fabric for every locked release |
| WorldSafe [build] | `./gradlew build` | Verify and stage both platforms |
| WorldSafe [clean] | `./gradlew clean` | Remove build outputs |

Keep the leading `:` in `:check` for a quick local check. The unqualified `check` includes the Fabric subproject. In IDEA, open the repository root and reload the Gradle project to use the shared configurations.

Find `WorldSafe-bukkit-<version>.jar` and `WorldSafe-fabric-<version>.jar` in `build/libs/`. A single-platform build leaves the other platform's current-version JAR in place. Rebuild both after changing shared code.

Use `bukkitClean` or `fabricClean` for a single platform. Fabric cleanup keeps probe worlds and reports by default. Pass `-PdiscardFabricProbes=true` to delete them intentionally.

## Compatibility and releases

Run `./gradlew bukkitCompatibility --continue` for all Spigot APIs or `./gradlew :bukkit:spigotJdk21` for one JDK group. The groups live in [compatibility.gradle](bukkit/compatibility.gradle). Fabric compiles and checks native hooks for [locked releases](fabric/versions.lock.json) without starting Minecraft.

WorldSafe CI checks branch pushes and pull requests. Changing `version` in the root `gradle.properties` on `master` triggers a release after all checks pass. Manual runs verify by default. To publish manually, select `master` and enable the release option. Existing tags are protected.

The release job compares both downloaded JARs with the SHA-256 values in the build summaries and checks the Fabric verification report. Only the two JARs are attached to the release.

### Release notes

Write `changelog/pending.md` and run [Prepare CalVer release](docs/RELEASING.md) to update Gradle and archive the notes. Follow [1.1.4](changelog/1.1.4.md) for the English text and collapsible Chinese translation. Include only changes relevant to users. The release script rejects missing or blank notes and appends a comparison with the latest stable release.
