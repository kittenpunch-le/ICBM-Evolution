# ICBM-Evolution
An attempt to port over ICBM-Classic to 1.21.1 with full functionality.

## Development
- `gradlew runGameTestServer` runs the automatic in-game tests. Add `-Pwith_mekanism` to also test missiles in Mekanism's teleporters.
- `gradlew runClient` with the environment variable `ICBM_SHOTS` set to an empty text takes pictures of everything the mod draws and saves them in `runs/client/screenshots`. Set it to the name of a scene, such as `machines` or `gui`, to only take those.
- The scenes `save` and `save2` leave and reopen a world while machines, missiles and blasts are busy, and log what changed as `SAVECHECK`.
- `gradlew jar` builds the mod into `build/libs`. The tests and the picture tool are left out.
- JEI is optional. It shows how to fill and empty missiles, parachutes and balloons.
