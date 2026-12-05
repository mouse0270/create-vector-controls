# Validation — December 4, 2026

## Build and steering

- Compiled for Java 21 against the installed Create 6.0.10, Aeronautics/Simulated 1.3.3, and Sable 2.0.6, using cached NeoForge 21.1.264 development classes.
- 65,774 standalone assertions passed, including all 65,536 combinations of four 0–15 redstone inputs compared directly with the installed Propulsion 2.1 class.
- Additional assertions cover six mounting orientations, normalized force directions, diagonal angles, angular speed limits, opposing inputs, and return to neutral.

## Dedicated server

111 in-world assertions passed in a disposable, localhost-only NeoForge server with Create, Aeronautics, Sable, and the new add-on:

- Recipe registration, block entity construction, shaft connections, and block drops.
- Native stress costs and thrust compared with ordinary Andesite Propellers powered by real Create Creative Motors.
- Wireless receiver inputs, full-strength tilt, cancellation, and loss of transmitter.
- Separate frequency serialization and reload, cleared channels, reversed RPM, and normal spin-down.
- Assembly into a Sable craft, frequency preservation, world-space wireless range, physics-tick steering, force magnitude and direction, point-force torque, and disassembly back to the original position.
- Clean world save and shutdown after allowing Sable's disassembly lifecycle to finish.

Log: `run-smoke/startup-output.log` (`VECTOR_WORLD_TESTS_PASSED: 111`). Earlier development logs/crash reports reflect test-harness setup failures, not this final passing run.

## Client rendering

Started and automatically closed a separate Minecraft client with a disposable integrated world. Inspected screenshots of neutral, single-axis, and diagonal steering:

- Default Flywheel backend: `run-client/screenshots/vector-propellers-flywheel.png`.
- Flywheel disabled (`flywheel:off`): `run-client/screenshots/vector-propellers.png`.
- Both client runs completed without errors, missing models, or missing textures. The fixed mounting bases and tilted spinning heads render in both paths. The integrated client exercised normal server-to-client block entity synchronization.

## Limits

The complete Industrial Adventures+ modpack, external multiplayer clients, shader packs, and long-duration flight under load were not exercised. The disposable test environment used NeoForge 21.1.264. The installed profile should be restarted to load the new JAR. No existing user save was opened or modified.

Only `vector-propellers-1.21.1-0.1.0.jar` belongs in the profile's mods directory. The integration-test JAR is development-only.

Frequency-slot UI update (2026-12-04): blue/red mounting plates, blank empty frequencies, Create hover highlight/tooltips, and precise shared click/hover targeting. Build and 65,774 steering assertions pass. Disposable client verified empty -> diamond assignment (without consumption) -> empty-hand clear, including client synchronization and screenshots. Plates were checked with default Flywheel and Flywheel disabled; final hover orientation visually verified with Flywheel disabled. User playground world was not modified by automated tests.

Redstone Link texture refinement: plates reference create:block/redstone_bridge directly with its exact 4x4 plate UVs, 1/16 thickness and 5/16 center spacing. First frequency uses blue UV [13,0,15,2], second red [11,0,13,2]. Hover plane is now approximately 0.0012 blocks beyond the plate face instead of 0.09; inspected from an oblique camera. Client assignment/clear/synchronization checks and steering suite pass.

Link Controller pairing: intercepted slot clicks before the controller item activates; reuses Create's binding mode/overlay and remapped control keys. Server selects the channel from the clicked slot and validates held controller, dimension, range, permissions, expiry and button index. Disposable client passed eight bindings (four channels x both slots), unchanged receiver frequencies, native bind-mode entry, and actual custom packet/inventory synchronization. Physical keyboard input was not automated. Steering suite: 65,774 checks passed.

Steering inversion: native Create ScrollOptionBehaviour on the front hub (matching Aeronautics' 12/16 collision depth). Normal/Inverted applies to both steering axes before slew/physics. All 196,846 pure checks pass, including all 65,536 input combinations in both modes. Disposable client verified default, save/reload, client synchronization, front hit and rear exclusion; inspected hover and native selector screenshots. Existing frequency and controller pairing integration checks also pass.

Standalone variants: 196,846 pure checks and 425 dedicated-server checks pass. These cover all six Andesite/Wooden mountings, four Smart floor/ceiling + hinge-axis combinations, matching native RPM thrust/airflow/stress, inversion persistence, native Smart self-leveling against Aeronautics at five rotated ship poses, assembled force/torque, physical wireless range, assembly/disassembly, and drops. Disposable client passed controller pairing for every channel/slot on Wooden and both Smart mountings. Models inspected with Flywheel off; enabled-renderer verification follows.

Flywheel-enabled variant client rerun passed and screenshots were inspected. One preceding launch failed during Create's Registrate startup (unused register callbacks); the same build subsequently loaded successfully. Smart uses its own standard renderer while Andesite/Wooden use Flywheel visuals when enabled; Smart shaft rendering explicitly supports both paths.

Bearing variants (2026-12-04): 196,846 steering math checks and 186 bearing-specific dedicated-server assertions pass. Covered both bearing types in all six directions with three-sail native assemblies, native thrust/airflow/stress, blade rotation versus thrust, inversion, independent thrust/inversion persistence and packet IDs, thrust reversal, slowdown completion, grid-aligned block restoration, physical ship receiver range, ship force/torque, exact Aeronautics gyro cone math, direct-redstone gyro lock, and Sable disassembly persistence. Client checks passed both bearings' eight frequency slots, synced tilt/assemblies, and an actual Create settings packet changing inversion without changing push/pull. Screenshots inspected with Flywheel enabled and disabled. Tests used disposable worlds; test jars are not installed in the production profile.
Post-bearing regression: all 425 existing standalone propeller/ship checks passed.

## Original underwater propeller (2026-12-04)

- Always registered; no Deep Seas dependency or bundled Deep Seas content. Original JSON model uses vanilla copper, iron and prismarine textures. Model generator: tools/create-underwater-model.ps1.
- Pure steering suite: 196,846 checks passed.
- Dedicated water suite: WATER_TESTS_PASSED: 174 (run-smoke/water-output.log), with Deep Seas absent. Checks all six mounts, empty frequencies, connected motor/stress, dry rotor with zero thrust, wet thrust, four wireless channels, inversion and persistence, reverse pitch/RPM, partial immersion, lava rejection, physical-coordinate ship sampling, tilted force/torque, rotated vessel, dry ship despite carried waterlogged state, and disassembly persistence.
- Client: WATER_PAIRING_TESTS_PASSED and WATER_CLIENT_TESTS_PASSED with Flywheel instancing and with Flywheel disabled. Both slots on all four channels pair correctly. Fallback run also validates the native inversion packet and client submerged state.
- Inspected screenshots water-closeup.png and water-submerged.png in run-slot-review/screenshots; original copper rotor, fixed body, frequency plates and bubble effects render. No missing vectorpropellers models/textures in client logs.
- Tests use disposable worlds. User's manual world closed gracefully and logged all dimensions saved before work. No test JAR installed in the real profile.
- Initial water test fixture incorrectly retained fluid when clearing with removeBlock; corrected fixture to set AIR explicitly. Reversal is compared at the same current RPM after save/load checks. Final suite passed.
- Thrust balance is an initial configurable default, not a claim of matching Deep Seas or a fully tuned submarine performance envelope.
Post-change regression: VECTOR_WORLD_TESTS_PASSED: 425 checks across all six mountings (run-smoke/water-regression-output.log), with empty error log.

## Compact Marine concept B model revision (2026-12-04)

- Replaced rectangular copper paddles with four swept, pitched, broad-ended brass blades; tapered stepped hub; dark industrial-iron gearbox with brass rails, bolts and steering-joint shoulders. Frequency plate positions are preserved.
- Original JSON geometry references installed Create and Minecraft textures. Model generation is repeatable; mineable tags no longer gain duplicate entries when rerun.
- Fixed VectorVisual's inherited hard-coded rotor offset: now uses the entity offset, matching the fallback renderer for underwater models.
- Build and 196,846 existing steering checks passed. All generated model bounds and permitted JSON rotation angles validated before rendering.
- Inspected front, side and perspective screenshots with Flywheel instancing; removed coplanar overlapping hub surfaces discovered during review and re-inspected the final revision with Flywheel disabled. No missing addon model/texture errors in either run.
- Photography harness closes automatically, uses a disposable review world, and preserves the user's manual playground. Final screenshot set: run-slot-review/screenshots/concept-b-*.png.
- Installed the final production JAR in the profile and manual development client, with matching SHA256 hashes recorded in build/libs/SHA256.txt. Steering and underwater force behavior were not changed in this visual revision.

## Approved Andesite-inspired simplification (2026-12-04)

- Four straight thin brass blade plates with compact dark root collars. Native Andesite-style 22.5-degree pitch, with mirrored angles in the reversed rotor.
- Short octagonal cap with one bevel and a single dark square center fastener. Explicit face mesh replaces stacked strips; front cap UVs project continuously across the flat face.
- Rotor uses NeoForge's built-in OBJ loader (110 faces per rotor), shared by Flywheel and fallback baked-model rendering. Inventory model includes the same geometry. No added mod dependency; brass/iron textures still resolve from Create/Minecraft.
- Built successfully; exported mesh bounds checked. Self-closing photography client completed all nine views with Flywheel instancing and no addon model/texture errors. Inspected front and side views to verify the blade pitch and simple cap. Final adjustment aligns the flat cap's UV coordinates.
- Updated production JAR installed to the profile and manual development client; hashes match in build/libs/SHA256.txt. Existing steering, immersion, pairing and inversion behavior unchanged.
- Source geometry generator: tools/marine-rotor-mesh.ps1, invoked by tools/create-underwater-model.ps1. Photos before the final cap UV alignment: run-slot-review/screenshots/andesite-marine-*.png.

## Housing z-fighting and rear shaft revision (2026-12-04)

- Replaced overlapping casing, corner-rail and rim volumes with disjoint pieces. Checked all 26 housing volumes below the steering joint for positive-volume intersections: none. This removes the shared brass/dark exterior planes responsible for the visible flicker.
- Added an Andesite-inspired rear metal perimeter, inset wood panel and dark square bearing surround. A 6x6 opening exposes two model units of the native rotating half-shaft; the kinetic connection and shaft renderer are unchanged.
- Added the rear shaft to the inventory OBJ (items do not run the block-entity shaft renderer). Per-face OBJ materials now honor the end-cap and side shaft textures.
- Build passed. Self-closing Flywheel client captured all nine views without addon model/texture errors. Inspected rear, side and adjacent four-block views: recessed shaft is visible and brass corners no longer overlap the casing.
- Screenshots: run-slot-review/screenshots/housing-fix-*.png. Installed matching production JARs in the profile and manual client; hashes in build/libs/SHA256.txt.

Rear material revision: replaced the rear iron perimeter with Create brass and the wood inset with polished andesite. Dark bearing surround and recessed shaft geometry retained. Regenerated block and inventory resources, build passed, matching production JARs installed in the profile and manual client.

## Automatic marine 2x2 assembly (2026-12-04)

- Added deterministic, non-overlapping 2x2 grouping for equally oriented underwater propellers with matching blade pitch. Shared kinetic links expose all four rear shafts; teardown detaches those virtual links.
- Group leader renders two enlarged original rotors with 45-degree stagger; followers retain housings/shafts. Interior frequency plates are hidden. Group metadata is synchronized using relative offsets and reconstructed from blocks after world/ship load.
- Shared frequencies and inversion are retained on every member. One actor applies the combined force at the group center, with four members' stress and thrust, sampled against physical water on moving ships.
- Build: 196,846 steering math checks passed. Dedicated assembly suite: 456 checks passed across all six directions, every shaft input, source removal, group breakup/reformation, settings/reload, array partitioning, and ship force/torque/immersion/disassembly.
- Existing standalone regression: 425 checks passed. Existing underwater regression: 174 checks passed.
- Flywheel instancing photo run completed; inspected front and perspective views of the shared head. Screenshot prefix: run-slot-review/screenshots/assembly-.
- Combined-unit client checks passed: controller pairing on both slots of every exposed face, membership and inversion synchronization on all four members, and changing inversion through the normal Create value-settings packet. The packet test uses a Creative player; spectator configuration is intentionally rejected by Create.
- Fallback renderer photography completed all eleven views without addon rendering errors; inspected the four exposed rear shafts and separated rotor layers. Screenshot prefix: assembly-fallback-. Production JAR installed in profile and manual client; matching hashes recorded in build/libs/SHA256.txt.

## Merged housing and center spindle (2026-12-04)

- Moved the grouped housing front surface from model y=8 to y=8.125, enclosing the native half-shaft ends instead of sharing their end plane. Rear shaft openings and kinetic connections are unchanged.
- Added an original center spindle using Create shaft textures, extending from inside the steering joint through both rotor hubs. It shares the rotor tilt/spin transform so the two blade layers remain visibly connected.
- Build and 196,846 steering checks passed. Inspected neutral front/perspective/side renders with Flywheel instancing: the four input shafts no longer show through the front housing and the two hubs are connected. Screenshot prefix: spindle-.
- Final fallback-renderer check at full 30-degree tilt completed all eleven views. Corrected shaft UVs to the actual Create axis texture strip; inspected gray center spindle entering the joint and both hubs. Final screenshot prefix: spindle-final-. Installed matching production JARs and reopened the manual development client.

## Centered shared frequency inputs (2026-12-04)

- Group leader renders one blue/red frequency pair at the center of each outer side, eight plates total. Shared slot-position calculation drives item rendering, hit detection, hover transforms, item assignment/clearing and controller pairing for whichever member is clicked.
- Old duplicated per-member positions reject interactions while grouped. Single blocks and bearing variants retain their existing layout; splitting restores individual inputs and saved shared frequencies.
- Build and 196,846 steering checks passed. Expanded assembly suite passed 744 checks, including both slots on all four sides for every mounting direction and rejection of all former positions.
- Initial client suite passed centered Link Controller pairing and shared inversion packets; inspected Flywheel screenshot shared-slots-four-together.png.
- Extended client tests passed actual block item-use assignment and empty-hand clearing at the centered positions before verifying controller copies. Both plates are handled through their actual supporting member across the center seam.
- Fallback photography completed without rendering errors. Installed matching production JARs in profile and manual client; relaunched the playground. Final photos: shared-slots-final-*.png.

## Single marine center shaft (2026-12-04)

- Added a shorter center spindle to standalone underwater propellers, using the same Create shaft texture and rotor tilt/spin transform as the merged unit. It runs from inside the steering joint to inside the single hub, without extending through the cap.
- Inventory geometry includes the matching spindle; shaft faces use the native texture strip rather than unused texture pixels.
- Build and 196,846 steering checks passed. Physics, shaft connections and controls are unchanged.
- Inspected the standalone shaft at full 30-degree steering tilt with Flywheel enabled: joint-to-hub gap is filled and the shaft terminates inside the cap. Photography completed; screenshots single-spindle-*.png. Installed matching production JARs and relaunched the manual playground.

## Merged hub inversion hit fix (2026-12-04)

- Fixed a depth mismatch between the shared rotor hub and Minecraft's inherited block selection shape. Near the four-block seam the ray hits the housing behind the rendered hub; the previous spherical hit check rejected it.
- Grouped inversion now checks the central front-plane footprint, independently of ray depth, and still rejects rear/side clicks and clicks away from the hub. Existing standalone behavior is unchanged.
- Build and 196,846 steering checks passed. Expanded assembly suite passed 864 checks, including actual outline ray casts into all four hub quadrants for all six orientations, rear rejection and off-center rejection. Earlier packet-only tests did not cover this selection failure.
- Client integration passed actual ray-hit activation through Create ValueSettingsInputHandler from all four corners, shared inversion packet synchronization, frequency assignment/clearing and controller pairing. Initial client startup failed in Create registry initialization before tests; unchanged retry passed. Production JAR installed and manual client relaunched.

## Compact native item tooltips (2026-12-04)

- Removed unconditional long block-item help text. Registered Create ItemDescription modifiers for all six items with short localized summaries shown only on Shift; the standard summary hint remains visible.
- Added native KineticStats modifiers using each entity's matching Aeronautics stress config block (underwater uses Andesite). This preserves configurable impact, goggles' exact values, stress-disabled behavior, and bearings' dynamic stress label without duplicating formatting or hardcoding costs.
- Build and 196,846 steering checks passed. Client tooltip suite passed all six variants with and without goggles, checking one Shift hint, hidden summary at rest, expanded native description lines, removal of legacy text, and equality with native stress output.
- Inspected compact and expanded underwater tooltip rendering in run-slot-review/screenshots/compact-propeller-tooltips.png. Native summary lists were used to render both states in one review screen.

## Compact goggles overlay (2026-12-04)

- Verified Create GoggleOverlayRenderer passes player.isShiftKeyDown() into addToGoggleTooltip. Used that existing sneaking signal rather than adding a separate key handler.
- Removed the redundant Redstone steering / shaft-powered thrust line. Normal overlay keeps inherited stats and marine immersion, with one dark-gray frequency hint. Sneaking shows assigned channels only, or one empty-state line; the long assembly description is shortened and moved into the expanded view.
- Build and 196,846 steering checks passed. Client checks passed all four standalone variants in both modes, assigned/empty channels, no leaked frequency text in normal mode, and preservation of base stats between modes. The six-item tooltip regression also passed.
- Inspected both overlay lists rendered in the client review screen: run-slot-review/screenshots/compact-goggles-tooltips.png.
- Goggles wording correction: changed the hint to Crouch for frequencies to match the player sneak state and respect rebound crouch keys. Removed the hard-coded Shift argument; inventory Shift summaries are unchanged. Build passed.

## Create Simulated creative section (2026-12-04)

- Replaced the standalone creative tab with SimulatedRegistrate's existing addExtraItem section integration. The same six item IDs are listed once in Vector Propellers, priority 1500 (after Aeronautics, before Offroad). Existing Redstone listing and search remain available.
- Added a native section JSON and original 162x18 GUI sprite: dark andesite/metal panels with brass trim and propeller silhouettes. Banner is generated reproducibly by tools/create-section-banner.ps1; no extra asset dependency.
- Build and 196,846 steering checks passed. Client section checks passed translated title, loaded banner sprite, six unique entries in display/search, item section assignment, and absence of vectorpropellers:main. Opened the actual Create Simulated tab and inspected its section layout in vector-propellers-section.png.
- Dedicated server startup and all 425 existing world checks passed with the new common-side section registration. Installed matching production JARs and reopened the manual development client.

## Hover-animated section banner (2026-12-04)

- Kept one propeller at the original right-hand position. Generated 16 crisp pixel frames covering a seamless quarter-turn cycle for the four-blade rotor, at two ticks per frame.
- Enabled Simulated's native only_animate_on_hover flag and Minecraft GUI-sprite animation metadata. No custom runtime renderer or animation dependency.
- Inset artwork with a transparent one-pixel gutter on all four sides; verified every frame's outer pixels are transparent. Inspected the actual creative screen and confirmed the inventory frame remains visible.
- Build/steering checks passed. Native section test passed; actual screen rendering started the ticker on hover, frame index advanced, and leaving the banner paused the ticker with unchanged frame index. Screenshot: animated-vector-section.png.
- Removed the section banner top/bottom brass trim, retaining dark plate pixels, transparent outer gutter, and hover-animated right-hand propeller. Regenerated all 16 frames, verified dark edges, built and installed the updated JAR.

## Underwater performance compatibility (2026-12-04)
- Replaced absolute default thrust 12 with underwaterPowerMultiplier=3 applied to Aeronautics andesite thrust and flow; old underwaterThrust is obsolete.
- Single/2x2 raw thrust scaling 1/16, flow scaling 1/1, stress total scaling 1/4. Native force sign and optional (default enabled) Sable pressure factor; speed falloff projects vessel velocity along steered rotor axis at the shared center.
- Water-flow label and flow-driven bubble velocity; no entity-pushing water currents added.
- Build and 196846 steering checks passed. Dedicated tests without Deep Seas: WATER_TESTS_PASSED 192; MARINE_GROUP_TESTS_PASSED 876. Includes 64 RPM single, 32 RPM group, signed speed falloff/clamping, all mounting orientations/shaft inputs and force application.
- Disposable client: GOGGLES_TESTS_PASSED and TOOLTIP_TESTS_PASSED, including 512 SU group readout at 32 RPM and Water flow label.
- No direct paired-vessel acceleration measurement performed. Remaining compatibility limits are documented in README.
- Installed production SHA256: 2814BD1A6D7D656E29C479FA7B06DF9D52A93F9C73F3837DC859D5250ED5D0B3.

## Ponder tutorials (2026-12-05)
- Added original pairing and inversion scenes for all six items, plus a 2x2 assembly scene for the underwater item (13 registrations, 3 distinct storyboards).
- Original structure templates and localized titles/captions; client-only plugin. Propulsion tutorials informed presentation; no code/assets/runtime dependency imported from Propulsion or Deep Seas.
- Ponder-only animation updates rotor angles and steered preview poses; live propeller behavior is unchanged.
- Build and 196846 steering checks passed. PONDER_TESTS_PASSED: all 13 registrations played through and replayed, including assertions on actual frequency items, inverted head direction/mode, and all four grouped block entities. PONDER_RENDER_PASSED; screenshots visually reviewed for all three scenes.
- Final client checks ran without Propulsion or Deep Seas. Restored the optional Propulsion jar in the disposable review profile afterward.
- Installed production SHA256: F85B5BC5B0EFAC1261A490A8ADEBA05ADDA50893530714622CA03E001984C3A7.

## Variant-specific Ponder previews (2026-12-05)
- Pairing/inversion registrations capture their actual registered block; all six previews show the hovered propeller/bearing. Smart previews use upward mounting and a shaft below. Slot and hub callouts follow the mounting direction.
- Shared preview operations support both SteeringHost implementations, including bearing NBT steering and head tilt. No live gameplay or registry IDs changed.
- Original templates now use alternating white concrete and snow blocks, verified against Create 6.0.10's gauges schematic platform.
- Build and 196846 steering checks passed. All 13 Ponder registrations play and replay, with checks for the correct subject block, base pattern, assigned items, actual inverted direction/mode, and 2x2 grouping. Rendered screenshots reviewed for all six variants.
- Production SHA256: 4E8F6C780E85A31D95ABBA24091A47EB78A870F370302F70E4BDDAD5FA7B3EBF.

## Lever-and-link Ponder workbench (2026-12-05)
- Adapted the user's screenshot layout into an original 8x8 checkerboard control bench with rear shaft/cogwheel drive and four Redstone Links beside floor-mounted analog levers. Smart uses an underside drive; all six subject blocks remain variant-specific.
- Added analog-steering storyboards for all six variants (19 registrations, four distinct tutorials). Native lever and link NBT are initialized and animated in the preview world; 5/10/15 steps drive production steering math. Inversion retains lever strength while changing direction. Opposite directions and equal opposing input cancellation are demonstrated.
- Existing 2x2 construction tutorial retains its compact assembly layout. Live gameplay and the user's world build are unchanged.
- Build and 196846 steering checks pass. All 19 Ponder registrations play/replay. Added assertions for lever State, link Transmit, and actual head tilt at 5, 10 and 15 across every variant. PONDER_RENDER_PASSED; final screenshots reviewed for all six variants.
- Installed SHA256: 2F88F2C2DCE45962E99FC36840D3012C11C0A341AB94D01C23C0235AB4EE784F.

## Centered layout and diagonal steering (2026-12-05)
- Verified Create Speedometer uses a bounded baseplate with adjacent off-platform input cogs. Revised control bench to 9x9; propeller at (4,2,4), drive cogs at z=9 directly beside the z=8 edge. Camera yaw 235 presents shaft/cogs left and controls right. Smart uses an underside gearbox fed by the left drive.
- Added Up+Left normal and inverted comparisons to both analog and inversion storyboards, keeping the same two lever signals raised while reversing both steering axes.
- Build/196846 steering checks and all 19 Ponder playback/replay registrations passed. Added assertions for centered placement, edge adjacency, identical diagonal lever inputs, and expected combined normal/inverted directions across all six variants. Rendered normal, inverted and Smart views inspected; PONDER_RENDER_PASSED.
- Production SHA256: D340C6FC649C932F61FB6BD381EF578A2E250BE268EF407A4E700656700587A1.

## Cog gap correction (2026-12-05)
- Moved both input cogs inward from z=9 to z=8 and shortened the shaft by one block. Kept the centered propeller and camera unchanged.
- Regenerated workbench placeholders and added assertions for both cog positions across all six variants.
- Build and 196846 steering checks passed; all 19 Ponder registrations passed playback/replay and rendering. Reviewed Andesite and Smart screenshots for platform-edge placement.
- Production SHA256: A4F489CD88A502B73B0F2E5144EF12FC26946EB7508A3E445A7142434093B33C.

## Outside-edge cog placement (2026-12-05)
- Corrected the previous whole-block adjustment: cogs occupy the outside z=9 row, rendered as an independent section offset -0.375 along Z. Their thin faces meet the platform edge; shafts extend through z=8. Smart's lower cog no longer replaces a baseplate cell.
- Build/196846 steering checks and 19 Ponder playback/replay checks passed. PONDER_RENDER_PASSED; reviewed Andesite and Smart views.
- Production SHA256: D968E7A33DBF61F266AE0FA031D959D92CEB1055AC37D3A47517D56542B42161.

## Raised propeller three-cog drive (2026-12-05)
- Raised propellers use small cog (4,2,9), large cog (5,1,9), small input cog (6,0,9), maintaining the outside-edge visual offset. Speeds 32/-16/32 reflect the gear ratios. Smart retains its lower two-cog drive.
- Updated template placeholders and per-variant layout assertions. Build/196846 steering checks and all 19 Ponder playback/replay and rendering checks passed. Reviewed the rendered raised layout.
- Production SHA256: F336FAA7BFBA3C6A549AF758AD21B996A21B0B5982B7D8333651DC8E8172EC53.

## Vertically aligned small cogs (2026-12-05)
- Moved the raised drive's bottom small cog from (6,0,9) to (4,0,9), directly below the top small cog and on the opposite side of the large cog. Updated the template and position assertion.
- Build/196846 steering checks and all 19 Ponder playback/replay and rendering checks passed.
- Production SHA256: 4045EE8C72098A5172F9C84284049B74BED56C6DBDD4F173223CC27D13A7C80C.

## Centered lever and link controls (2026-12-05)
- Moved the four lever/link pairs by +1 X and +1 Z. Levers occupy z=1 and links z=2, with x=2,3,5,6: one clear row behind the levers and two clear columns at each end.
- Regenerated workbench placeholders. Build/196846 steering checks and all 19 Ponder playback/replay and rendering checks passed. Visually reviewed spacing.
- Production SHA256: 24A5B0A64481697D18A83019D7306587E7F161F45C4C6A9B1048E5E2598E70E8.

## Shared underwater assembly Ponder layout (2026-12-05)
- Underwater assembly now uses the same 9x9 checkerboard, camera, scale, centered lever/link controls, and aligned small-large-small edge drive. Shared the drive-building helper with the single-propeller scenes.
- Repositioned the four propellers around the central area, all rear shafts, caption targets, and immersion preview. Retained assembly, rear-port inspection, shared controls, immersion, and disassembly explanations.
- Preserved merged preview metadata after Ponder kinetic-speed updates reload block entities; added assertions that it remains merged through the controls segment, with all rear shafts and shared layout present.
- Build/196846 steering checks and all 19 scene playback/replay checks passed. Rendered merged assembly visually reviewed.
- Production SHA256: B80E92258145AD16CD97D8F2152DFDAC54768A7DF346CA4C3D4B5DB45B7DA480.

## Single underwater input and split power (2026-12-05)
- Assembly Ponder now connects only HEAD's rear shaft to the cog drive. Other rear inputs remain bare; removed their schematic placeholders and clarified the localized shaft caption.
- After removing the upper member, the two disconnected propellers stop and only HEAD remains at 32 RPM. Updated the split caption and added checks for exactly one rear shaft and each surviving propeller's speed/ungrouped state.
- Build/196846 steering checks and all 19 Ponder playback/replay and rendering checks passed. Reviewed the single-input merged preview.
- Production SHA256: F46A977C87C9DB43B05DEA25589B41EA29EC62F6270399DDC5E35DB603880045.

## Native gyro timing and dedicated Ponder (2026-12-05)
- Gyro physics uses accumulated substep time since the last game tick, matching Aeronautics. Normalizes the saved game-tick gyro baseline and preserves the native interpolated force magnitude; publishes the predicted thrust direction consistently.
- Native-vs-Vector comparison rig tests changing bank angles at 60, 100, and 120 Hz. All 299 bearing world assertions passed in a fresh disposable world, followed by clean server shutdown. Existing assembly, sail accounting, steering, thrust, stress, inversion, and direct-redstone lock checks also passed. Steering suite: 196846 checks.
- Added Gyroscopic leveling and wireless steering, referencing aeronautics:gyroscopic_propeller_bearing/helicopter at runtime, with the Vector bearing substituted. No native schematic is redistributed. Eight stages cover neutral, 10-degree banking, steering, inversion, release, the native correction cone, direct-redstone lock, and restored leveling.
- All 20 Ponder registrations passed full playback/replay; stage direction assertions use the real bearing and native cone calculation. PONDER_RENDER_PASSED. Eight screenshots inspected and saved in review/gyro-2026-12-05.
- Production SHA256: 06E6D8AA275DE1D061D771295B83A9CC805558B1B8311B0C1E79453AE6D82E59.

## Public rename to Create: Vector Controls (2026-12-05)
- Updated displayName and README branding. Kept current registry namespace, block/item names and IDs, resource paths, and config filenames unchanged. The Vector Propellers creative section continues to describe the current item category.
- Production build passed; verified packaged metadata contains the new display name and existing vectorpropellers mod ID. Namespace migration is proposed separately, not applied.
- Production SHA256: E7D0051DC724E1DB1E86A0BC953A28C9625852F8C805B653DE4A5D579DA4E480.

## vectorcontrols namespace migration (2026-12-05)
- Changed mod namespace, Java packages, resources, translation keys, recipes, loot tables, network identifiers, build names, and test registrations to vectorcontrols. The six block/item paths drop the redundant vector_ prefix. Visible block names and Vector Propellers category remain unchanged.
- Added six block aliases, six item aliases, and four block-entity aliases from legacy IDs. Kept vectorpropellers-server.toml explicitly so existing settings load.
- Backed up source, prior production/test JARs, and the development world in backups/namespace-before-vectorcontrols. All world-load tests used run-slot-review/saves/namespace-migration-world; the original world was not migrated in place.
- Legacy item-stack parsing and block palette lookups passed for all six types. Loaded all nine legacy block entities from the copied world with their frequency pairs/inversion intact, saved, and reopened the migrated copy: NAMESPACE_MIGRATION_PASSED twice (60 checks per load).
- 196846 steering assertions, 299 dedicated-server bearing assertions, and all 20 Ponder playback/replay registrations passed. PONDER_RENDER_PASSED, with clean copied-world and server shutdowns.
- Installed only vector-controls-1.21.1-0.1.0.jar in the main profile and manual development client; removed old-name production JARs and the stale manual-client test JAR. Minecraft left closed.
- Production SHA256: E8A8C128FA028C7F1639C24B025B06BD65034B3C7824DF8C60F3DD449917F70E.

## Portable build and recipe discovery — 2026-12-05

- Added Gradle 9.2.1 wrapper with distribution SHA-256 verification, NeoForge ModDev 2.0.148, and pinned Maven/immutable Modrinth dependencies. Build requires a full JDK 21; no copied local libraries, Minecraft installation, ECJ, or pre-existing mapped development JAR is needed.
- Ran a fresh Gradle dependency/cache setup and a source-only checkout build with no `libs`, `reference`, local launch scripts or project build outputs. Both production JARs had SHA-256 `1EA93880954B68791F5CC35EEBBB242A2A1AD55D87CA3CB267607C65D7E5D560`.
- `build` passed all 196,846 steering assertions and release-resource checks for six unlock advancements, resolved mod version, license inclusion and exclusion of tests/dependency JARs.
- `runRecipeTestServer` passed 36 assertions in a disposable localhost-only server, using downloaded required dependencies without Deep Seas or Propulsion. Each recipe loads, begins locked, stays locked for dirt, and is awarded by its intended inventory trigger. NeoForge normally suppresses fake-player advancements; the test uses real advancement listeners with a dummy network connection.
- Upgrades unlock on obtaining the corresponding Aeronautics block; the underwater recipe unlocks on obtaining a Precision Mechanism. Crafting costs and outputs are unchanged. These are hidden vanilla-style recipe advancements.
- Production packaging is separate from the opt-in integration-test JAR. Gradle development client/server runs are configured; the dedicated recipe run additionally requires a success marker before Gradle reports success.
- Verification performed on Windows with JDK 21. Linux/macOS wrapper scripts are included but were not executed on those operating systems. Existing NeoForge annotation deprecation warnings remain.

## Cosmetic underwater finishes — 2026-12-05

- Added saved `andesite_finish` block-state property, default false (existing brass appearance), without changing the registry ID or propulsion/kinetic formulas. Andesite Alloy / Brass Ingot housing interactions are non-consuming and update all four corners of a merged assembly. Frequency slots retain priority for both materials.
- Static housing and joint models, normal/reversed OBJ rotors, and inventory models share the existing geometry with Create's andesite block texture replacing brass. The OBJ variants use an explicit material-library override. `tools/create-underwater-finishes.ps1` regenerates finish assets and is invoked by the original underwater generator.
- Survival drops and pick-block retain the finish via the standard block-state item component; standard BlockItem placement restores it. Mixed formations adopt the deterministic anchor finish; splitting retains that finish on surviving blocks.
- Portable build and 196,846 steering checks passed. Disposable `runFinishTestServer`: 444 assertions passed across all six mountings, settings preservation, material interactions, model-independent mechanics, drop components, state serialization, formation and splitting.
- Existing marine assembly/ship-force regression suite: 996 checks passed, including changing finishes while driven from each of four shaft ports and retaining live speed/thrust.
- Client model checks passed for actual andesite housing sprites and the inventory model override. Live housing clicks switched single/merged assemblies to brass and back to andesite, with client synchronization verified for all five blocks. Re-captured single and 2x2 perspectives after the live changes; no remaining brass trim on the andesite finish.
- Review images: `review/underwater-finishes/andesite-single.png`, `review/underwater-finishes/andesite-2x2.png`. Photography used a disposable client world; production test world was not edited.

## Underwater finish Ponder — 2026-12-05

- Added `Changing underwater propeller finishes` as the fifth underwater scene, reusing the existing underwater workbench schematic, checkerboard platform, edge cogs and wireless controls.
- Demonstrates brass → andesite → brass on a driven single propeller, then the same sequence on the merged 2x2 assembly. Explains housing clicks versus frequency plates, reusable materials, unchanged mechanics and retained finish.
- Uses Ponder world modification instructions to refresh rendered blocks; explicitly restores the preview-only assembly after block entity replacement. The underwater schematic supplies bounds for the upper row.
- Portable build, 196,846 steering assertions and release-resource checks passed. All 21 registered scenes completed playback and replay. Finish-stage assertions checked world/entity finish agreement, 32 RPM, preserved channels and merged membership.
- Render pass completed and all four finish-stage screenshots were visually reviewed: `review/underwater-finishes/ponder/`. Validation ran in the disposable review world; no user craft was edited.

## Two-client dedicated-server multiplayer — 2026-12-05

- Ran a real dedicated NeoForge server and two separate Minecraft client JVMs (`VectorA` and `VectorB`), connected over localhost TCP plus Sable UDP. The clients explicitly reject an integrated-server environment. Only required mods were installed: Create 6.0.10, Aeronautics/Simulated 1.3.3, Sable 2.0.6, NeoForge 21.1.264, the production add-on and its opt-in test harness. Deep Seas and Propulsion were absent.
- All 65 numbered stages passed on the server and both clients across the fixture, reconnect/reload and craft runs. Covered all six block types and the merged underwater assembly: real item-use frequency assignment, simultaneous independent Link Controller pairing (Left for one player, Up for the other), controller inventory synchronization/isolation, combined diagonal input, inversion via Create's settings packet, release/centering and maintained 32 RPM.
- Both clients observed brass → andesite → brass → andesite on the single and merged underwater propellers. Checked all four members' finish and inversion. Splitting and re-forming the assembly synchronized correctly.
- Closed and relaunched client A while B remained connected; the rejoining client received grouped state, frequencies, inversion and finish. Then saved and stopped the dedicated server, restarted it and both clients, and checked all seven fixtures including running bearing contraptions. Settings and finishes survived the actual disk reload.
- Assembled an Andesite propeller into a Sable sublevel, added its creative-motor drive and checked both clients' distant-storage block entity state. Real controller pairing, combined input, inversion, centering, and disassembly back into the world passed. A bedrock landing area kept the small test craft within interaction range; this is not a long-flight stability test.
- File-based messages coordinate stage timing and collect acknowledgements only. Frequency/finish clicks, custom controller binding, native controller inputs and native settings changes use the regular client/server packet paths. Every stage is checked independently against expected state by both clients and the server.
- Test-harness corrections: assemble bearings after client chunk delivery; allow enough time for a new client JVM to start; wait for dedicated-server readiness before quick-play; provide a landing surface instead of chasing a rapidly free-falling two-block craft. No production-code fix was required.
- Final production build, 196,846 steering assertions and release resource checks passed. Production SHA-256 remains `5844AC6917F8B65F74B800D58C0EA764BF7936CFDD877C3A20798A6ACFC0D687`.
- Evidence: `run-multiplayer/session1/server-output.log` (stages 0–56), `run-multiplayer/reconnect-and-reload/server-output.log` (57), `run-multiplayer/reconnect-and-reload/server-reload-output.log` (58), and `run-multiplayer/ship-pass/ship-server-output.log` (59–64), with corresponding client logs. Early failed harness attempts remain archived separately. Final visual craft rerun uses `run-multiplayer/ship-*-output.log`.
- Limitations: same-machine localhost, offline test identities, default renderer, pinned dependency versions, short scripted scenarios. This does not certify WAN latency/packet loss, authentication services, full modpacks, shader packs, sustained heavy loads or every craft design. All worlds and instances were disposable; user worlds and production JARs were not modified.
- Final craft visual rerun passed all six stages again. Reviewed unobstructed assembled-propeller views from both clients; regular bearing and merged andesite-finish views were also inspected. Screenshots retained in review/multiplayer/A and review/multiplayer/B.

## Public repository and clean-run CI — 2026-12-05

- Created the public `mouse0270/create-vector-controls` repository with the MIT license, issues, source/assets, contribution guide, draft release notes and hosting-page copy. No release or tag was published.
- GitHub Actions run https://github.com/mouse0270/create-vector-controls/actions/runs/47552293611 passed on both ubuntu-latest and windows-latest, from fresh hosted runners using JDK 21 and the checked-in wrapper. This extends the earlier local-only portable-build evidence to Linux and clean Windows CI.
- Both jobs validated the wrapper, built the mod, ran the default steering/resource checks, staged only the production JAR plus SHA256SUMS.txt and uploaded development artifacts. Actions are pinned to verified upstream commit SHAs; workflow permissions are read-only and there is no automatic publishing job.
- Local checks also validated YAML, documentation links, artifact/checksum generation and the source upload allowlist. Worlds, logs, copied dependencies, decompiled references, local launch helpers and test JARs are excluded from source upload. The gameplay implementation is unchanged.

## Namespace cleanup (2026-12-05)

Only the `vectorcontrols` namespace and `vectorcontrols-server.toml` config are now supported. Removed the pre-release registry aliases, migration-only test/tool, and renamed the main Java class to `VectorControls`. Earlier migration validation entries below/above are historical and no longer describe supported behavior. Current block IDs and display names are unchanged.

`clean build integrationTestJar runRecipeTestServer` passed: 196,846 steering assertions, recipe unlock integration checks, and release packaging checks. The packaging check now scans every JAR entry name and contents for the retired namespace. The dedicated server generated `vectorcontrols-server.toml`. Updated the profile and manual development-client production JARs; no test JAR was installed in either.


## Frequency plate ordering correction (2026-12-05)

Compared the installed Create 6.0.10 RedstoneLinkFrequencySlot offsets with its transmitter model, texture UVs, and blockstate rotations. The UP model rotates 180 degrees around Y, putting the red plate at the first-frequency offset (z=10.5/16). Our shared renderer had used blue for that first frequency. Corrected plate selection for all standalone and bearing variants; network keys, saved NBT, hit positions, and controller pairing are unchanged.

`build` passed, including exhaustive steering and release-resource checks. Confirmed both bearing renderers use the corrected shared slot renderer. In-game visual review of this correction remains pending. The corrected production build is the candidate for the development client and draft beta release.
