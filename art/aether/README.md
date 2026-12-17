# Aether wings for Vector

Open any of the three .bbmodel projects in Blockbench as a Generic Model. The project embeds its own texture and five animations. Vespera has articulated ribs and a flexible sail, Alcyon has three rows of hinged feathers, and Iolite has nine floating crystals per side.

In the wardrobe, choose **Ailes** and preview the first three entries. With automatic deployment, these pairs stay spread at rest, fold while crouching and play their individual flourishes on takeoff. The explicit open and folded settings remain available. The cosmetic is visible locally.

## Regenerating the files

Use Python 3 with numpy, Pillow, moderngl and a working OpenGL 3.3 context. Run from the repository root with these dependencies on the Python path.

```powershell
python art/aether/wings.py
python art/aether/inspect_pose.py
python art/aether/studio.py --animate
.\gradlew.bat --offline jar check
```

The Python source owns the geometry, texture coordinates, materials and animation curves. The wings script regenerates both the editable projects and the MCOS meshes in assets/kiru/cosmetics. Save any manual Blockbench variations to another file before regenerating. Each authoring unit is 1/16 of a block. The mount sits on the body at (0, 21, 3.8) with positive Z toward the back.

The pose check samples every exported key against the center plane and a standing player's body at normal size. It also checks the reach of the mount at minimum size. The studio reads the exported MCOS files and renders the wardrobe portraits, lineup, optional animation and additional angles under build/aether. The mannequin and lighting are for the previews only. Java tests cover loading, skinning, deployment, clip transitions and wardrobe persistence.
