# Vector 16x for Minerite 26.2

In Minecraft's resource pack menu, put **Vector 16x - Minerite PvP** above **Vector Nightfall 32x - Minerite 26.2** in the selected list. Keep Nightfall selected and keep its filename. The existing Fabric helper recognizes that file and lets the highest selected local textures take priority over the duplicate Minerite textures. The 16x overlay supplies artwork for all 448 of Nightfall's texture paths. It relies on Nightfall for the private Vector icon models.

This is a local overlay for the supplied pack collection. It includes 38 item textures from the supplied PsyKoZ Halloween ZIP, including XP drops, scrolls and portals. The remaining artwork uses the pixel grids and palettes in this folder. The preview images are renders of the generated sprites. The Minecraft player and the custom Ultralight screens are outside these previews.

## Customization

- Edit the mineral colors in `Minerals.java` and the per-pixel deposits in `Deposits.java`. Gray mine surfaces use RGB 64 on all channels.
- The four hidden world ores are listed in `Vector16.HIDDEN`. Their item definitions use separate visible icons. The pack does not make any blocks transparent.
- The GUI uses the native 26.2 sprite sizes. World glints take short steps between long pauses. Nexo inventory faces stay still.
- `Preview.java` renders the mine, inventory and tier sheet. `Gallery.java` and `Wall.java` are earlier design checks.

## Rebuild with JDK 25

Run from the repository root with `$nightfall` and `$halloween` set to the paths of the Nightfall and supplied PsyKoZ V1.3 archives.

```powershell
$out = Join-Path $PWD 'build\vector16'
New-Item -ItemType Directory -Force -Path $out | Out-Null
$files = (Get-ChildItem -LiteralPath 'art\vector16' -Filter '*.java').FullName
javac -encoding UTF-8 -d $out $files
java -cp $out Vector16 $nightfall $halloween $out
java -cp $out Preview $nightfall $halloween "$out\previews"
```

The shared test harness in `art/nightfall/checks` takes the 16x ZIP as the pack under test. Pass the original Nightfall ZIP last in the list of lower-priority packs. The checks exercise both cached and simulated live Minerite packs with 16x selected and deselected. They check sprite decoding, PNG and metadata resolution, model redirects, and exact matching of the hidden world ore textures to stone.
