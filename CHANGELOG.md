# Changelog

## Unreleased — first 0.1.0 beta

### Added

- Vector Andesite, Wooden, Smart and Underwater Propellers, plus Vector Propeller and Gyroscopic Propeller Bearings.
- Four wireless analog steering channels, Link Controller pairing through frequency plates, and inversion of both steering axes.
- Native Aeronautics behavior for airborne variants, including Smart and gyroscopic leveling.
- Standalone underwater propulsion, automatic 2x2 grouping, shared controls and a rear shaft input on every member.
- Reusable Andesite Alloy / Brass Ingot finish switching for single and grouped underwater propellers, retained through saving and item drops.
- Recipes, recipe-book unlocks, Create tooltips and goggles statistics, and the Vector Propellers creative-tab section.
- 21 localized English Ponder scenes and the purple Vector Andesite mod icon.
- Portable Java 21 / Gradle build, automated checks and opt-in integration tests.

### Compatibility

- Minecraft 1.21.1 / NeoForge; requires Create, Aeronautics/Simulated and Sable on client and server.
- No dependency on Deep Seas or Propulsion.
- Use only the `vectorcontrols` namespace and `vectorcontrols-server.toml` config. Removed pre-release registry aliases and the legacy config filename; current block IDs are unchanged.

Fixed frequency plate colors to match Create Redstone Links: red is the first frequency and blue is the second. Saved frequency pairs and controller bindings are unchanged.

Published on [GitHub](https://github.com/mouse0270/create-vector-controls/releases/tag/v0.1.0). See the [release notes](docs/releases/0.1.0.md) and [release checklist](docs/RELEASE_CHECKLIST.md).
