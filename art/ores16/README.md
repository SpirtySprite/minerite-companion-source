# Minerite ores and gray walls · 16×16

Vector 2.0.0 and later recognize the selected ZIP directly. Keep the filename `Vector Nightfall 32x - Minerite 26.2.zip`. In the resource pack list, look for the diamond ore icon and **ORES + GRAY WALLS • 16x**. Select it above Kiru and leave the separate **Vector 16x - Minerite PvP** pack disabled. Deselecting Nightfall restores the server's textures on the next resource reload.

## What stays in the base packs

- Minerite uses separate world sprites and inventory aliases in 26.2. Only world ore sprites under `minerite/textures/items` belong in this ZIP. Never include the inventory atlas, fragments, ingots, item definitions or interface graphics.
- Vanilla ore blockstates use dedicated world models under `vector_ores`. Inventory models continue to use their existing sprites.
- Gold, deepslate gold, Nether gold and Nether quartz use their host block models and blend into the flat gray walls.
- The ore artwork comes from the original pixel maps and color palettes in `Strata.java`. The combined build imports exactly 53 wall textures, five block models and their blank particle sprite from the earlier Vector 16x ZIP. Inventory items, HUD assets and old ores are excluded.

## Build from the repository root with JDK 25

```powershell
$lab = "build/vector-mineral-lab"
$classes = "$lab/oreclasses"
$files = (Get-ChildItem -LiteralPath 'art/ores16' -Filter '*.java').FullName
javac -encoding UTF-8 -d $classes $files
java -cp $classes OresOnly "$lab/walls16" "$lab/classic/Vector 16x - Minerite PvP.zip"
java -cp $classes OreView "art/ores16/ores.png"
```

Omit the final ZIP argument and use a separate output directory to reproduce the earlier ores-only version. The build only writes the preview and a staged archive. It never writes to the game profile.

## Verification

`checks/LoadCheck.java` runs through the Fabric bootstrap in `../nightfall/checks/TestLoader.java`. Use a separate test directory with the matching Fabric API and Vector 2.0.0 or later. Leave the standalone Nightfall helper out of this test so it exercises the built-in support. Pass the probe class directory, the staged ZIP, the downloads folder, the cached server archive, then the lower packs in ascending priority. Leave both earlier Vector art packs out of the lower stack.

The probe compares the disabled and enabled resources under both preload and server-pack ordering. It decodes the sprites, checks blockstates and models, and compares the 40 ingot and fragment textures with the server archive byte for byte.
