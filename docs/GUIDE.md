# Detailed guide and development notes

Adds Vector Andesite, Vector Wooden, Vector Smart, and Vector Underwater Propellers, plus Vector Propeller Bearing and Vector Gyroscopic Propeller Bearing, with four wireless redstone steering channels. Both the server and clients need this add-on.

## Use

1. Craft with one matching Aeronautics propeller or propeller bearing, four Redstone Links, and one Precision Mechanism (shapeless). All six items are grouped in the Vector Propellers section of the Create Simulated creative tab, also remain in the Redstone tab, and are searchable by name.
2. Connect rotation to the back of the propeller. The Aeronautics variants retain their original thrust, reversal, stress, and spin-down behavior. No FE or redstone throttle is required.
3. Each of the four side faces has two frequency slots. Right-click each slot with an item to set its frequency; items are not consumed. The action bar identifies the channel and slot. Click with an empty hand to clear a slot. Blue plates mark the first frequency and red plates mark the second. Unconfigured slots are blank; hovering highlights the slot and shows its channel.
4. Configure transmitting Create Redstone Links with the same ordered item pairs. Signal strengths 0–15 request proportional steering. Left/Right and Down/Up oppose one another. Equal opposing strengths cancel. Removing the signal returns the head to center.
5. The base and shaft remain fixed while the head and thrust tilt. Shaft RPM controls thrust magnitude. Crouch while wearing goggles to show assigned frequency pairs.

The default single-axis limit is 30 degrees and the slew rate is 120 degrees/second. Diagonal signals reproduce Propulsion 2.1's normalized-vector behavior, so full input on both axes tilts farther than 30 degrees overall. NeoForge generates `config/vectorpropellers-server.toml`; per-world server-config overrides may also apply. These server settings are synchronized to clients.

Frequency receivers use Create's link range and Sable's physical world coordinates, so moving ships do not use their distant internal storage coordinates for range checks. Completely unconfigured channels are inactive. Live strengths are re-read after loading; only frequency assignments and the head pose are saved.

## Build

Install a full **JDK 21**, set `JAVA_HOME` to it, and run `./gradlew build` (Linux/macOS) or `.\gradlew.bat build` (Windows). On Unix, `sh gradlew build` also works without changing file permissions. The checked-in Gradle wrapper downloads the pinned Gradle release; the build downloads pinned Minecraft, NeoForge and mod dependencies. The Foojay resolver can provision missing compiler toolchains, but Gradle itself must run on a full JDK because NeoForge uses its compiler; Minecraft's bundled JRE is insufficient. The first build requires internet access. No Modrinth installation, copied `libs/`, decompiler, or pre-existing mapped Minecraft cache is required.

The production JAR is written to `build/libs/vector-controls-1.21.1-0.1.0.jar`. Install it on both client and server alongside the required mods. Dependency JARs and test classes are not bundled. Aeronautics models and textures are referenced through its resource namespace. Deep Seas and Propulsion are not runtime dependencies.

Versions are centralized in `gradle.properties`; change `mod_version` there for a release. Mod metadata and the artifact version are generated from it. Dependency versions, including immutable Modrinth version IDs, are pinned there too. The wrapper distribution has a SHA-256 check. On Windows, use a short checkout/cache path if Java toolchain extraction hits path-length limits.

Target versions: Minecraft 1.21.1; NeoForge 21.1.264 or later in 21.1; Create 6.0.10; Aeronautics/Simulated 1.3.3; Sable 2.0.6. `build.ps1` remains a convenience wrapper; its optional `-Test` switch is retained, but every build now runs the default checks.

## Recipe discovery

Obtaining the matching Aeronautics propeller or bearing unlocks its Vector upgrade in the recipe book. Obtaining a Precision Mechanism unlocks the underwater propeller. These hidden recipe advancements follow vanilla discovery behavior, with no advancement toast. Existing crafting ingredients and costs are unchanged.

## Verification

`gradlew build` compares all 65,536 four-channel redstone combinations against a pinned download of Propulsion 2.1's steering math, plus mounting, movement-limit, cancellation and centering checks. The reference mod is test-only.

`gradlew integrationTestJar` creates a separate JAR with the `-tests` classifier for disposable integration-test profiles. Never distribute or install it in a normal world. `-Dvectorcontrols.recipeSmoke=true` runs recipe loading and inventory-triggered discovery checks on server startup and shuts down afterward. Success requires `VECTOR_RECIPE_UNLOCK_TESTS_PASSED` in the log; exit status alone is insufficient. For a portable development run, use `gradlew runClient` or `gradlew runServer`. `gradlew runRecipeTestServer` runs the discovery checks in `run-recipe-test`; accept the Minecraft EULA in that disposable directory first and configure its server to bind to localhost. That task also checks the success marker. Other opt-in test flags are documented below. Existing `prepare-smoke.ps1` and `run-*` folders are local test harnesses, not required by the portable build.

Visual, assembled-craft, and multiplayer validation results are recorded in `VALIDATION.md`.

To pair a Link Controller, hold it and right-click either frequency plate without sneaking, then press the desired controller key. This copies both frequency items for that face's steering channel onto the key. Repeat for other channels. Sneak-right-click keeps Create's controller configuration screen.

Hold right-click on the center of the propeller head to open Steering Controls. Choose Normal or Inverted; Inverted swaps both Up/Down and Left/Right without changing frequencies or shaft-powered thrust. The setting is saved per propeller and defaults to Normal.

The Wooden variant retains its larger 1.5-block airflow radius and Wooden thrust/airflow settings. The Smart variant retains floor/ceiling mounting, both hinge axes, Smart thrust/airflow settings, and the original +/-45 degree self-leveling hinge. Wireless steering is applied relative to that self-leveled frame. All variants support controller pairing and saved inverted controls.



Bearing controls: attach at least two sail blocks as required by Aeronautics, then use the usual empty-hand click to assemble or begin slowdown/disassembly. A short click on the front hub also toggles assembly; holding it opens Steering Controls. The original push/pull thrust selector remains on the upper side rim, separate from inversion and the lower frequency plates. Gyroscopic bearings retain their native automatic leveling and direct-redstone leveling lock; wireless steering is added to that frame. Disassembly returns the blades to the grid-aligned mounting frame before restoring their blocks.


## Underwater propeller

Vector Underwater Propeller is always included and does not require Deep Seas. Its original four-blade model uses straight brass plates pitched 22.5 degrees like the Andesite Propeller, dark root collars, a short beveled cap, and a dark iron housing. It references Create brass/industrial-iron and Minecraft trim textures; no Deep Seas code, models or textures are bundled. Craft with copper ingots in the four corners, Redstone Links on the four edges, and a Precision Mechanism in the center.

Connect a shaft at the back. The bronze rotor provides thrust only while its disk is immersed in water (including flowing water); lava and air provide none. Nine samples across the steered rotor disk scale thrust with immersion. On assembled Sable vessels, samples use physical world positions and ignore carried waterlogged state, so lifting a vessel out of the ocean stops thrust. The housing supports waterlogging. Goggles report blade immersion.

Wireless channels, controller pairing, centering, inversion and all six mounting directions work just like the other standalone propellers. Reversing shaft RPM or wrenching the head reverses thrust. The variant uses the Andesite stress cost. `underwaterPowerMultiplier` (default 3) multiplies the Aeronautics Andesite thrust and flow settings, matching Deep Seas defaults without importing that mod. This replaces the obsolete absolute `underwaterThrust` setting. Thrust direction, axial speed falloff, and default Sable pressure scaling follow the native propeller convention. Set `underwaterPressureScaling=false` for pressure-independent operation. Bubbles follow the water-flow direction; this does not implement entity-pushing water currents.

`-Dvectorcontrols.waterSmoke=true` enables the dedicated water/ship integration tests; `-Dvectorcontrols.waterClientSmoke=true` enables the self-closing client model and controller checks in a disposable test world. Never enable either in a normal world.



### Cosmetic underwater finishes

Right-click the underwater propeller housing with Andesite Alloy for an andesite-gray finish, or a Brass Ingot to restore brass. Neither item is consumed. Click away from the frequency plates: applying either material directly to a plate still assigns it as a frequency. Both finishes have identical thrust, stress, steering, immersion and assembly behavior.

Applying a finish to any corner of a 2x2 changes the whole assembly. A newly formed square with mixed finishes adopts its anchor corner's finish; recolor any housing afterward to choose another. Splitting preserves the shared finish on the remaining blocks. The finish is saved in the block state and retained by survival drops, wrench pickup and creative pick-block, with a matching inventory model. Existing propellers default to brass and keep their block ID. Run `gradlew runFinishTestServer` for the isolated finish tests (accept the EULA in `run-finish-test` first).

### Automatic 2x2 assembly

Place four Vector Underwater Propellers in a square, all facing the same direction with the same blade pitch. Within half a second they form one shared unit: two enlarged layers of the original four-blade rotor, offset by 45 degrees, with four independent rear shaft connection points. Power any rear shaft to drive the whole assembly. Connected drives must agree on speed and direction, as with other Create kinetic networks.

The unit shares wireless frequencies and inverted controls. Existing frequencies are copied from the first configured corner when forming; breaking the square returns separate propellers while preserving those shared settings. Hold the shared front hub to change inversion. Wrenching the head reverses the whole unit's blade pitch.

The assembly consumes four propellers' stress and applies sixteen times a single propeller's thrust once, at the shared rotor center, scaled by water immersion. Larger arrays partition into separate, non-overlapping 2x2 units. No Deep Seas installation is needed.

`-Dvectorcontrols.groupSmoke=true` runs the isolated multiblock/kinetic/ship integration suite.

Merged assemblies show one centered blue/red frequency pair on each of their four outer sides. Item assignment, empty-hand clearing, hover outlines, and Link Controller pairing all use these shared positions. The old per-block positions are inactive while grouped; splitting the assembly restores each block's own inputs with the shared settings retained.

Item descriptions use Create's native Hold [Shift] for Summary format. The expanded descriptions are deliberately brief. Kinetic Stress Impact remains visible without Shift and uses the same Aeronautics stress configuration as each block entity; Engineer's Goggles reveal exact values, and bearings retain their native variable-stress label.

The goggles overlay keeps live kinetic/propeller statistics visible, with a short Crouch for frequencies hint. Sneak to show assigned channels; unassigned channels are omitted, and an unconfigured propeller shows one No frequencies set line. The redundant steering/thrust explanation is removed.



### Underwater replacement compatibility

At full immersion and equal actual RPM, the default single and 2x2 thrust/flow formulas match Deep Seas 3.4.8. At 30 RPM: single 120 SU, 90 pN before pressure/velocity scaling; 2x2 480 SU, 1440 pN before scaling; both 9 m/s water flow. Goggles show the total assembly stress. Thrust now uses the same signed force convention as Deep Seas: existing Vector underwater vessels may need their motor direction reversed. Steering inversion only changes steering controls.

This is a manual block replacement, not a saved-block ID migration. Differences remain: gradual disk immersion versus Deep Seas submersion/compartment rules, 2x2 maximum rather than 3x3, our connected four-shaft kinetic network, no entity-pushing current, and different block geometry/mass. Multiple independently driven Deep Seas ports can have different network stress accounting. Match `underwaterPowerMultiplier` to Deep Seas `submarinePropellerPowerMultiplier` if customized; there is no automatic config synchronization or dependency. Exact vessel acceleration therefore is not guaranteed.

## Localization and release preparation

The public mod name is **Create: Vector Controls**; the saved-data namespace is `vectorcontrols`. Block IDs use descriptive paths such as `vectorcontrols:andesite_propeller`. Compatibility aliases resolve the old `vectorpropellers:vector_*` block, item, and block-entity IDs to the new registrations. Display names remain unchanged. The server config intentionally retains `vectorpropellers-server.toml` so existing settings continue to load. All six block names start with Vector. The Create Simulated section intentionally keeps the shorter **Vector Propellers** label.

English strings live in `src/main/resources/assets/vectorcontrols/lang/en_us.json`. To contribute another language, add its Minecraft locale file alongside it (for example `de_de.json`). Translate values only; keep keys, `%s`/indexed placeholders, escaped `%%`, and Create's `_highlight_` markers intact. Omitted entries fall back to English. Direction labels, frequency feedback, block names, summaries, and goggles text are translatable. Saved NBT channel names (`Left`, `Right`, `Down`, `Up`) are identifiers and must not be translated. Only English is currently supplied.

The mod icon is an in-engine render of the Vector Andesite Propeller on muted purple. Author credit is mouse0270. Repository and issue metadata point to mouse0270/create-vector-controls. See [the release checklist](RELEASE_CHECKLIST.md) for current release gates and [the draft notes](releases/0.1.0.md) for the first beta.

## Ponder tutorials

Hover a Vector propeller or bearing in an inventory and hold the Ponder key shown in its tooltip (W by default). All six items offer **Pairing a Link Controller**, **Steering with analog levers**, and **Inverting the steering controls**. The Vector Underwater Propeller also offers **Building a 2x2 underwater propeller**, covering matching orientation/pitch, automatic merging, rear shaft inputs, shared controls, immersion and splitting.

The Vector Underwater Propeller also offers **Changing underwater propeller finishes**, demonstrating brass → andesite → brass on a single propeller and a 2x2 assembly, housing clicks versus frequency plates, reusable materials, and unchanged mechanics.

The control tutorials display the exact item being pondered: Wooden, Andesite, Smart, Underwater, Propeller Bearing or Gyroscopic Propeller Bearing. Smart Propellers use their upward mounting and a shaft underneath. All platforms use Create's alternating white-concrete/snow pattern. Bearing-specific short-click versus hold behavior is explained in the inversion scene. Use Ponder's arrows/keyframes and replay controls to review individual steps.

The gyroscopic bearing additionally offers **Gyroscopic leveling and wireless steering**, showing automatic leveling, additive steering, inversion, release, the native correction limit, and direct-redstone locking. It references the Aeronautics helicopter schematic at runtime; that asset is not copied into this mod. Other scenes and schematic assets are original. Propulsion's installed Ponder tutorials were used as a reference for pacing and control demonstrations; neither Propulsion nor Deep Seas is needed. Captions and titles are translated through `en_us.json` (`vectorcontrols.ponder.*`). Keep the English shared-text defaults in `VectorPonderPlugin` synchronized when editing captions, so Ponder editing mode shows the same wording.


The control tutorials use a 9x9 checkerboard workbench: a rear shaft/cogwheel drive, four Redstone Links and adjacent analog levers. The Smart variant uses an underside gearbox fed from the same left-side drive. Analog steering demonstrates 5/10/15 signal strengths, opposite directions, and equal opposing signals cancelling. Lever position, transmitter power, and head tilt are animated together using the production steering math. The controller scene keeps lever inputs idle to distinguish the controller as an alternative transmitter. Rebuild original scene templates with `node tools/create-ponder-templates.cjs`.

Control scenes place the propeller above the center square of a 9x9 base. The camera presents the shaft entering from the left, input cogs directly beside the platform edge (following Create's Speedometer arrangement), and controls on the right. Analog and inversion scenes both demonstrate Up + Left combining into up-left steering, followed by down-right steering with the same two inputs when inverted. Captions sit above the apparatus so the controls remain visible.




### Pre-release namespace migration

The six canonical block/item IDs are `vectorcontrols:andesite_propeller`, `vectorcontrols:wooden_propeller`, `vectorcontrols:smart_propeller`, `vectorcontrols:underwater_propeller`, `vectorcontrols:propeller_bearing`, and `vectorcontrols:gyroscopic_propeller_bearing`. Their visible Vector names are unchanged.

Replace the old vector-propellers JAR with vector-controls; do not install both. Legacy registry aliases retain compatibility with the old `vectorpropellers:vector_*` IDs for saved blocks, inventory items, and block entities. The existing `vectorpropellers-server.toml` filename is intentionally retained to preserve configuration values. Custom resource packs and datapacks should update references to the new namespace; registry aliases do not rename external resource files or scripts.

### Multiplayer regression harness

The opt-in `MultiplayerSmoke` / `MultiplayerClientSmoke` integration tests run against an external dedicated server with two independent clients. They cover normal interaction packets, independent controller bindings, synchronized steering/inversion and finishes, merged assemblies, reconnects, saved-world reload and a Sable craft. See the multiplayer section of `VALIDATION.md` for results and limits. `tools/prepare-multiplayer.ps1` and `tools/watch-multiplayer.ps1` are local development helpers using the existing launch artifacts; they are not part of the portable production build. Never run the test mod against a normal server or user save.


