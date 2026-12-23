# ICBM-Evolution
An attempt to port over ICBM-Classic to 1.21.1 with full functionality.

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

## Development
- `gradlew runGameTestServer` runs the automatic in-game tests. Add `-Pwith_mekanism` to also test missiles in Mekanism's teleporters, or `-Pwith_atm10` to test together with the pack's versions of Mekanism, FTB Chunks, Powah, ComputerCraft and others.
- `gradlew runClient` with the environment variable `ICBM_SHOTS` set to an empty text takes pictures of everything the mod draws and saves them in `runs/client/screenshots`. Set it to the name of a scene, such as `machines` or `gui`, to only take those.
- The scenes `save` and `save2` leave and reopen a world while machines, missiles and blasts are busy, and log what changed as `SAVECHECK`.
- `gradlew jar` builds the mod into `build/libs`. The tests and the picture tool are left out.
- JEI is optional. It shows how to fill and empty missiles, parachutes and balloons.
