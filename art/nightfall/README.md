# Vector Nightfall 32x

Nightfall is a resource pack for Minecraft Java 26.2, resource format 88. It adds 20 Minerite ore families, three dust deposits, the two types of soul bedrock, fallen leaves, vanilla ores and terrain, mining items, HUD sprites and container backgrounds. The optional Fabric helper lets the local artwork show through Vector's cached Minerite pack or a matching live server pack.

## Use

Keep the ZIP name **Vector Nightfall 32x - Minerite 26.2.zip** unchanged. After restarting Minecraft, choose it in Resource Packs and put it above Kiru and Absolute. Leave Vector ore styles on **Pack** for the ores you want Nightfall to control. Deselecting the ZIP restores the usual pack stack. The helper has no tick or render hook.

The cyan and violet lighting is painted into the textures. It does not emit world light. Resource packs can change the Minecraft HUD and containers. Vector screens rendered separately in Ultralight keep their own layout.

## Artwork

All sprites are drawn from code. The supplied Halloween archive and the local Minerite pack provided file naming, dimensions and model references for compatibility. No server archive, shader, account data, imported pickaxe or font is bundled. The transparent server menu spacer stays invisible.

The 448 PNG texture paths include separate atlas copies and 60 static textures for Vector's 54 ore and ingot icons. The 50 animated sprites use Minecraft animation metadata. The pack icon is counted separately. Preview images are renders of the same pixels.

## Rebuild on Windows

From this repository root, use JDK 25. The art and previews have no external dependencies.

```powershell
$art = (Resolve-Path 'art\nightfall').Path
$out = Join-Path $PWD 'build\nightfall'
New-Item -ItemType Directory -Force -Path $out | Out-Null
$files = (Get-ChildItem -LiteralPath $art -Filter '*.java' -File).FullName
javac -encoding UTF-8 -d $out $files
java -cp $out NightfallPack $out
java -cp $out Showcase "$out\previews"
```

For the helper, set `$runtime` to the current Minecraft 26.2 Loom main runtime classpath. The pack builder writes the texture allowlist used here.

```powershell
javac -proc:none -cp "$runtime" -d "$out\compat" "$art\compat\*.java"
jar --create --file "$out\vector-nightfall-compat-1.0.0+26.2.jar" --date=2026-12-13T00:00:00Z -C "$out\compat" vector -C "$art\compat" fabric.mod.json -C "$art\compat" nightfall.mixins.json -C "$out" nightfall-textures.txt
```

## Verification

The harness in `checks` initializes Fabric's client class loader in an isolated folder and stops before the Minecraft game loop. TestLoader accepts the compiled LoadCheck directory, ZIP, downloads directory, cached Minerite archive and optional local packs in ascending priority. Put Fabric API, Vector beta 85 and the compatibility JAR in the test folder's mods directory. The harness uses the same cached archive to simulate a live server push without making a network request. It exercises both selected and deselected states, source ordering, enumeration, PNG decoding, animation metadata, GUI scaling, item definitions and preservation of server resources.
