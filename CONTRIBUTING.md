# Contributing

Bug reports, small fixes, translations and documentation improvements are welcome. For larger features, open an issue describing the intended player experience before starting substantial work.

## Build

Use a full JDK 21 and the checked-in Gradle wrapper. Run `sh gradlew build` on Linux/macOS or `.\gradlew.bat build` on Windows. Dependency versions and `mod_version` are in `gradle.properties`. The first build needs internet access. No local Minecraft installation, decompiled source or copied dependency JARs are required.

Every build runs the exhaustive steering checks and release-resource checks. The steering comparison downloads a pinned Propulsion artifact for testing only. The production mod does not require it. `gradlew integrationTestJar` builds a separate opt-in test mod; do not install it in normal worlds.

`gradlew runClient` and `gradlew runServer` provide development runs. `runRecipeTestServer` and `runFinishTestServer` provide isolated integration runs; read and accept the Minecraft EULA yourself in their generated game directories, and keep test servers bound to localhost. Full multiplayer/Ponder validation uses additional disposable local fixtures; CI does not claim to run graphical or multiplayer tests. See [VALIDATION.md](VALIDATION.md).

## Changes

- Keep client-only APIs out of dedicated-server code paths.
- Preserve saved IDs, NBT keys and configuration compatibility. Discuss migrations explicitly.
- Follow nearby code conventions and keep changes focused. Add meaningful regression coverage when changing physics, networking, persistence or assembly behavior.
- Update player-facing documentation and the unreleased changelog when behavior changes.
- Do not commit run directories, worlds, downloaded mods, decompiled dependencies, logs or credentials.
- Describe the problem, resulting behavior and validation in pull requests. Include screenshots for visible model/UI/Ponder changes.

## Translations

English strings are in `src/main/resources/assets/vectorcontrols/lang/en_us.json`. Add the appropriate Minecraft locale file beside it. Translate values only; preserve translation keys, placeholders such as `%s`, escaped `%%`, and Create's `_highlight_` markers. Missing entries fall back to English. Saved NBT channel names are identifiers and must not be translated.

Ponder English shared-text defaults also live in `VectorPonderPlugin`; keep those aligned with the English language file when changing captions.

## Assets

The underwater model and Ponder-template generators are under `tools/`. Run them from the repository root; the model scripts need PowerShell, and the Ponder generator needs Node.js. Generated assets are committed so ordinary builds do not require those tools. Do not copy assets from other mods into this repository; reference installed dependency resources where appropriate.

Contributions to the project's original code and assets are made under its MIT license.
