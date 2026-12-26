# Stellar Damage Indicators

A modern, dark-blue space themed take on ToroHealth, drawn with UniGUI. Client-side only.

## Supported versions

| Minecraft | Loaders | Java |
|-----------|---------|------|
| 1.7.10    | Forge with lwjgl3ify (GTNH setup) | 21+ |
| 1.12.2    | Cleanroom | 25 |
| 1.20.1    | Fabric, Forge | 17 |
| 1.21.1    | Fabric, Forge, NeoForge | 21 |
| 26.1.2    | Fabric, NeoForge, Forge | 25 |
| 26.2      | Fabric, NeoForge, Forge | 25 |
| 26.3      | Fabric, NeoForge, Forge | 25 |

Each Minecraft version and loader has its own jar, named `stellarindicators-<loader>-<minecraft>-<version>.jar`.
Install it together with the matching **UniGUI** jar, version 1.9.0 or newer (and Fabric API on Fabric).

On 1.7.10, UniGUI also needs **lwjgl3ify** and **UniMixins**, which run the game on Java 21 or newer. A plain Java 8
Forge 1.7.10 instance cannot run this mod.

## Features
- **Target panel** for the mob under your crosshair (up to 32 blocks): animated 3D portrait, name + type tag
  (Hostile / Passive / Neutral / Boss / Player), glossy health bar with a delayed damage "trail",
  health numbers (`14.5 / 20`), armor and armor toughness, health % and distance.
- **Floating damage numbers** (pink-red) and heal numbers (mint) that pop, rise and fade. Big hits (30%+ of max HP) are larger and gold-tinted.
- **Health bars over mobs** that were recently hurt and over your current target.
- **Health style:** show health as a **Bar**, vanilla-style **Hearts** (up to two rows of 10; big mobs scale so each heart is a larger share), or **Both**. Switch it with the Style button in the HUD editor or `healthStyle` in the config.
- **Vanilla icons:** heart and armor icons are read from the game's own HUD textures, so resource packs (custom hearts included) restyle them.
- **Movable / resizable HUD:** press **H** (rebindable in Controls) or type `/stellarhud`. Drag the panel, scroll to resize, Style / Reset / Done.
- Everything toggleable in `config/stellarindicators.cfg` (1.12.2 also has Mods > Stellar Damage Indicators > Config).

## Build
Gradle downloads everything, including the right JDKs (17, 21, 25) and UniGUI (from Modrinth's Maven).

- `gradlew buildAll` builds every version and loader and copies all jars to `build/all-jars/`.
- `gradlew :1.21.1-fabric:build` builds one version/loader; its jar lands in `versions/1.21.1/fabric/build/libs/`.
  Run `gradlew projects` to list them all. 1.12.2 is `gradlew :cleanroom-1.12.2:build` and 1.7.10 is `gradlew :gtnh-1.7.10:build`.
- To build against another UniGUI release, change `unigui_version` in `gradle.properties`.

## Layout
- `core/` – the target panel, HUD editor, damage numbers, world bars, trackers and config. Only uses UniGUI's
  version-independent API, so it is shared by every Minecraft version.
- `versions/modern/common/` – Minecraft 1.20.1+ code shared by every loader (entity data, ray test, events glue).
- `versions/<minecraft>/common/Compat.java` – the few calls that differ between Minecraft versions.
- `versions/<minecraft>/<loader>/` – loader entry point and mod metadata; `version.properties` holds versions.
- `versions/26.x/` – shared by 26.1.2, 26.2 and 26.3; `versions/26.*/common/VersionCompat.java` has what differs.
- `versions/1.12.2-cleanroom/` – the Cleanroom 1.12.2 adapter (its own Gradle build, included from the root).
- `versions/1.7.10-gtnh/` – the 1.7.10 adapter, built with RetroFuturaGradle (also its own included build).

## Credits and license
- Inspired by and partly ported from **ToroHealth** by ToroCraft (GPL-3.0): the crosshair ray test and the
  client-side health-diff approach to damage numbers. This mod is therefore released under **GPL-3.0** (see `LICENSE`).
- UI drawn with **UniGUI** by Sixik (LGPL-3.0), used as a separate mod dependency and not bundled.
- Damage Indicator background from Unsplash.
