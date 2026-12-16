# Repository Guidelines

## Project Structure

LesRaisinsArmor is a NeoForge mod for Minecraft 1.21.1. Start at
`src/main/java/me/xjqsh/lesraisinsarmor/LesRaisinsArmor.java`. Keep rendering,
HUDs, and tooltips in `client/` so dedicated servers can load shared code
without client classes.

Under `src/main/resources/`, put textures and translations in `assets/lrarmor/`
and gameplay data in `data/lrarmor/`. For files under `src/generated/resources/`,
edit the generator and regenerate its output.

## Build and Local Development

Use JDK 21 and the Gradle wrapper from the repository root. In PowerShell, run
`.\gradlew.bat` followed by a task. On macOS or Linux, use `./gradlew`.

| Task | Purpose |
| --- | --- |
| `build` | Compile, run unit tests, and package the mod under `build/libs/`. |
| `runClient` | Launch Minecraft with the mod loaded. |
| `runServer` | Check dedicated server startup in `run-server/`. |
| `runData` | Regenerate resources and inspect the resulting Git diff. |
| `test` | Run the JUnit Jupiter suite. |
| `runGameTestServer` | Run in-world tests in the isolated `run-gametest/` directory. |

## Coding Style and Documentation

Follow [.editorconfig](.editorconfig). Use UTF-8, LF, four spaces for Java,
and two for JSON and YAML. Use explicit imports with `java.*` imports grouped
last. Name classes in PascalCase, methods and fields in camelCase, and
resource paths in lowercase snake_case.

Keep a same-named Markdown file beside each Java file you change. Document
its responsibilities, contracts, and significant changes. Link to shared
decisions instead of duplicating them.

## Testing

Place focused regression tests under `src/test/java/` in classes named
`*Test`. To run one class, use `.\gradlew.bat test --tests '*ArmorTooltipTest'`.

For behavior requiring a Minecraft world, follow `gametest/tests/SmokeTests.java`.
Register each new test class in `ModGameTests.HOLDERS` or the server will skip
it. See the [registration guide](src/main/java/me/xjqsh/lesraisinsarmor/gametest/ModGameTests.md).

here is others mods's src code in othersMods :

Bookshelf-1.21.1
emi-1.21
epicfight-1.21.1
geckolib-cce098
ImmediatelyFast-1.21
Iris-1.21.1
ModernUI-MC-1.21.1
NeoForge-21.1
Presence-Footsteps-NeoForge-neoforge-1.21.1
sodium-1.21.1-stable
TouhouLittleMaid-1.21
