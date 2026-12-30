<div align="center">

# EcoMinions

**Minions that mine, farm, fish and fight for your players.**

[![Version](https://img.shields.io/github/v/tag/Auxilor/EcoMinions?sort=semver&style=for-the-badge&label=version&color=2ea44f)](https://ecohub.wiki/resources/ecominions)
[![Build](https://img.shields.io/github/actions/workflow/status/Auxilor/EcoMinions/build.yml?branch=master&style=for-the-badge&label=build)](https://github.com/Auxilor/EcoMinions/actions/workflows/build.yml)
[![Servers](https://img.shields.io/bstats/servers/31060?style=for-the-badge&color=informational)](https://bstats.org/plugin/bukkit/EcoMinions/31060)
[![Players](https://img.shields.io/bstats/players/31060?style=for-the-badge&color=informational)](https://bstats.org/plugin/bukkit/EcoMinions/31060)
[![Discord](https://img.shields.io/discord/452518336627081236?style=for-the-badge&label=discord&color=5865F2)](https://discord.gg/ZcwpSsE)

![Minecraft 1.21+](https://img.shields.io/badge/Minecraft-1.21+-62B47A?style=flat-square)
![Spigot, Paper and Folia](https://img.shields.io/badge/Spigot%20%7C%20Paper%20%7C%20Folia-supported-F7CF0D?style=flat-square)
[![License](https://img.shields.io/badge/license-GPLv3-lightgrey?style=flat-square)](LICENSE)

[Buy](#buy) · [Documentation](https://ecohub.wiki/wiki/ecominions) · [Features](#features) · [Build](#build) · [Discord](https://ecohub.wiki/discord) · [Donate](https://ecohub.wiki/donate)

</div>

---

## Features

- **Eight types.** Miners, farmers, woodcutters, slayers, fishing minions, collectors, feeders and breeders.
- **Upgrades.** Tiers that players buy one at a time, with any eco effect.
- **Fuel and compacting.** Fuel speeds a minion up, and compactor recipes turn bulk drops into blocks.
- **Levels.** Minions can level up as they work and store XP for their owner.
- **Offline catch-up.** Minions pay out the time their owner was away when they come back.
- **Custom content.** Works with blocks and items from ItemsAdder, Oraxen, Nexo and CraftEngine.

## Buy

| | |
| --- | --- |
| **EcoMinions** | [EcoHub](https://ecohub.wiki/resources/ecominions), [SpigotMC](https://www.spigotmc.org/resources/139818/), [BuiltByBit](https://builtbybit.com/resources/133261/), [VoxelShop](https://polymart.org/resource/10469) or [McModels](https://mcmodels.net/products/17945/ecominions/) |
| **Requires** | [eco](https://ecohub.wiki/resources/eco) 2027.01 or newer |
| **Minecraft** | 1.21 or newer |
| **Server** | Paper (recommended), Spigot or Folia |

Put EcoMinions and eco in `plugins/` and restart.

> [!IMPORTANT]
> **Coming from a version before 2027.01?** Back up your server and database, then update eco and all of your eco plugins
> together. Old and new versions do not work with each other. The [eco README](https://github.com/Auxilor/eco#download) has the
> details.

## Documentation

The [wiki](https://ecohub.wiki/wiki/ecominions) covers everything. Good places to start:

- [How to Make a Fuel](ecohub/ecominions/how-to-make-a-fuel.md)
- [How to Make an Upgrade](ecohub/ecominions/how-to-make-an-upgrade.md)
- [How to Make a Compactor Recipe](ecohub/ecominions/how-to-make-a-compactor-recipe.md)
- [How to Level a Minion](ecohub/ecominions/how-to-level-a-minion.md)
- [PlaceholderAPI](ecohub/ecominions/placeholderapi.md)
- [Commands and Permissions](ecohub/ecominions/commands-and-permissions.md)
- [Plugin Config](ecohub/ecominions/plugin-config.md)
- [Supported Plugins](ecohub/ecominions/supported-plugins.md)

## Build

You need Java 25 or newer to run Gradle.

```bash
git clone https://github.com/Auxilor/EcoMinions
cd EcoMinions
./gradlew build
```

### API

`build.gradle.kts`

```kotlin
repositories {
    maven("https://ecohub.wiki/maven/api/")
}

dependencies {
    compileOnly("wiki.ecohub:EcoMinions:2027.01")
}
```

Questions are welcome in the [Discord](https://ecohub.wiki/discord).

## License

EcoMinions is licensed under the [GNU GPLv3](LICENSE).

---

<div align="center">

### Our hosting partner

<a href="https://bearded.wtf/eco"><img src="https://ecohub.wiki/api/public/media/beardedhost-wide" alt="BeardedHost"></a>

</div>
