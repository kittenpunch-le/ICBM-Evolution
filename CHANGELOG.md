# Changelog

How Kittenpunch's ICBM Evolution got from ICBM-Classic for Minecraft 1.12.2 to version 1.0.0 for Minecraft 1.21.1. The first part lists what is different. The second part lists the steps in the order they were done.

## Unreleased

- The mod is called Kittenpunch's ICBM Evolution now. It was ICBM Evo before. The ID is still `icbm_evo`, so worlds and config files keep working.
- The mod list and the README now make clear that this is not a release of Built Broken Modding. They are named in the credits instead of as authors.
- The license file has the copyright notice of ICBM-Classic. It and the asset credits come with the jar.
- New textures for all building blocks, explosive blocks, spikes and radioactive blocks, and for most items.
- New textures for the launcher pad, connector, screen and frame, and a new 3D model for the frame.
- New textures and 3D models for the radar station, the EMP tower and the cruise launcher. The radar screen is animated. The cruise launcher is taller, its supports reach up to whatever missile it holds, and it needs three free blocks above it.
- New 3D models for all missiles that carry an explosive and the surface-to-air missile. The cores of the antimatter and red matter missiles are animated.
- New 3D models for both rocket launchers, all bomblets, the opened balloon and the launcher connector. Each bomblet has its own markings, and bomblets no longer fill half the screen when held. A mob hangs below the balloon instead of inside it.
- A new helmet for the space chicken.
- New sounds for antimatter, red matter, the nuclear and thermobaric blast, the EMP, the sonic blast, fire, gas, the beam of the endothermic and exothermic blast, missile launches and the EMP tower.
- Blasts hit when their sound does. Antimatter pulls everything in for 1.4 seconds, then goes silent and explodes. Red matter is a dark spot for 2.5 seconds before it opens. The nuclear and thermobaric blast start with a tremor of one second. Sonic and incendiary blasts take half a second.
- Red matter moans while it feeds. The sound follows it and fades away once it is gone. Turn it off with `audio` in the config, as before.
- A launcher connector lights up on all sides when it is connected to something. Before, only the side that touched the other block changed, where nobody could see it.

## 1.0.0 (2026-12-23)

The first full version. It was called 7.0.0 while it was in development.

**Updating from a 7.0.0 jar:** delete the old jar first. The game takes the higher version number if both are there.

| | Starting point | Now |
|---|---|---|
| Mod | ICBM-Classic 6.5.1 | ICBM Evo 1.0.0 |
| Minecraft | 1.12.2 | 1.21.1 |
| Mod loader | Forge | NeoForge 21.1 |
| Java | 8 | 21 |
| Mod ID | `icbmclassic` | `icbm_evo` |

### Brought over from ICBM-Classic

- **Explosives:** all 23, each with its own blast, as block, missile, minecart and bomblet. The 10 of tier one also come as grenades.
- **Missiles:** arcing flight, long flights through unloaded chunks, surface-to-air, cluster and held item missiles, riding on missiles, and cargo on parachutes and balloons.
- **Machines:** launcher base, screen, frame and connector as one network, cruise launcher, radar station and EMP tower, with their screens, power, radio channels and redstone.
- **Tools:** detonators, rocket launchers, defuser, radar gun, antidote and battery.
- **Blocks:** concrete, reinforced glass, glass button and pressure plate, spikes and radioactive blocks.
- **The rest:** recipes, loot tables, sounds, particles, status effects, damage types, config, tags and the `/icbm` commands.
- **Other mods:** JEI shows how to fill and empty missiles, parachutes and balloons. Missiles fly through Mekanism teleporters.

### Different from ICBM-Classic on purpose

- Every explosive has its own item ID, such as `nuclear_missile`, because Minecraft no longer has item subtypes.
- Machines need their full energy cost. In the original any charge above zero was enough.
- A battery in the launcher screen charges the whole launcher network, and the bar shows the energy of the network.
- The trigger range of the radar station has an effect now.
- `/icbm` uses the modern command syntax, and `/icbm remove explosions` also stops blasts that are already running.
- Large blasts are spread over many ticks, so the server keeps running. `blast_ms_per_tick` sets how much time they may take.
- Antimatter leaves bedrock and other unbreakable blocks alone. Turn on `antimatter_breaks_bedrock` for the old behaviour.

### New: protection

- Blasts, red matter, EMPs and missiles leave land alone that a claim mod protects, such as FTB Chunks. This is on by default. `protect_claims` turns it off.
- Blocks in the tag `icbm_evo:blast_proof` can never be destroyed.

### New: works with other mods

- **Power:** machine screens show how much power comes in. EMP tower extenders pass power and items on to the tower.
- **Materials:** steel, plates, wires and circuits of other mods are used where there are any, and the mod's own are hidden.
- **Jade:** shows what machines are doing.
- **ComputerCraft:** can control launchers, radar stations and EMP towers.

### New: only in All the Mods 10

For personal use. This is not part of the official pack.

- **Nuclear explosives** need plutonium pellets and an ultimate control circuit.
- **Antimatter explosives** need vibranium and antimatter pellets.
- **Red matter explosives** need an ATM Star, unobtainium-vibranium alloy and antimatter pellets.
- Nuclear blasts leave Mekanism's radiation behind instead of radioactive blocks. `nuclear_mekanism_radiation` sets its strength. Claims don't stop it.
- A quest chapter with 51 quests. It has to be copied in by hand, see [atm10/README.md](atm10/README.md).

### Not tested yet

- The full modpack with all of its mods at once.
- MineColonies, MFFS and Flux Networks.
- Allthemodium and AllTheTweaks. The recipes were tested with stand-in items.
- Sounds, and more than one player.

## Steps

All of these are from 2026-12-23. The codes are the commits.

1. **First port (`b3b4110`).** ICBM-Classic moved to NeoForge 1.21.1. It loaded, but much of it was simplified or missing: most entities were stubs, the blasts were approximations, there were only 9 placeholder recipes, and launcher screen, frame, connector and cruise launcher did nothing.
2. **Comparison with the original.** Every part of the port was held against the ICBM-Classic source to list what was missing or broken. Among the bugs were mirrored missile steering, invisible machines, items without names, and blocks that dropped nothing.
3. **Explosives, missiles and items (`fe4e2ba`).** Rebuilt from the original, with its numbers. Config, sounds, tags, loot, recipes and the first automatic in-game tests were added.
4. **Machines (`7963fa0`).** Launcher network, cruise launcher, radar station and EMP tower.
5. **What you see and hear (`2eafa1f`).** Models, machine screens, particles, engine sound and commands. A tool that takes pictures of everything the mod draws was added for checking.
6. **JEI and portals (`44d6fa0`, `d6753ce`).** JEI support, missiles through portals and Mekanism teleporters, and missiles that break leaves and glass.
7. **Saving (`fa2b3eb`).** A check that leaves and reopens a world in the middle of blasts and flights. Nothing was lost.
8. **Disconnect fixed (`62d67b4`).** Taking a filled cluster missile from the creative tab disconnected the player, because its contents were one stack of more than 99 items.
9. **All the Mods 10 (`6c6b504`).** Claim protection, shared materials, pack recipes, power through EMP tower extenders, Jade, ComputerCraft and the quest chapter. Also looked at with Sodium, Iris and a shader pack.
10. **Review of that work (`0577686`).** Shulker boxes and unopened loot chests thrown by a blast gave their contents twice. That is fixed. Gas, pushes, EMPs and held item missiles leave claims alone as well.
11. **Launch fixed (`ac1d6ab`).** Missiles lay flat for a moment when they were launched. They stand upright now.
12. **Radiation, ATM Star and bedrock (`b8f8e7c`).** The changes to nuclear, red matter and antimatter explosives listed above.
13. **Version 1.0.0.** New version number, this changelog, and everything merged into `main`.

There are 82 automatic in-game tests. They pass with the mod on its own and together with the main mods of the pack.

## Credits

ICBM was created by Calclavia. ICBM-Classic is by BuiltBrokenModding and its contributors, see the [README](README.md#credits) and the [original project](https://github.com/BuiltBrokenModding/ICBM-Classic).
