# Vector Prisme

Open any of the 40 .bbmodel files directly in Blockbench. Each file embeds its own texture, geometry, pivots, and timeline. Use Animate to play the named clips. The five wings include folded and open idle loops, unfurl, fold, and a one-shot flourish.

| File prefix | Set | Pickaxe |
| --- | --- | --- |
| glacier | Éclat polaire | Zéro absolu |
| hanami | Hanami | Mille pétales |
| elytrae | Élytrée | Chrysalide |
| polar | Polar | Brise-glace |
| umbra | Umbra | Lune pourpre |

The suffixes are wings, hat, bandana, waist, companion, wrist, ankle, and pickaxe. Wrist and ankle models are authored once on the right, then mirrored on the left by the player layer. The free models use 16 units per block. The pickaxe grip is centred just below its origin. Hand-specific placement and mirroring live in PrismPickaxes.java.

## Rebuilding the assets in the project

Run `python art/prism/forge.py` from the repository root with Python, Pillow, numpy, moderngl and a working OpenGL driver. This recreates all forty editable projects, runtime meshes and material atlases, and the Ultralight card art. Save hand edits under a different name before regenerating. The generator is the source for both Blockbench and the game and does not import changes from the .bbmodel files.

Run `python art/prism/gallery.py` to render the full collection sheet. Run `python art/prism/showcase.py` for the Éclat polaire turntable. The turntable includes a camera orbit during the open idle clip.

## In-game checks

The Gradle build runs CosmeticChecks for the attachment data, textures, animation transitions and pickaxe grip pivots. For the interactive check, use a fresh disposable profile.

```powershell
.\gradlew.bat --offline -PultralightPrototype -PwebUi -PprismSmoke -PreviewProfile=build/vector-design/profile-prism-review -PreviewWidth=1600 -PreviewHeight=900 runClient
```

Look for `PRISM_SMOKE_PASSED` and inspect the captures in build/prism. The check changes equipment and camera settings inside its test profile.
