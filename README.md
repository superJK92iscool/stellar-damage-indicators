# Stellar Damage Indicators (Minecraft 1.12.2, Cleanroom)

A modern, dark-blue space themed take on ToroHealth, drawn with UniGUI.

## Features
- **Target panel** for the mob under your crosshair (up to 32 blocks): animated 3D portrait, name + type tag
  (Hostile / Passive / Neutral / Boss / Player), glossy health bar with a delayed damage "trail",
  health numbers (`14.5 / 20`), armor and armor toughness, health % and distance.
- **Floating damage numbers** (pink-red) and heal numbers (mint) that pop, rise and fade. Big hits (30%+ of max HP) are larger and gold-tinted.
- **Health bars over mobs** that were recently hurt and over your current target.
- **Health style:** show health as a **Bar**, vanilla-style **Hearts** (up to two rows of 10; big mobs scale so each heart is a larger share), or **Both**. Switch it with the Style button in the HUD editor or `healthStyle` in the config.
- **Vanilla icons:** heart and armor icons are read from the game's own HUD texture, so resource packs (custom hearts included) restyle them.
- **Movable / resizable HUD:** press **H** (rebindable in Controls) or type `/stellarhud`. Drag the panel, scroll to resize, Style / Reset / Done.
- Everything toggleable in `config/stellarindicators.cfg` or Mods > Stellar Damage Indicators > Config.

## Install
1. Cleanroom 1.12.2 instance.
2. Put **UniGUI (Cleanroom 1.12.2)** and `stellarindicators-1.12.2-1.0.0.jar` in `mods/`. Client-side only.

## Build
Needs JDK 25. Gradle downloads everything else, including UniGUI (from CurseForge via [Curse Maven](https://cursemaven.com)).
1. `gradlew build` (or `gradlew.bat build` on Windows) and the jar lands in `build/libs/`.

To build against a different UniGUI release, change `unigui_curse_file_id` in `gradle.properties` to that file's CurseForge file id.

## Credits and license
- Inspired by and partly ported from **ToroHealth** by ToroCraft (GPL-3.0): the crosshair ray test and the
  client-side health-diff approach to damage numbers. This mod is therefore released under **GPL-3.0** (see `LICENSE`).
- UI drawn with **UniGUI** by Sixik (LGPL-3.0), used as a separate mod dependency and not bundled.
- `space_bg.png` background supplied by the mod author.
