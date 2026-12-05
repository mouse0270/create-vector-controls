# Create: Vector Controls

<img src="src/main/resources/icon.png" alt="Vector Andesite Propeller on a purple background" width="128" align="right">

Wireless steering for Create Aeronautics propellers and bearings, plus a standalone underwater propeller. Power thrust with a shaft, steer with Redstone Links or a Link Controller, and invert both steering axes when your craft needs it.

**0.1.0 Beta is available.** [Download the first beta](https://github.com/mouse0270/create-vector-controls/releases/tag/v0.1.0). In-game review is complete; see the release notes for supported versions and known limitations.

## Features

- **Six Vector blocks:** Andesite, Wooden, Smart and Underwater Propellers; Propeller Bearing and Gyroscopic Propeller Bearing.
- **Four analog steering channels:** Left, Right, Down and Up. Combine inputs for diagonal steering, or invert both axes without changing the frequencies.
- **Native Link Controller pairing:** click a frequency plate with a controller, then press the controller key to bind it.
- **Automatic 2x2 underwater assembly:** four matching propellers become one larger rotor. A shaft connected to any rear input powers the assembly.
- **Cosmetic underwater finishes:** apply Andesite Alloy or a Brass Ingot to the housing. Materials are reusable, mechanics stay identical, and a 2x2 changes together.
- **21 Ponder scenes:** learn pairing, analog steering, inversion, underwater assembly, finishes and gyroscopic leveling.
- **Create integration:** recipes and recipe-book unlocks, Engineer's Goggles, and a Vector Propellers section in the Create Simulated tab.

## Requirements

Minecraft **1.21.1**, **NeoForge**, and Java **21**. Install Vector Controls on **both the server and every client**.

| Dependency | Tested version |
| --- | --- |
| NeoForge | 21.1.264 |
| Create | 6.0.10 |
| Create Aeronautics | 1.3.3 |
| Create Simulated | 1.3.3, included in the Aeronautics bundle |
| Sable | 2.0.6 |

Use compatible dependencies supplied by those projects. The metadata permits selected newer patch versions, but the versions above are the verified combination. **Deep Seas and Create Propulsion: Simulated are not required.** Fabric and older Minecraft versions are not supported by this build.

## Getting started

1. Upgrade an Aeronautics propeller/bearing with four Redstone Links and a Precision Mechanism. For the underwater propeller, use copper ingots in the four recipe corners, Redstone Links on the edges and a Precision Mechanism in the center.
2. Connect shaft rotation to power thrust. Set both items on a steering face's frequency plates; matching transmitting Redstone Links control that channel.
3. To pair a Link Controller, right-click a plate while holding the controller **without crouching**, then press the controller key you want to assign.
4. Hold right-click on the front hub to choose **Normal** or **Inverted** steering. On bearings, a short click still operates assembly/disassembly.
5. Hold **W** over an inventory item to Ponder. Hold **Shift** for its inventory summary; **crouch** to expand frequency information in the goggles overlay. Crouch follows your key binding.

Underwater blades need water to produce thrust. A 2x2 requires four propellers facing the same direction with matching blade reversal settings. Click the housing, away from frequency plates, to change its finish.

![Andesite-finish underwater propeller](docs/images/underwater-andesite.png)

## Compatibility and limitations

The Aeronautics variants retain their native propulsion behavior, with wireless steering added. Gyroscopic bearings keep their native leveling and redstone leveling lock. Underwater defaults are balanced against Deep Seas 3.4.8, but replacement is manual: this mod does not convert Deep Seas block IDs. Immersion rules differ, groups are limited to 2x2, and there are no entity-pushing water currents. See the [detailed guide](docs/GUIDE.md) for configuration and compatibility details.

The namespace is `vectorcontrols` and the server config is `vectorcontrols-server.toml`. Legacy development IDs and config filenames are no longer supported. Worlds already using the current IDs are unaffected. Replace the old add-on JAR rather than installing both names together.

## Build and contribute

With a full JDK 21 installed:

```sh
# Linux/macOS
sh gradlew build
```

```powershell
# Windows
.\gradlew.bat build
```

The wrapper downloads Gradle and pinned dependencies. The production artifact is `build/libs/vector-controls-1.21.1-0.1.0.jar`. Never distribute the separate `-tests.jar`. CI builds on Linux and Windows and uploads development artifacts; it does not publish releases.

Read [CONTRIBUTING.md](CONTRIBUTING.md), the [changelog](CHANGELOG.md), [validation results](VALIDATION.md), and the [release checklist](docs/RELEASE_CHECKLIST.md). [Report bugs or request features](https://github.com/mouse0270/create-vector-controls/issues).

## Credits and license

Created by **mouse0270**. Original project code and assets are [MIT licensed](LICENSE). Create, Aeronautics/Simulated and Sable provide the underlying systems and runtime resources. Propulsion inspired the steering controls; Deep Seas informed the underwater balance comparisons. Their code and assets are not relicensed by this project. See [CREDITS.md](CREDITS.md).
