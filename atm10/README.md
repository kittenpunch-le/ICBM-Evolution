# ICBM quests for All the Mods 10
A quest chapter "ICBM" for the Tech group of the quest book. FTB Quests reads its quests from the config folder, so they can't be part of the mod's jar. Everything else (recipes, claims, tooltips, computers) is in the jar.

For personal use in your own copy of the pack. It is not part of the official All the Mods 10.

## Install
1. Put the ICBM jar into the `mods` folder of the pack.
2. Copy the `config` folder from here into the folder of the pack instance, the one that already has a `config` folder, and let it merge. This adds two files and replaces none:
   - `config/ftbquests/quests/chapters/icbm.snbt`
   - `config/ftbquests/quests/lang/en_us/chapters/icbm.snbt`
3. Restart the game, or run `/ftbquests reload` in an open world. On a server the files belong into the server's `config` folder.

After loading, the second file is renamed to `icbm.snbt_merged`. That is normal: the pack's FTB Quests Lang Splitter copies the text into its own `en_us.snbt`.

An update of the pack may replace the config folder. Copy the files again in that case.

## Remove
Delete the two files (the second one may be called `icbm.snbt_merged`) and restart. The text left in `lang/en_us.snbt` does nothing without the chapter.
