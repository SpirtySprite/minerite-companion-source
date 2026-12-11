# Client interface inventory

The baseline is the workspace at the start of this redesign, including its existing cosmetics. The inventory follows Fabric's client entry point, registered key mappings, screen constructors, mixin targets and both render dispatchers. Names in backticks are source entry points. The built-in interface is French. The in-game interactions in [Lunar Client’s guide](https://www.lunarclient.com/news/getting-started-with-lunar-client) informed the floating workspace, direct access to controls and drag-to-place HUD.

| Entry point | Player-facing surfaces | Design and interaction coverage |
| --- | --- | --- |
| First title visit → `FirstLaunch.tick` | First-run setup, theme, HUD preset, individual modules, recommended presets, skip and finish | Floating three-step setup with direct step selection, selected states and quick start. Reopening setup starts from the player's enabled modules and preserves manual HUD placement unless they choose a preset. |
| Title / Escape → `FrontScreenMixin` and `FrontWeb` | Title, pause, profile, play and resume actions, utility shortcuts, other Minecraft actions, quit and disconnect | Live panorama or current world, centered identity and play actions with a separate utility dock. Native callbacks and disabled states remain attached to the original Minecraft controls. |
| Multiplayer → `CompanionBrowserMixin` | Server browser, saved servers, favourites, server add/edit, ping states, connection and confirmation | Shared frame, server browsing controls, favourites, empty search. The server thumbnail and address identify the server. |
| Native options and world-selection routes | Minecraft video, audio, language, accessibility, controls, resource packs, world list and confirmation pages | Minecraft retains its labels, lists, narration and hit boxes. The shared button, input and background hooks style standard controls reached through the front menu. |
| Right Shift → `HudEditor.playMenu()` → `HubScreen` | Module catalogue, categories, favourites, search, enable/disable, module configuration, custom names/icons, quick actions | Right Shift opens a draggable HUD canvas with a central Mods button. The mod browser uses icon tiles with separate gear and state controls. The inspector lets players switch between mods in the current selection, edit settings and appearance, or return to the same catalogue. Right-clicking a visible HUD readout opens its owning mod. Explicitly selected alternative layouts remain available. |
| Ctrl+K / Accès rapides → `QuickActionsScreen` | Search across features, commands, installed modules and extensions | Available directly during play and inside client screens. Keyboard-first destination picker with accent-insensitive filtering, arrow-key selection, Enter and return to origin. |
| Settings and individual module pages → `SettingsScreen` | General preferences, movement, scale, legibility, keyboard, themes, layouts, colours, custom fields, reset, extension settings and update preferences | Shared form, section index, cross-section search, focusable controls, disabled states, ranges, bounded paging and empty results. |
| Gameplay → `HudMixin`, `HudLayout`, `WebHud` | Session, objectives, crafting, ore alerts, FPS, coordinates, inventory, balance, gems, prestige, blocks per second and player status | Common typography, surfaces, spacing and emphasis across renderers. FPS and mining speed share a wrapping strip in automatic placement. Coordinates follow underneath, with room reserved for world-border values. Each panel can still be placed independently. An idle session has a compact clock row. Earnings and item rows appear when the session has data. |
| F10 / module hub → `HudEditor` | HUD canvas, handles, visibility, alignment, scale, opacity, styles, placement and reset | The canvas opens with the last live widgets and the selected panel. A compact dock opens a panel picker, context controls or alignment tools. All examples can be shown together. Automatic placement can be undone. |
| Chat, status and combat mixins | Chat feed, input, suggestions, hotbar, nameplates, crosshair, player list, boss/currency counters, rarity markers, ore banner, target outline and status | Shared neutral surfaces and readable selections. Item rarity, health, target, currency and server formatting retain their semantic colours. |
| Inventory, crafting and containers → `CompanionInventoryMixin`, `ServerMenuFactoryMixin`, `ServerMenuView` | Survival and creative inventories, crafting, recipes, storage, inventory shortcuts and their editor, icon picker, shulker preview, RPG dossier, lore and item tooltips | Shared slot and equipment frames, field focus, selection, inventory paper doll, anchored details and available-space handling. |
| Minerite container recognition → `MenuRules.Kind` | Servers, shop, ore index, upgrades, auctions, own listings, sell, balance rankings, autosell, ender chest, prestige, crafting, purchase confirmation and quantity | The variants share styled container and RPG rendering. Actual item slots, commands, prices, server actions and the original view shortcut remain available. |
| Seasonal module → `NoelCalendar`, `NoelScreen` | Hologram labels, discovery notification, title, action bar and calendar overlay on `/noel` | Calendar uses aligned day/code rows and a discovery count. Existing discovery, persistence and server command behaviour are retained. |
| Appearance and cosmetics → module hub / wardrobe | Live pickaxe studio and preview, ores, colour picker, gallery, hats, bandanas, wings, waist accessories, pets, wrists and ankles, outfit and equipment controls | Shared controls and stage chrome around the actual player, item and accessory previews. Bundled art, animations and third-party credits are retained. |
| Player tools → module and command wheel | Wheel, wheel settings, key assignment and conflict, look angles, camera lock, mining controls, zoom, block selection and rarity settings | Common controls, navigation, focus and selected/disabled states. Individual effects and key mappings remain under their existing settings. |
| Tracking and reference → module hub / shortcuts | Mining statistics, drop rates, history, alerts, storage references, crafting calculator, recipe and material details, pickaxe/objective setup, wiki and offline pages | Shared collection and detail views with paging or search as appropriate. The online wiki retains the publisher's content. |
| Mine de poche → `ClickerScreen` | Mine, upgrades, camp and progression, collections, inventory, pack opening, reset/confirmation and save states | Game-specific art and interaction remain inside shared navigation and control treatments. |
| Help and maintenance → settings / hub | Guide, patch notes, update checker and download consent, extension catalogue, permission prompts, add-on pages and errors | Shared library, form and dialog controls. The updater displays the installed/candidate version and supports a retry after failure. |
| Bundled presentation assets | Window title, Fabric display name/icon, key category and names, French UI copy, both embedded HTML surfaces, HUD/editor icons, fonts, logo, content packs, game and outfit artwork | `fabric.mod.json` supplies the display name for Java, the embedded documents and the packaged translations. `assets/kiru/textures/ui/client.png` is the client mark. The server artwork, glyph fonts, item icons, licences, third-party notices and historical release notes keep their attribution and identity. |

## Source coverage

The following inventory covers every named screen source, the HUD editor and generated add-on screens. Host game pages, overlays and container variants that share an implementation are listed above.

- **addons** — `AddonContentScreen`, `AddonsScreen`, `JavaAddonScreen`, `JavaAddons`, `NativeAddonsScreen`.
- **alerts** — `OreAlertsScreen`.
- **appearance** — `ColourPickerScreen`, `OreAppearanceScreen`, `OreStyleScreen`.
- **clicker** — `ClickerScreen`.
- **cosmetics** — `CosmeticCatalogScreen`, `WardrobePreviewScreen`, `WardrobeScreen`.
- **craft** — `CraftScreen`, `ExtraOwnedScreen`, `StorageScreen`.
- **front** — `CompanionServersScreen`, `FrontActionsScreen`, `FrontSettingsScreen`.
- **hud** — `ChatStyleScreen`, `CrosshairScreen`, `HudEditor`, `InventoryStyleScreen`, `NameplateScreen`, `PlayUiScreen`, `PlayerStatusScreen`, `ServerCountersScreen`, `SettingsScreen`, `UtilitySettingsScreen`.
- **menus** — `CompanionInventoryScreen`, `InventoryButtonEditorScreen`, `InventoryButtonOptionsScreen`, `InventoryButtonsSettingsScreen`, `InventoryIconPickerScreen`, `KiruCraftingScreen`, `KiruStorageScreen`, `RpgStorageScreen`, `ServerMenuSettingsScreen`.
- **modules** — `AppearanceScreen`, `AutoMiningScreen`, `BlockOverlayScreen`, `CameraLockScreen`, `CommandWheelScreen`, `CompanionGuideScreen`, `CosmeticsScreen`, `HubScreen`, `KeybindScreen`, `LookAnglesScreen`, `NoelScreen`, `PickaxePreviewScreen`, `PickaxeSettingsScreen`, `QuickActionsScreen`, `RarityScreen`, `SmartMiningScreen`, `WheelSettingsScreen`, `ZoomScreen`.
- **stats** — `DropRatesScreen`, `StatsScreen`.
- **ui** — `CompanionSettingsScreen`, `FirstLaunchScreen`, `HudPanelSettingsScreen`, `ModuleOptionsScreen`, `ThemeGalleryScreen`.
- **update** — `PatchNotesScreen`, `UpdateScreen`.
- **wiki** — `WikiBrowserScreen`, `WikiScreen`.

## In-game verification

| Environment | Exercised in the game client |
| --- | --- |
| Fabric 26.2, fresh local profile, 854 × 480 at GUI scale 2 | First-run setup, title and pause, vanilla options, module search and enable controls, the web module editor and native fallback, settings search, Ctrl+K navigation and return, cosmetics, inventory and the HUD editor. |
| Fabric 26.2, existing settings, 1280 × 720 at GUI scale 3 | Copied the existing module, HUD and pickaxe settings into an isolated game directory. Checked that setup stayed dismissed and captured the hub, settings and HUD against the original client at the same window and GUI scale. |
| Fabric 26.3, local world, 1280 × 720 and 1366 × 768 | Exercised the native and embedded HUD editors, panel selection, scaling, visibility and return to play. Checked compact and active mining sessions, live-to-example-to-live telemetry, player status and placement while walking. Opened inventory and inspected item details, shulker contents, shop, auction, ender chest and the 24-day calendar with local container fixtures. |

The original settings files in the workspace remained byte-identical to their saved baseline. The live-frame checks ran on Windows. Online server transactions, external wiki availability, remote add-on installation and production update downloads were outside the local walkthrough. The original and redesigned clients both log missing textures for some previously bundled pickaxe models.

Both offline Gradle builds passed all 42 repository verification tasks for their respective Minecraft versions. The packaged archives were checked for ZIP integrity, target metadata, UI classes, production assets, nested dependencies, translations, font licenses and third-party notices. The in-game review harness lives outside the distributed JARs.

The second navigation pass was also walked in Minecraft 26.3 on a fresh profile at 854 × 480, and in 26.2 on an existing profile at 1280 × 720. The walkthrough opened the launcher with Right Shift, entered the catalogue, returned to the launcher, and opened the HUD editor. It pinned and unpinned a module from the catalogue, opened its HUD settings directly and returned to the same catalogue. The HUD runs exercise both renderers.

[Previous build and current build at the same scale](../build/client-redesign/evidence/launcher-comparison.jpg) · [Current settings](../build/client-redesign/evidence/folio/settings.png) · [Current HUD editor](../build/client-redesign/evidence/folio/hud-editor.png) · [Original baseline comparison](../build/client-redesign/evidence/comparison.png) · [Inventory and calendar fixtures](../build/client-redesign/evidence/hud-inventory-263/rpg-review.jpg) · [Release checksums](../build/client-redesign/evidence/build-verification.txt)

## Lunar-style interface revision

The Right Shift canvas, category browser, tile state bands and mod settings flow follow the interactions illustrated in the [official Lunar mod walkthrough](https://www.lunarclient.com/news/lunar-clients-keystrokes-mod-explained). The client uses its own Strate artwork, settings, module registry and commands. The native fallback uses the same direct tile-opening and separate activation interactions. Custom layouts remain selectable.

The Minecraft 26.2 walkthrough used existing settings at 1280 × 720, GUI scale 3. The 26.3 walkthrough used fresh settings at 854 × 480, GUI scale 2. Both exercised Right Shift, direct HUD-to-mod editing, switching between mods, separate activation and gear actions, returning to the canvas, search, keyboard navigation and the native fallback. A separate 26.2 run dragged and resized the live session HUD with the mouse. Both Gradle builds passed the 42 repository checks, and the distributed JARs passed ZIP and packaged-resource verification.

[Compare with the GitHub checkpoint](../build/client-redesign/evidence/lunar-comparison.jpg) · [Right Shift](../build/client-redesign/evidence/lunar-final/world-hub.png) · [Mods](../build/client-redesign/evidence/lunar-final/hub.png) · [Mod editor](../build/client-redesign/evidence/lunar-final/module-workbench.png) · [Release checksums](../build/client-redesign/evidence/lunar-verification.txt)
