# ICBM-Evolution
An attempt to port over ICBM-Classic to 1.21.1 with full functionality. Below is the original README from the ICBM-Classic mod along with the credits for the original devs who created this masterpiece.

**AI Usage Disclaimer:** This port project makes use of AI assistance - mainly Qwen4 and Claude Opus 5.6. All features are directed and tested by a human!

## Description

ICBM is a Minecraft Mod that introduces intercontinental ballistic missiles to Minecraft. But the fun doesn't end there! This mod also features many different explosives, missiles and machines classified in four different tiers. If strategic warfare, carefully coordinated airstrikes, messing with matter and general destruction are up your alley, then this mod is for you!

## Install

* Install latest stable forge
* Add mod to ./mods folder

## Download 

* Modrith: https://modrinth.com/mod/icbm
* Curse: https://www.curseforge.com/minecraft/mc-mods/icbm

## All the Mods 10
Works like a part of the modpack, for personal use. It is not part of the official pack. Everything below is in the jar, apart from the quests.
- **Claims:** blasts, red matter, EMPs and missiles leave land alone that a claim mod protects from explosions, such as FTB Chunks and MineColonies. Turn it off with `protect_claims` in `config/icbm_evo-common.toml`. Blocks in the tag `icbm_evo:blast_proof` can never be destroyed.
- **Materials:** where other mods have steel, plates, wires and circuits, those are used, and the mod's own are hidden and can't be crafted.
- **Radiation:** nuclear blasts leave Mekanism's radiation behind instead of radioactive blocks. Set its strength with `nuclear_mekanism_radiation`. It ignores claims, the same as radiation from a reactor.
- **Recipes:** nuclear explosives need plutonium pellets and an ultimate control circuit, antimatter needs vibranium, and red matter needs unobtainium-vibranium alloy and an ATM Star. Only with Allthemodium, AllTheTweaks and Mekanism installed.
- **Power:** machines take Forge Energy from any side, and their screens show how much comes in. The front of a Mekanism energy cube has to face the machine.
- **Jade** shows what machines are doing.
- **ComputerCraft:** the peripherals are `icbm_launcher_screen`, `icbm_cruise_launcher`, `icbm_radar` and `icbm_emp_tower`. For example `peripheral.find("icbm_radar").getMissiles()`.
- **Quests:** see [atm10/README.md](atm10/README.md).

## Changes

See [CHANGELOG.md](CHANGELOG.md) for everything that changed since ICBM-Classic on 1.12.2.

## Credits

Assets: [Credits.md](src/main/resources/assets/icbmclassic/Credits.md)

### Team

| Name        | Github                           | Role                                                     |
|-------------|----------------------------------|----------------------------------------------------------|
| bl4ckscore3 |                                  | BBM Staff, Supporting dev                                |
| Robin       | https://github.com/DarkGuardsman | Owner of BBM and Primary Developer, Original co-dev 2011 |
| GHXX        |                                  | BBM Staff, Supporting dev                                |
| Dmod        |                                  | BBM Staff, DevOps                                        |

### Contributors

See git history for complete list. Following list is more specific contributions for visibility.

| Name      | Github                       | Role                                |
|-----------|------------------------------|-------------------------------------|
| Calcalvia | https://github.com/calclavia | Original Author, 2010 - 2014        |
| kmecpp    |                              | 1.7.10 support and bug fixes        |
| Graugger  |                              | Assets                              |
| M1W3st    |                              | 1.7.10 Grenade textures             |
| Tgame14   | https://github.com/tgame14   | Co-Dev, 1.5.2 versions              |
| LetterN   |                              | 1.12.2, launcher firing delay logic |
| Vexatos   | https://github.com/Vexatos   | Translations                        |

## Development

- `gradlew runGameTestServer` runs the automatic in-game tests. Add `-Pwith_mekanism` to also test missiles in Mekanism's teleporters, or `-Pwith_atm10` to test together with the pack's versions of Mekanism, FTB Chunks, Powah, ComputerCraft and others.
- `gradlew runClient` with the environment variable `ICBM_SHOTS` set to an empty text takes pictures of everything the mod draws and saves them in `runs/client/screenshots`. Set it to the name of a scene, such as `machines` or `gui`, to only take those.
- The scenes `save` and `save2` leave and reopen a world while machines, missiles and blasts are busy, and log what changed as `SAVECHECK`.
- `gradlew jar` builds the mod into `build/libs`. The tests and the picture tool are left out.
- JEI is optional. It shows how to fill and empty missiles, parachutes and balloons.

### Tools

* Sonar https://sonarcloud.io/dashboard?id=BuiltBrokenModding_ICBM-Classic
