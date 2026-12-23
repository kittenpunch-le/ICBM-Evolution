# ICBM Evo

ICBM Evo brings intercontinental ballistic missiles to Minecraft 1.21.1, along with the explosives to put in them and the machines to launch them. It starts with slightly better TNT and ends with a black hole.

It is an unofficial continuation of [ICBM-Classic](https://github.com/BuiltBrokenModding/ICBM-Classic), a mod for Minecraft 1.12.2, on NeoForge. It also fits into the modpack All the Mods 10.

> **Not an official release.** ICBM Evo is based on ICBM-Classic by Built Broken Modding, but it is not made or endorsed by them. Please report problems [here](https://github.com/kittenpunch-le/ICBM-Evolution/issues) and not to the original team. See the [credits](#credits).

**AI Usage Disclaimer:** This port project makes use of AI assistance - mainly Qwen4 and Claude Opus 5.6. All features are directed and tested by a human!

## What is in it

### Explosives

There are 23 explosives in four tiers. Each one comes as a block, a minecart, a missile and a bomblet for cluster missiles. Those of tier one can also be thrown as grenades.

| Tier | Explosives |
|---|---|
| 1 | Condensed, shrapnel, incendiary, debilitation, chemical, anvil, repulsive, attractive, colors, smoke |
| 2 | Fragmentation, contagious, sonic, breaching, thermobaric |
| 3 | Nuclear, EMP, exothermic, endothermic, antigravitational, ender |
| 4 | Antimatter, red matter |

A nuclear blast reaches 50 blocks and leaves radiation behind. Antimatter clears everything within 55 blocks except for bedrock. Red matter is a black hole that keeps eating until nothing is left in reach, and antimatter is the way to get rid of it.

### Missiles

- **Explosive missiles** for every explosive.
- **Surface-to-air missiles** hunt down other missiles.
- **Cluster missiles** open above the target and drop bomblets, grenades or other items.
- **Item holder missiles** use the item they carry on whatever they hit.
- **Parachutes and balloons** let blocks, items and mobs down gently.

You can also ride a missile. That is not a recommendation.

### Machines

- **Launcher:** pads, screens, frames and connectors that touch each other work as one. Missiles fly in a high arc, up to 10,000 blocks.
- **Cruise launcher:** turns to the target and fires straight at it.
- **Radar station:** shows missiles up to 500 blocks away and warns with a redstone signal. Surface-to-air missiles on the same frequency launch by themselves.
- **EMP tower:** drains the power of machines and items around it and knocks missiles out of the sky.

### Tools and blocks

- Rocket launchers, a laser range finder, a remote detonator, a laser designator, a defuse kit, an antidote and a battery.
- Reinforced concrete and glass to hide behind, and spikes.

## Install

1. Install [NeoForge](https://neoforged.net/) 21.1 for Minecraft 1.21.1.
2. Put the ICBM Evo jar into the `mods` folder. For multiplayer, the server and every player need it.

There is no download page yet. To build the jar yourself, install Java 21 and run `gradlew jar`. The jar is in `build/libs` after that.

No other mods are needed. With JEI installed you can look up all recipes, including how to fill and empty missiles.

## Your first launch

1. Craft a missile module together with an explosive block to get a missile.
2. Place a launcher pad with open sky above it, and a launcher screen next to it.
3. Give the launcher power. A launch takes 1,200 FE, from a cable or a battery in the screen.
4. Right-click the pad with the missile to load it.
5. Open the screen, enter a target that is at least 10 blocks away, and launch.

Try it far away from anything you want to keep.

## Settings and commands

Blast sizes, damage, ranges and power costs are in `config/icbm_evo-common.toml`. These matter most on a server:

| Setting | Default | What it does |
|---|---|---|
| `protect_claims` | `true` | Blasts and missiles leave claimed land alone |
| `antimatter_breaks_bedrock` | `false` | Antimatter also removes bedrock |
| `requires_power` | `true` | Machines need power to work |
| `blast_ms_per_tick` | `25` | Time per tick that large blasts may take. Lower is smoother, higher is faster |

Operators can use `/icbm blast trigger <explosive> <scale>` to set off a blast, and `/icbm remove all` to remove everything the mod has in the air or going off.

## All the Mods 10

ICBM Evo works like a part of the modpack, for personal use. It is not part of the official pack. Everything below is in the jar, apart from the quests.

- **Claims:** blasts, red matter, EMPs and missiles leave land alone that a claim mod protects from explosions, such as FTB Chunks and MineColonies. Turn it off with `protect_claims` in `config/icbm_evo-common.toml`. Blocks in the tag `icbm_evo:blast_proof` can never be destroyed.
- **Materials:** where other mods have steel, plates, wires and circuits, those are used, and the mod's own are hidden and can't be crafted.
- **Radiation:** nuclear blasts leave Mekanism's radiation behind instead of radioactive blocks. Set its strength with `nuclear_mekanism_radiation`. It ignores claims, the same as radiation from a reactor.
- **Recipes:** nuclear explosives need plutonium pellets and an ultimate control circuit, antimatter needs vibranium, and red matter needs unobtainium-vibranium alloy and an ATM Star. Only with Allthemodium, AllTheTweaks and Mekanism installed.
- **Power:** machines take Forge Energy from any side, and their screens show how much comes in. The front of a Mekanism energy cube has to face the machine.
- **Jade** shows what machines are doing.
- **ComputerCraft:** the peripherals are `icbm_launcher_screen`, `icbm_cruise_launcher`, `icbm_radar` and `icbm_emp_tower`. For example `peripheral.find("icbm_radar").getMissiles()`.
- **Quests:** see [atm10/README.md](atm10/README.md).

## Changes

See [CHANGELOG.md](CHANGELOG.md) for everything that changed since ICBM-Classic, and for what has not been tested yet.

## Credits

This project is built on the work of the people who made ICBM and ICBM-Classic. The ideas, the design and nearly all of the textures, models and sounds are theirs. Thank you!

- Original project: [ICBM-Classic](https://github.com/BuiltBrokenModding/ICBM-Classic) by Built Broken Modding (BBM)
- Original downloads, for older versions of Minecraft: [Modrinth](https://modrinth.com/mod/icbm) and [CurseForge](https://www.curseforge.com/minecraft/mc-mods/icbm)
- Assets: [ASSET_CREDITS.md](ASSET_CREDITS.md) is the original list of who made which file. Its paths are those of ICBM-Classic.

### Team of ICBM-Classic

| Name        | Github                           | Role                                                     |
|-------------|----------------------------------|----------------------------------------------------------|
| bl4ckscore3 |                                  | BBM Staff, Supporting dev                                |
| Robin       | https://github.com/DarkGuardsman | Owner of BBM and Primary Developer, Original co-dev 2011 |
| GHXX        |                                  | BBM Staff, Supporting dev                                |
| Dmod        |                                  | BBM Staff, DevOps                                        |

### Contributors to ICBM and ICBM-Classic

See the git history of ICBM-Classic for the complete list. The following list is more specific contributions for visibility.

| Name      | Github                       | Role                                |
|-----------|------------------------------|-------------------------------------|
| Calcalvia | https://github.com/calclavia | Original Author, 2010 - 2014        |
| kmecpp    |                              | 1.7.10 support and bug fixes        |
| Graugger  |                              | Assets                              |
| M1W3st    |                              | 1.7.10 Grenade textures             |
| Tgame14   | https://github.com/tgame14   | Co-Dev, 1.5.2 versions              |
| LetterN   |                              | 1.12.2, launcher firing delay logic |
| Vexatos   | https://github.com/Vexatos   | Translations                        |

## License

The code of ICBM-Classic is under the MIT License, Copyright (c) 2023 Built Broken Modding. The code of this port is under the MIT License as well, see [LICENSE](LICENSE).

The textures, models and sounds are **not** under the MIT License. They belong to their authors, see [ASSET_CREDITS.md](ASSET_CREDITS.md) and the [asset license of ICBM-Classic](https://github.com/BuiltBrokenModding/ICBM-Classic/blob/prod/1.12/src/main/resources/assets/icbmclassic/LICENSE.md).

## Development

- `gradlew runGameTestServer` runs the automatic in-game tests. Add `-Pwith_mekanism` to also test missiles in Mekanism's teleporters, or `-Pwith_atm10` to test together with the pack's versions of Mekanism, FTB Chunks, Powah, ComputerCraft and others.
- `gradlew runClient` with the environment variable `ICBM_SHOTS` set to an empty text takes pictures of everything the mod draws and saves them in `runs/client/screenshots`. Set it to the name of a scene, such as `machines` or `gui`, to only take those.
- The scenes `save` and `save2` leave and reopen a world while machines, missiles and blasts are busy, and log what changed as `SAVECHECK`.
- `gradlew jar` builds the mod into `build/libs`. The tests and the picture tool are left out.
