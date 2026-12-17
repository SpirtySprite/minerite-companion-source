package kiru.swing.modules;

import kiru.swing.ui.ClientBrand;

import java.util.List;
import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import kiru.swing.hud.HubGeometry;
import kiru.swing.hud.HudLayout;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;


public final class HubScreen extends Screen {
    private record Module(String id, String name, String description, String category, java.util.function.Supplier<ItemStack> icon,
            String stateLabel, BooleanSupplier enabled, Runnable toggle, Runnable editor) {
        Module(String id,String name,String description,String category,Item icon,String stateLabel,BooleanSupplier enabled,Runnable toggle,Runnable editor){this(id,name,description,category,()->new ItemStack(icon),stateLabel,enabled,toggle,editor);}
        Module{var configured=enabled;enabled=()->RemoteModules.allowed(id)&&configured.getAsBoolean();var configuredToggle=toggle;toggle=()->{if(RemoteModules.allowed(id))configuredToggle.run();};var configuredEditor=editor;editor=()->{if(RemoteModules.allowed(id))configuredEditor.run();};name=kiru.swing.i18n.FrenchUI.text(name);description=kiru.swing.i18n.FrenchUI.text(description);stateLabel=kiru.swing.i18n.FrenchUI.text(stateLabel);category=ModuleCatalog.category(id);var view=kiru.swing.ui.UiOptions.current.module(id);if(!view.alias.isBlank())name=view.alias;}
    }
    private static final String[] CATEGORIES = ModuleCatalog.CATEGORIES;
    private static int lastCategory, lastPage;
    private static long nextDirectory;
    private final String directoryId=Long.toString(++nextDirectory);
    private static String lastQuery="", lastSelected="session";
    private String query=lastQuery;
    private net.minecraft.client.gui.components.EditBox search;
    private final List<net.minecraft.client.gui.components.AbstractWidget> resultWidgets=new ArrayList<>();
    private HubGeometry layout;
    private final kiru.swing.ui.SmoothScroll scroll=new kiru.swing.ui.SmoothScroll();
    private final java.util.Map<net.minecraft.client.gui.components.AbstractWidget,Integer> scrollWidgets=new java.util.LinkedHashMap<>();
    private int scrollPage=-1,indexCount;

    private List<Module> modules = List.of();
    private enum View { ALL, ENABLED, FAVOURITES }
    private record Scope(int category,View view){}
    private record Place(String first,double fraction,boolean end){}
    private final java.util.Map<Scope,Place> unfilteredPlaces=new java.util.HashMap<>();
    private List<Module> displayed=List.of();
    private Place pendingPlace;
    private View listView=View.ALL;
    private int category=lastCategory, page=lastPage;
    private String selected = lastSelected;
    private boolean compactDetail,openedSelection;
    private long policyRevision=RemoteModules.revision(),addonRevision=kiru.swing.addons.AddonManager.revision;
    @Override public void tick(){if(policyRevision!=RemoteModules.revision()||addonRevision!=kiru.swing.addons.AddonManager.revision){policyRevision=RemoteModules.revision();addonRevision=kiru.swing.addons.AddonManager.revision;rebuildWidgets();}}
    private final List<DetailLabel> labels = new ArrayList<>();
    private record DetailLabel(String text, int x, int y) { }
    private final Screen origin;
    public HubScreen() { this(null); }
    public HubScreen(Screen origin) { super(kiru.swing.i18n.FrenchUI.component("Modules · "+ClientBrand.name())); this.origin=origin; }
    @Override public void onClose(){minecraft.gui.setScreen(origin);}

    @Override protected void init() {
        var nextLayout=HubGeometry.fit(width,height);
        if(layout!=null&&!layout.equals(nextLayout)&&pendingPlace==null)pendingPlace=bookmark();
        layout=nextLayout;labels.clear();resultWidgets.clear();
        modules = List.of(
            new Module("quiettnt", "TNT discrète", "Masquer les particules, les débris, les flashs et les sons des explosions", "Affichage", Items.TNT,
                "Filtrer les effets",QuietTnt::enabled,QuietTnt::toggle,()->minecraft.gui.setScreen(new QuietTnt.Options())),
            new Module("atlas", "Atlas radar", "Explorer à votre hauteur et lire les relevés par chunk", "Affichage", Items.FILLED_MAP, "Activer",ChunkAtlas::visible,ChunkAtlas::toggle,()->minecraft.gui.setScreen(new AtlasOptions(false))),
            new Module("borders", "Bordures de chunks", "Afficher les limites sans F3 + G", "Affichage", Items.SCAFFOLDING, "Activer",ChunkAtlas::lines,ChunkAtlas::toggleLines,()->minecraft.gui.setScreen(new AtlasOptions(true))),
            new Module("petstudio", "Pet Studio", "Personnaliser un compagnon du serveur", "Apparence", Items.NAME_TAG, "Activer",PetStudio::enabled,PetStudio::toggle,()->minecraft.gui.setScreen(new PetStudio.Options())),
            new Module("crates", "Aura de coffres", "Détecter les clés et ouvrir les caisses Minerite à portée depuis un point fixe", "Commandes", Items.CHEST,
                "Ouvrir les coffres",CrateAura::active,CrateAura::toggle,()->minecraft.gui.setScreen(new CrateAuraScreen())),
            new Module("noel", "Calendrier de Noël", "Hologrammes à travers les murs et codes par jour dans /noel", "Affichage", Items.SPRUCE_SAPLING,
                "Codes de Noël", NoelCalendar::enabled, ()->NoelCalendar.enabled(!NoelCalendar.settings().enabled),
                ()->minecraft.gui.setScreen(new NoelScreen())),
            new Module("zoom", "Zoom", "Maintenir C et ajuster avec la molette", "Appearance", Items.SPYGLASS,
                "Zoom fluide", ()->SmoothZoom.settings().enabled,
                ()->{SmoothZoom.settings().enabled=!SmoothZoom.settings().enabled;ModuleSettings.save();},
                ()->minecraft.gui.setScreen(new ZoomScreen())),
            new Module("perspective", "Perspective libre", "Maintenir une touche pour tourner autour du personnage en vue F5", "Appearance", Items.ENDER_EYE,
                "Caméra libre", ()->Perspective.settings().enabled, ()->ModuleControls.toggle("perspective"),
                ()->minecraft.gui.setScreen(new PerspectiveScreen())),
            new Module("motionblur", "Motion Blur", "Flou de mouvement de la caméra avec prise en compte de la profondeur", "Appearance", Items.FEATHER,
                "Flou de mouvement", ()->ModuleSettings.data.motionBlur.enabled, ()->ModuleControls.toggle("motionblur"),
                ()->minecraft.gui.setScreen(new MotionBlurScreen())),
            new Module("textrules",ModuleCatalog.name("textrules"),"Remplacer des pseudos ou du texte à l’écran, avec couleurs Minecraft et arc-en-ciel animé &z","Apparence",Items.NAME_TAG,
                "Remplacer le texte",()->ModuleControls.enabled("textrules"),()->ModuleControls.toggle("textrules"),
                ()->minecraft.gui.setScreen(new TextRulesScreen())),
            new Module("nameplates", "Noms des joueurs", "Taille, fond et distance, avec les grades du serveur", "Appearance", Items.NAME_TAG,
                "Noms personnalis\u00e9s", ()->kiru.swing.hud.PlayUiSettings.get().nameplates.enabled,
                ()->{var s=kiru.swing.hud.PlayUiSettings.get();s.nameplates.enabled=!s.nameplates.enabled;kiru.swing.hud.PlayUiSettings.save();},
                ()->minecraft.gui.setScreen(new kiru.swing.hud.NameplateScreen())),
            new Module("playerstatus", "\u00c9tat du joueur", "Sant\u00e9, faim, armure et exp\u00e9rience", "Display", Items.GOLDEN_APPLE,
                "HUD personnalis\u00e9", ()->kiru.swing.hud.PlayUiSettings.get().status.enabled,
                ()->{var s=kiru.swing.hud.PlayUiSettings.get();s.status.enabled=!s.status.enabled;kiru.swing.hud.PlayUiSettings.save();},
                ()->minecraft.gui.setScreen(new kiru.swing.hud.PlayerStatusScreen())),
            new Module("crosshair", "Viseur", "Forme, pr\u00e9cision et styles selon la cible", "Appearance", Items.TARGET,
                "Viseur personnalis\u00e9", ()->kiru.swing.hud.PlayUiSettings.get().crosshair.enabled,
                ()->{var s=kiru.swing.hud.PlayUiSettings.get();s.crosshair.enabled=!s.crosshair.enabled;kiru.swing.hud.PlayUiSettings.save();},
                ()->minecraft.gui.setScreen(new kiru.swing.hud.CrosshairScreen())),
            new Module("inventoryStyle", "Inventaire", "Équipement, fabrication et organisation de votre inventaire", "Appearance", Items.CHEST,
                "Inventaire personnalisé", ()->kiru.swing.hud.PlayUiSettings.get().inventory,
                ()->{var s=kiru.swing.hud.PlayUiSettings.get();s.inventory=!s.inventory;kiru.swing.hud.PlayUiSettings.save();},
                ()->minecraft.gui.setScreen(new kiru.swing.hud.InventoryStyleScreen())),
            new Module("tab", "Liste des joueurs", "Joueurs, grades et icônes du serveur", "Appearance", Items.PLAYER_HEAD,
                "Liste personnalisée", ()->kiru.swing.hud.PlayUiSettings.get().tab,
                ()->{var s=kiru.swing.hud.PlayUiSettings.get();s.tab=!s.tab;kiru.swing.hud.PlayUiSettings.save();},
                ()->minecraft.gui.setScreen(new kiru.swing.hud.PlayUiScreen(true))),
            new Module("hotbar", "Barre d’accès rapide", "Cases, espacement et sélection animée", "Appearance", Items.CHEST,
                "Barre personnalisée", ()->kiru.swing.hud.PlayUiSettings.get().hotbar,
                ()->{var s=kiru.swing.hud.PlayUiSettings.get();s.hotbar=!s.hotbar;kiru.swing.hud.PlayUiSettings.save();},
                ()->minecraft.gui.setScreen(new kiru.swing.hud.PlayUiScreen(false))),
            new Module("counters", "Compteurs du serveur", "Solde, gemmes et prestige déplaçables", "Mining", Items.GOLD_INGOT,
                "Remplacer l’affichage du serveur", ()->HudLayout.settings.serverCounters,
                ()->{HudLayout.settings.serverCounters=!HudLayout.settings.serverCounters;HudLayout.save();},
                ()->minecraft.gui.setScreen(new kiru.swing.hud.ServerCountersScreen())),
            new Module("frontmenus", "Accueil et serveurs", "Accueil, pause et serveurs favoris", "Appearance", Items.COMPASS,
                "Menus de "+ClientBrand.name(), ()->kiru.swing.front.FrontSettings.get().enabled,
                ()->{var s=kiru.swing.front.FrontSettings.get();s.enabled=!s.enabled;ModuleSettings.save();},
                ()->minecraft.gui.setScreen(new kiru.swing.front.FrontSettingsScreen())),
            new Module("servermenus", "Server menus", "Menus, storage, crafting and prestige", "Appearance", Items.COMPASS,
                "Custom server menus", ()->kiru.swing.menus.ServerMenus.settings().enabled,
                ()->{var s=kiru.swing.menus.ServerMenus.settings();s.enabled=!s.enabled;ModuleSettings.save();},
                ()->minecraft.gui.setScreen(new kiru.swing.menus.ServerMenuSettingsScreen())),
            new Module("crafting", "Crafting calculator", "Recipes, storage counts and pinned targets", "Mining", Items.CRAFTING_TABLE,
                "Show pinned target", ()->HudLayout.settings.craft.visible, ()->{HudLayout.settings.craft.visible=!HudLayout.settings.craft.visible;HudLayout.save();}, ()->minecraft.gui.setScreen(new kiru.swing.craft.CraftScreen())),
            new Module("overlay", "Block overlay", "Outline, fill, colours and animated chroma", "Appearance", Items.GLASS,
                "Block overlay", ()->BlockOverlay.settings().enabled, ()->{BlockOverlay.settings().enabled=!BlockOverlay.settings().enabled;ModuleSettings.save();}, ()->minecraft.gui.setScreen(new BlockOverlayScreen())),
            new Module("bps", "BPS", "Blocs par seconde : moyenne sur les 30 dernières secondes", "Mining", Items.IRON_PICKAXE,
                "Afficher les BPS", ()->HudLayout.settings.bps.visible,
                ()->{HudLayout.settings.bps.visible=!HudLayout.settings.bps.visible;HudLayout.save();}, ()->minecraft.gui.setScreen(new kiru.swing.hud.UtilitySettingsScreen(HudLayout.Widget.BPS))),
            new Module("staff", "Staff en ligne", "Pseudos suivis sur Minerite, mode spectateur et historique des horaires", "Affichage", Items.PLAYER_HEAD,
                "Afficher le staff", ()->ModuleControls.enabled("staff"), ()->ModuleControls.toggle("staff"),
                ()->minecraft.gui.setScreen(new kiru.swing.hud.StaffSettingsScreen())),
            new Module("fps", "FPS", "Live frames per second", "Controls", Items.CLOCK,
                "Show fps", () -> HudLayout.settings.fps.visible,
                () -> { HudLayout.settings.fps.visible = !HudLayout.settings.fps.visible; HudLayout.save(); }, () -> minecraft.gui.setScreen(new kiru.swing.hud.UtilitySettingsScreen(HudLayout.Widget.FPS))),
            new Module("coordinates", "Coordinates", "Position, facing, yaw and pitch", "Controls", Items.MAP,
                "Show coordinates", () -> HudLayout.settings.coordinates.visible,
                () -> { HudLayout.settings.coordinates.visible = !HudLayout.settings.coordinates.visible; HudLayout.save(); }, () -> minecraft.gui.setScreen(new kiru.swing.hud.UtilitySettingsScreen(HudLayout.Widget.COORDINATES))),
            new Module("inventory", "Inventory preview", "Hold a key to view your carried items", "Controls", Items.CHEST,
                "Show inventory preview", () -> HudLayout.settings.inventory.visible,
                () -> { HudLayout.settings.inventory.visible = !HudLayout.settings.inventory.visible; HudLayout.save(); }, () -> minecraft.gui.setScreen(new kiru.swing.hud.UtilitySettingsScreen(HudLayout.Widget.INVENTORY))),
            new Module("session", "Mining session", "Drops, earnings and session history", "Mining", Items.NETHERITE_SCRAP,
                "Show session HUD", () -> HudLayout.settings.session.visible,
                () -> { HudLayout.settings.session.visible = !HudLayout.settings.session.visible; HudLayout.save(); }, () -> minecraft.gui.setScreen(new StatsScreen())),
            new Module("objectives", "Evolution objectives", "Live objectives from your pickaxe", "Mining", Items.EXPERIENCE_BOTTLE,
                "Show objectives HUD", () -> HudLayout.settings.objectives.visible && kiru.swing.MineriteCompanion.objectivesEnabled(),
                () -> { boolean show = !(HudLayout.settings.objectives.visible && kiru.swing.MineriteCompanion.objectivesEnabled()); HudLayout.settings.objectives.visible = show; kiru.swing.MineriteCompanion.setObjectivesEnabled(show); HudLayout.save(); },
                () -> minecraft.gui.setScreen(new kiru.swing.hud.HudEditor(HudLayout.Widget.OBJECTIVES))),
            new Module("alerts", "Ore alerts", "Titles for newly exposed ores", "Mining", Items.DIAMOND,
                "Ore alerts enabled", kiru.swing.alerts.OreAlerts::enabled, kiru.swing.alerts.OreAlerts::toggleEnabled,
                () -> minecraft.gui.setScreen(new kiru.swing.alerts.OreAlertsScreen())),
            new Module("studio", "Pickaxe studio", "Models, hand position and animation", "Appearance", Items.NETHERITE_PICKAXE,
                "Appearance enabled", () -> ModuleSettings.data.appearance.enabled,
                () -> { ModuleSettings.data.appearance.enabled = !ModuleSettings.data.appearance.enabled; ModuleSettings.save(); }, () -> minecraft.gui.setScreen(new AppearanceScreen())),
            new Module("textures", "Ore textures", "A separate look for every ore", "Appearance", Items.DIAMOND_ORE,
                "Texture overrides", kiru.swing.appearance.OreAppearances::enabled, kiru.swing.appearance.OreAppearances::toggleEnabled,
                () -> minecraft.gui.setScreen(new kiru.swing.appearance.OreAppearanceScreen())),
            new Module("rarity", "Rarity outlines", "Inventory borders by item rarity", "Appearance", Items.AMETHYST_SHARD,
                "Rarity outlines", () -> ModuleSettings.data.rarityOutlines,
                () -> { ModuleSettings.data.rarityOutlines = !ModuleSettings.data.rarityOutlines; ModuleSettings.save(); }, () -> minecraft.gui.setScreen(new RarityScreen())),
            new Module("chat", "Chat", "Chat and command suggestions", "Appearance", Items.PAPER,
                "Chat styling", () -> ModuleSettings.data.chatStyle.enabled,
                () -> { ModuleSettings.data.chatStyle.enabled = !ModuleSettings.data.chatStyle.enabled; ModuleSettings.save(); }, () -> minecraft.gui.setScreen(new kiru.swing.hud.ChatStyleScreen())),
            new Module("cameralock","Verrouillage de la caméra","Fixer la direction et l’inclinaison de la vue","Controls",Items.ENDER_EYE,
                "Verrouillage actif",()->CameraLock.settings().enabled,()->CameraLock.enabled(!CameraLock.settings().enabled),()->minecraft.gui.setScreen(new CameraLockScreen())),
            new Module("autotnt","Pose automatique de TNT","Vol en ligne droite avec le poseur primordial et réapprovisionnement en boutique","Mining",Items.TNT,
                "Pose en cours",AutoTnt::active,AutoTnt::toggle,()->minecraft.gui.setScreen(new AutoTntScreen())),
            new Module("oresweep", ModuleCatalog.name("oresweep"), "Survolez une galerie ouverte et minez les minerais visibles de votre choix avec /fly.", "Mining", Items.DIAMOND_ORE,
                "Collecte en cours", OreSweep::active, OreSweep::toggle, () -> minecraft.gui.setScreen(new OreSweepScreen())),
            new Module("auto", ModuleCatalog.name("auto"), "Minage en galeries droites, espacées de deux blocs", "Mining", Items.IRON_PICKAXE,
                "Minage en cours", AutoMining::active, AutoMining::toggleSession, () -> minecraft.gui.setScreen(new AutoMiningScreen())),
            new Module("wheel", "Command wheel", "Your commands, one key away", "Controls", Items.COMPASS,
                "Command wheel", () -> ModuleSettings.data.commandWheel,
                () -> { ModuleSettings.data.commandWheel = !ModuleSettings.data.commandWheel; ModuleSettings.save(); }, () -> minecraft.gui.setScreen(new WheelSettingsScreen()))
        );
        var combined=new ArrayList<>(modules);
        for(var extension:kiru.swing.addons.AddonManager.modules())combined.add(new Module(kiru.swing.addons.AddonManager.moduleId(extension),extension.name,extension.description,"Extensions",Items.PAPER,"Module d’extension",extension::active,()->extension.enabled(!extension.enabled),()->kiru.swing.addons.AddonsScreen.details(this,extension.owner().manifest.id())));
        for(var extension:kiru.swing.addons.JavaAddons.modules())combined.add(new Module(extension.id(),extension.definition.name(),extension.definition.description(),"Extensions",extension::icon,"Module Java",extension::active,()->extension.enabled(!extension.enabled()),()->kiru.swing.addons.JavaAddonScreen.open(this,extension.owner.id)));
        modules=combined;
        modules=modules.stream().sorted(java.util.Comparator.<Module>comparingInt(m->kiru.swing.ui.UiOptions.current.module(m.id()).favourite?0:1).thenComparingInt(m->ModuleCatalog.ORDER.contains(m.id())?ModuleCatalog.ORDER.indexOf(m.id()):Integer.MAX_VALUE)).toList();
        var l = layout;
        if(l.index()) indexHeader();
        else{
        addRenderableWidget(new StatsScreen.FlatButton(l.x()+12,l.y()+l.height()-26,86,"Accès rapides",()->minecraft.gui.setScreen(new QuickActionsScreen(this))));
        if(!compactDetail || l.split()){
            String filter=switch(listView){case ALL->"Tous";case ENABLED->"Actifs";case FAVOURITES->"Favoris";};
            addRenderableWidget(new StatsScreen.FlatButton(l.x()+104,l.y()+l.height()-26,77,"Vue · "+filter,()->{
                chooseScope(category,View.values()[(listView.ordinal()+1)%View.values().length]);
            }));
        }
        if(l.width()>=500)addRenderableWidget(new StatsScreen.FlatButton(l.x()+187,l.y()+l.height()-26,72,"Réglages",()->minecraft.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(this))));
        addRenderableWidget(new StatsScreen.FlatButton(l.x() + l.width() - 154, l.y() + 12, 74, "Edit HUD", () -> minecraft.gui.setScreen(new kiru.swing.hud.HudEditor(null,this))));
        addRenderableWidget(new StatsScreen.FlatButton(l.x() + l.width() - 73, l.y() + 12, 61, "Close", this::onClose));
        if (l.sidebar() > 0) {
            for (int i = 0; i < CATEGORIES.length; i++) {
                int index = i;
                addRenderableWidget(new NavButton(l.x() + 8, l.y() + 76 + i * 29, l.sidebar() - 16, CATEGORIES[i], category == i,
                    () -> { chooseCategory(index); }));
            }
        } else {
            addRenderableWidget(new StatsScreen.FlatButton(l.x() + 12, l.y() + 45, 112, CATEGORIES[category], () -> { chooseCategory((category+1)%CATEGORIES.length); }));
        }
        search=addRenderableWidget(new net.minecraft.client.gui.components.EditBox(font,l.sidebar()>0?l.contentX()+8:l.x()+136,l.y()+54,l.sidebar()>0?l.contentWidth()-16:l.width()-156,14,Component.literal("Rechercher un module")));
        }
        search.setBordered(false);search.setTextShadow(false);search.setTextColor(UiTheme.TEXT);
        search.addFormatter((value,index)->kiru.swing.front.FrontTheme.type(value,false).getVisualOrderText());
        search.setHint(kiru.swing.front.FrontTheme.type("Rechercher un module…",false));search.setMaxLength(80);search.setValue(query);
        search.setResponder(this::searchDirectory);
        if(compactDetail&&!l.split()){search.visible=false;search.active=false;}
        buildResults();
        if (l.split() || compactDetail) { buildDetails(); }
        kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction,id->modules.stream().filter(m->m.id().equals(id)).findFirst().map(m->m.icon().get()).orElse(ItemStack.EMPTY));
    }
    private void indexHeader(){
        var l=layout;
        int x=l.x(),y=l.y(),w=l.width();
        int navX=x+(w<370?72:105),navWidth=w-(navX-x)-38;
        String[] home={"Modules","Réglages","Touches","HUD"};
        Runnable[] routes={()->{compactDetail=false;rebuildWidgets();},()->minecraft.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(this)),
            ()->minecraft.gui.setScreen(new KeybindScreen(this)),()->minecraft.gui.setScreen(new kiru.swing.hud.HudEditor(null,this))};
        int tabWidth=Math.min(78,navWidth/home.length);
        for(int i=0;i<home.length;i++)addRenderableWidget(new kiru.swing.ui.SectionTabs.Tab(navX+i*tabWidth,y+5,tabWidth-2,home[i],i==0,routes[i]));
        var close=addRenderableWidget(new StatsScreen.FlatButton(x+w-30,y+5,20,"×",this::onClose));
        close.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Fermer")));
        if(!compactDetail)kiru.swing.ui.SectionTabs.add(x+12,y+30,w-24,List.of(CATEGORIES),category,60,this::chooseCategory,button->addRenderableWidget(button));
        int searchY=l.listTop()-24;
        search=addRenderableWidget(new net.minecraft.client.gui.components.EditBox(font,x+33,searchY+4,w-137,15,Component.literal("Rechercher un module")));
        if(!compactDetail){
            String filter=switch(listView){case ALL->"Tous";case ENABLED->"Actifs";case FAVOURITES->"Favoris";};
            addRenderableWidget(new StatsScreen.FlatButton(x+w-93,searchY,81,"Vue · "+filter,()->{
                chooseScope(category,View.values()[(listView.ordinal()+1)%View.values().length]);
            }));
        }
        addRenderableWidget(new StatsScreen.FlatButton(x+12,y+l.height()-25,87,"Accès rapides",()->minecraft.gui.setScreen(new QuickActionsScreen(this))));
    }
    private com.google.gson.JsonObject webModel(){
        var model=kiru.swing.web.WebUi.page("modules","Vos modules","Recherchez un module ou ouvrez ses réglages.");var nav=new com.google.gson.JsonArray();for(int i=0;i<CATEGORIES.length;i++)nav.add(kiru.swing.web.WebUi.object("id","category:"+i,"label",CATEGORIES[i],"selected",category==i));model.add("navigation",nav);model.addProperty("prestigePlanner",RemoteModules.allowed("crafting"));model.addProperty("directoryId",directoryId);model.addProperty("query",query);model.addProperty("total",modules.size());model.addProperty("active",modules.stream().filter(m->m.enabled().getAsBoolean()).count());
        var cards=new com.google.gson.JsonArray();for(var module:filtered())cards.add(kiru.swing.web.WebUi.object("id",module.id(),"label",module.name(),"help",module.description(),"category",module.category(),"hasHud",!ModuleCatalog.widgets(module.id()).isEmpty(),"checked",module.enabled().getAsBoolean(),"disabled",!RemoteModules.allowed(module.id()),"reason",RemoteModules.allowed(module.id())?"":RemoteModules.reason(module.id()),"selected",selected.equals(module.id()),"icon",module.id(),"showIcon",kiru.swing.ui.UiOptions.current.icons&&kiru.swing.ui.UiOptions.current.module(module.id()).icon,"showDescription",kiru.swing.ui.UiOptions.current.descriptions&&kiru.swing.ui.UiOptions.current.module(module.id()).description,"style",kiru.swing.ui.UiOptions.current.cardStyle(module.id()).name(),"customAccent",kiru.swing.ui.UiOptions.current.module(module.id()).accent,"favourite",kiru.swing.ui.UiOptions.current.module(module.id()).favourite));model.add("cards",cards);
        kiru.swing.hud.HudProfiles.describe(model);
        var footer=new com.google.gson.JsonArray();for(String[] item:new String[][]{{"quickActions","Accès rapides · Ctrl + K"},{"shortcuts","Raccourcis"},{"settings","Réglages"},{"wiki","Wiki"},{"addons","Extensions"},{"hud","Modifier le HUD"},{"back","Fermer"}})footer.add(kiru.swing.web.WebUi.object("id",item[0],"label",item[1]));model.add("footer",footer);return model;
    }
    private void webAction(String id,String value){
        if(id.equals("prestigePlan")&&RemoteModules.allowed("crafting")){minecraft.gui.setScreen(new kiru.swing.craft.PrestigeScreen(this));return;}
        if(kiru.swing.hud.HudProfiles.handle(id,value))return;
        if(id.equals("search")){query=value.substring(0,Math.min(80,value.length()));return;}
        if(id.startsWith("category:")){int next=Integer.parseInt(id.substring(9));if(next>=0&&next<CATEGORIES.length){category=next;page=0;}return;}
        if(id.startsWith("pin:")||id.startsWith("panel:")||id.startsWith("toggle:")||id.startsWith("open:")||id.startsWith("customize:")){String target=id.substring(id.indexOf(':')+1);modules.stream().filter(m->m.id().equals(target)).findFirst().ifPresent(m->{if(!RemoteModules.allowed(m.id()))return;selected=m.id();if(id.startsWith("pin:")){
            var prefs=kiru.swing.ui.UiOptions.current.module(m.id());prefs.favourite=!prefs.favourite;kiru.swing.ui.InterfaceTheme.save();
        }else if(id.startsWith("panel:")&&!ModuleCatalog.widgets(m.id()).isEmpty())ModuleWorkbench.open(m.id(),this,"hud");else if(id.startsWith("toggle:"))m.toggle().run();else if(id.startsWith("customize:"))ModuleWorkbench.open(m.id(),this,"appearance");else configure(m);});return;}
        switch(id){case "quickActions"->minecraft.gui.setScreen(new QuickActionsScreen(this));case "shortcuts"->minecraft.gui.setScreen(new KeybindScreen(this));case "settings"->minecraft.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(this));case "wiki"->kiru.swing.wiki.WikiBrowserScreen.open(this);case "addons"->minecraft.gui.setScreen(new kiru.swing.addons.AddonsScreen(this));case "hud"->minecraft.gui.setScreen(new kiru.swing.hud.HudEditor(null,this));case "back"->onClose();default->{}}
    }
    private Place bookmark(){
        if(displayed.isEmpty())return null;
        double row=scroll.position()/layout.stride();
        int first=Math.min(displayed.size()-1,(int)row*layout.columns());
        return new Place(displayed.get(first).id(),row-(int)row,scroll.max()>0&&scroll.target()>=scroll.max());
    }
    private void rememberScope(){
        var place=bookmark();
        if(query.isBlank()&&place!=null)unfilteredPlaces.put(new Scope(category,listView),place);
    }
    private void startScope(){
        pendingPlace=query.isBlank()?unfilteredPlaces.get(new Scope(category,listView)):null;
        page=scrollPage=0;scroll.snap(0);
    }
    private void searchDirectory(String value){
        if(query.equals(value))return;
        rememberScope();query=value;startScope();
        for(var widget:resultWidgets)removeWidget(widget);
        resultWidgets.clear();buildResults();
    }
    private <T extends net.minecraft.client.gui.components.AbstractWidget> T result(T widget){resultWidgets.add(widget);return addRenderableWidget(widget);}
    private void drawModuleIcon(GuiGraphicsExtractor graphics,Module module,int x,int y,int size){
        if(kiru.swing.ui.ModuleIdentity.known(module.id()))kiru.swing.ui.ModuleIdentity.draw(graphics,module.id(),x,y,size);
        else{graphics.pose().pushMatrix();try{graphics.pose().translate(x,y);graphics.pose().scale(size/16f,size/16f);graphics.item(module.icon().get(),0,0);}finally{graphics.pose().popMatrix();}}
    }
    private void buildResults(){
        var l=layout;
        var list = nativeResults(); displayed=list;indexCount=list.size(); page = Math.min(page, Math.max(0, (list.size() - 1) / l.capacity()));
        scroll.range(Math.max(0,((list.size()+l.columns()-1)/l.columns())*l.stride()-(l.stride()-l.cardHeight())),l.listHeight());
        if(pendingPlace!=null){
            int index=0;
            while(index<list.size()&&!list.get(index).id().equals(pendingPlace.first()))index++;
            double offset=index==list.size()?0:((index/l.columns())+pendingPlace.fraction())*l.stride();
            scroll.snap(pendingPlace.end()?scroll.max():offset);
            page=scrollPage=scroll.max()>0&&scroll.target()>=scroll.max()?Math.max(0,(indexCount-1)/l.capacity()):(int)(scroll.target()/(l.rows()*l.stride()));
            pendingPlace=null;
        }else if(scrollPage!=page){scroll.target(page*l.rows()*l.stride(),System.nanoTime());scrollPage=page;}
        scrollWidgets.clear();
        if (!compactDetail || l.split()) {
            for (int i = 0; i < list.size(); i++) {
                var module = list.get(i); int position = i, x = l.cardX(position), y = l.cardY(position);
                if(l.index()){
                    var face=result(new IndexRow(x,y,l.cardWidth(),l.cardHeight()-15,module));scrollWidgets.put(face,y);
                    int stateY=y+l.cardHeight()-15;
                    var state=result(new Button(x,stateY,l.cardWidth(),15,Component.literal(module.name()+" · "+(module.enabled().getAsBoolean()?"Activé":"Désactivé")),b->{module.toggle().run();rebuildWidgets();},message->message.get()){
                        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
                            boolean on=module.enabled().getAsBoolean();
                            g.fill(getX(),getY(),getX()+getWidth(),getY()+getHeight(),kiru.swing.ui.ClientSkin.PANEL);
                            g.fill(getX(),getY(),getX()+getWidth(),getY()+1,UiTheme.LINE);
                            g.centeredText(font,on?"ACTIVÉ":"DÉSACTIVÉ",getX()+getWidth()/2,getY()+3,on?UiTheme.ACCENT:UiTheme.MUTED);
                            if(isHoveredOrFocused())g.outline(getX(),getY(),getWidth(),getHeight(),UiTheme.ACCENT);
                        }
                    });state.active=face.active=RemoteModules.allowed(module.id());scrollWidgets.put(state,stateY);
                }else{
                var card=result(new ModuleCard(x,y,l.cardWidth(),l.cardHeight(),module));scrollWidgets.put(card,y);
                var toggle=result(new ToggleButton(x+l.cardWidth()-28,y+4,24,22,module.name(),module.enabled(),()->{module.toggle().run();rebuildWidgets();}));toggle.active=RemoteModules.allowed(module.id());scrollWidgets.put(toggle,y+4);
                }
            }
            if (list.size() > l.capacity()) {
                result(new StatsScreen.FlatButton(l.contentX() + l.contentWidth() - 54, l.y() + l.height() - 26, 23, "<", () -> { scrollPage=-1;page = Math.max(0, page - 1); rebuildWidgets(); }));
                result(new StatsScreen.FlatButton(l.contentX() + l.contentWidth() - 25, l.y() + l.height() - 26, 23, ">", () -> { scrollPage=-1;page = Math.min((list.size() - 1) / l.capacity(), page + 1); rebuildWidgets(); }));
            }
        }
    }
    private void chooseCategory(int next){chooseScope(next,listView);}
    private void chooseScope(int next,View view){
        if(category==next&&listView==view)return;
        rememberScope();category=next;listView=view;startScope();compactDetail=false;
        var list=nativeResults();if(!list.isEmpty())selected=list.getFirst().id();
        rebuildWidgets();
    }
    private List<Module> filtered() { return modules.stream().filter(m -> category == 0 || m.category().equals(CATEGORIES[category])).filter(m->query.isBlank()||ModuleCatalog.matches(query,m.name(),m.description(),m.category())).toList(); }
    List<String> editorIds() {return modules.stream().map(Module::id).filter(RemoteModules::allowed).distinct().toList();}
    private List<Module> nativeResults() {
        return filtered().stream().filter(m->switch(listView){
            case ALL->true;
            case ENABLED->m.enabled().getAsBoolean();
            case FAVOURITES->kiru.swing.ui.UiOptions.current.module(m.id()).favourite;
        }).toList();
    }
    String descriptionFor(String id) {
        return modules.stream().filter(m -> m.id().equals(id)).map(Module::description).findFirst().orElse("");
    }
    private Module selected() { return modules.stream().filter(m -> m.id().equals(selected)).findFirst().orElse(modules.getFirst()); }
    private void configure(Module module){
        selected=module.id();openedSelection=true;
        if(!RemoteModules.allowed(module.id())){open(module);return;}
        ModuleWorkbench.open(module.id(),this);
    }
    private void open(Module module) { if(!module.id().equals(selected)||!compactDetail)kiru.swing.ui.MenuTransitions.contentChanged(this); selected = module.id(); compactDetail = true; rebuildWidgets(); }
    private int detailX() { return layout.split() ? layout.detailX() + 12 : layout.contentX()+2; }
    private int detailWidth() { return layout.split() ? layout.detailWidth() - 24 : layout.contentWidth()-4; }
    private void buildDetails() {
        var module = selected(); int x = detailX(), w = detailWidth(), y = layout.y() + (layout.split() ? 103 : 99);
        int bottom = layout.y() + layout.height() - 88;
        if (!layout.split()) {
            addRenderableWidget(new StatsScreen.FlatButton(layout.x() + layout.width() - 99, layout.y() + 45, 87, "< Modules", () -> { kiru.swing.ui.MenuTransitions.contentChanged(this); compactDetail = false; rebuildWidgets(); }));
        }
        if(!RemoteModules.allowed(module.id())){
            labels.add(new DetailLabel("Désactivé par l’administrateur",x,y+5));
            var reason=RemoteModules.reason(module.id());
            String line="";int lineY=y+24;
            for(String word:reason.split(" ")){if(font.width(line+" "+word)>w/.8f&&!line.isEmpty()){labels.add(new DetailLabel(line,x,lineY));lineY+=13;line="";}line+=(line.isEmpty()?"":" ")+word;}
            if(lineY<bottom)labels.add(new DetailLabel(line,x,lineY));
            return;
        }
        if (y + 22 <= bottom) { quickToggle(x, y, w, module.stateLabel(), module.enabled(), module.toggle()); y += 27; }
        switch (module.id()) {
            case "session" -> {
                if (y + 22 <= bottom) { quickToggle(x, y, w, "Hourly income", () -> HudLayout.settings.showHourlyIncome, () -> { HudLayout.settings.showHourlyIncome = !HudLayout.settings.showHourlyIncome; HudLayout.save(); }); y += 27; }
                if (y + 22 <= bottom) { addRenderableWidget(new StatsScreen.FlatButton(x, y, w, "Visible rows: " + HudLayout.settings.dropRows, () -> { HudLayout.settings.dropRows = HudLayout.settings.dropRows >= 16 ? 3 : HudLayout.settings.dropRows + 1; HudLayout.save(); rebuildWidgets(); })); }
            }
            case "studio" -> {
                if (y + 22 <= bottom) { quickToggle(x, y, w, "Enchantment glint", () -> ModuleSettings.data.appearance.glint, () -> { ModuleSettings.data.appearance.glint = !ModuleSettings.data.appearance.glint; ModuleSettings.save(); }); y += 27; }
                if (y + 22 <= bottom) { labels.add(new DetailLabel(PickaxeLibrary.entries.size() + " models available", x, y + 6)); }
            }
            case "chat" -> {
                if (y + 22 <= bottom) { quickToggle(x, y, w, "Command suggestions", () -> ModuleSettings.data.chatStyle.commandSuggestions, () -> { ModuleSettings.data.chatStyle.commandSuggestions = !ModuleSettings.data.chatStyle.commandSuggestions; ModuleSettings.save(); }); y += 27; }
                if (y + 22 <= bottom) { quickToggle(x, y, w, "Chat header", () -> ModuleSettings.data.chatStyle.header, () -> { ModuleSettings.data.chatStyle.header = !ModuleSettings.data.chatStyle.header; ModuleSettings.save(); }); }
            }
            case "auto" -> { if(y+18<=bottom)labels.add(new DetailLabel(AutoMining.status(),x,y+5)); }
            case "objectives" -> { if (y + 18 <= bottom) { labels.add(new DetailLabel("Completed goals stay visible", x, y + 5)); } }
            default -> { }
        }
        addRenderableWidget(new StatsScreen.FlatButton(x,layout.y()+layout.height()-77,w,"Personnaliser ce module",()->minecraft.gui.setScreen(new kiru.swing.ui.ModuleOptionsScreen(module.id(),this))));
        String action = switch (module.id()) { case "session" -> "Sessions & history"; case "objectives" -> "Edit HUD layout"; default -> "Open full editor"; };
        addRenderableWidget(new StatsScreen.FlatButton(x, layout.y() + layout.height() - 51, w, action, module.editor()));
    }
    private void quickToggle(int x, int y, int w, String label, BooleanSupplier state, Runnable action) {
        addRenderableWidget(new ToggleButton(x, y, w, 22, label, state, () -> { action.run(); rebuildWidgets(); }));
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        var l = layout; UiTheme.screen(g, l.x(), l.y(), l.width(), l.height());
        int listTop=l.listTop(),listBottom=listTop+l.listHeight();
        int offset=(int)Math.round(kiru.swing.ui.ScrollChrome.step(scroll));
        for(var entry:scrollWidgets.entrySet()){var widget=entry.getKey();widget.setY(entry.getValue()-offset);widget.visible=widget.getY()<listBottom&&widget.getY()+widget.getHeight()>listTop;}

        if(l.index()){
            kiru.swing.front.FrontTheme.logo(g,l.x()+12,l.y()+8,16);
            UiTheme.label(g,ClientBrand.name(),l.x()+33,l.y()+11,l.width()<370?39:69,.95f,UiTheme.TEXT,true);
            UiTheme.rule(g,l.x()+12,l.y()+27,l.width()-24);
            if(!compactDetail){
                int sy=l.listTop()-24;
                UiTheme.rounded(g,l.x()+12,sy,l.width()-111,20,kiru.swing.ui.ClientSkin.PANEL);
                UiTheme.icon(g,"search",l.x()+16,sy+4,11,UiTheme.MUTED);
            }
        }else{
        g.fill(l.x() + 1, l.y() + 42, l.x() + l.width() - 1, l.y() + 43, UiTheme.LINE);
        kiru.swing.front.FrontTheme.logo(g,l.x()+12,l.y()+10,22);
        UiTheme.label(g,ClientBrand.name(),l.x()+42,l.y()+13,l.width()-210,1.05f,UiTheme.TEXT,true);
        UiTheme.label(g,"Modules",l.x()+42,l.y()+27,l.width()-210,.65f,UiTheme.MUTED,false);
        }
        if (l.sidebar() > 0) {
            g.fill(l.x() + 1, l.y() + 43, l.x() + l.sidebar(), l.y() + l.height() - 30, UiTheme.alpha(kiru.swing.ui.UiOptions.current.tint(kiru.swing.ui.ClientSkin.PANEL),(float)kiru.swing.ui.UiOptions.current.opacity));
            g.fill(l.x() + l.sidebar(), l.y() + 43, l.x() + l.sidebar() + 1, l.y() + l.height() - 30, UiTheme.LINE);
            if(l.sidebar()>70)UiTheme.label(g,"MODULES",l.x()+14,l.y()+60,l.sidebar()-28,.8f,UiTheme.MUTED,false);
            kiru.swing.ui.SelectionPill.draw(g,this,"category",l.x()+8,l.y()+76+category*29,l.sidebar()-16,24);
        }
        if (l.split()) {
            g.fill(l.detailX(), l.y() + 43, l.x() + l.width() - 1, l.y() + l.height() - 30, UiTheme.alpha(kiru.swing.ui.UiOptions.current.tint(kiru.swing.ui.ClientSkin.PANEL),(float)kiru.swing.ui.UiOptions.current.opacity));
            g.fill(l.detailX(), l.y() + 43, l.detailX() + 1, l.y() + l.height() - 30, UiTheme.LINE);
        }
        if (!compactDetail || l.split()) {
            if(!l.index())UiTheme.rounded(g,l.sidebar()>0?l.contentX():l.x()+128,l.y()+48,l.sidebar()>0?l.contentWidth():l.width()-140,22,kiru.swing.ui.ClientSkin.RAISED);
            if(indexCount==0){
                UiTheme.label(g,"Aucun module trouvé",l.contentX()+12,l.y()+101,l.contentWidth()-24,1,UiTheme.TEXT,true);
                UiTheme.label(g,listView==View.FAVOURITES?"Ajoutez un favori depuis Personnaliser ce module.":"Essayez un autre mot, une catégorie ou un filtre.",l.contentX()+12,l.y()+121,l.contentWidth()-24,.8f,UiTheme.MUTED,false);
            }
        }
        if (l.split() || compactDetail) {
            var module = selected(); int x = detailX(), w = detailWidth(), y = l.y() + (l.split() ? 56 : 72);
            drawModuleIcon(g,module,x,y,18);
            UiTheme.menuTitle(g, font, kiru.swing.i18n.FrenchUI.trim(font,module.name(), (int) ((w - 23) / .9)), x + 23, y + 1, .9f, UiTheme.TEXT);
            UiTheme.label(g,module.category(),x+23,y+13,w-23,.75f,UiTheme.MUTED,false);
            if (l.split()) { UiTheme.menuTitle(g, font, kiru.swing.i18n.FrenchUI.trim(font,module.description(), (int) (w / .75)), x, y + 33, .75f, UiTheme.MUTED); }
            for (var label : labels) { UiTheme.menuTitle(g, font, kiru.swing.i18n.FrenchUI.trim(font,label.text(), (int) (w / .8)), label.x(), label.y(), .8f, UiTheme.MUTED); }
        }
        g.fill(l.x() + 1, l.y() + l.height() - 30, l.x() + l.width() - 1, l.y() + l.height() - 29, UiTheme.LINE);

        if (!compactDetail || l.split()) {
            var count = indexCount; String pages = (page + 1) + " / " + Math.max(1, (count + l.capacity() - 1) / l.capacity());
            UiTheme.menuTitle(g, font, pages, l.contentX() + l.contentWidth() - 96, l.y() + l.height() - 18, .8f, UiTheme.MUTED);
        }
        for(var child:children())if(child instanceof net.minecraft.client.gui.components.Renderable renderable){boolean clip=child instanceof net.minecraft.client.gui.components.AbstractWidget widget&&scrollWidgets.containsKey(widget);if(clip)g.enableScissor(l.contentX(),listTop,l.contentX()+l.contentWidth(),listBottom);renderable.extractRenderState(g,mx,clip&&(my<listTop||my>=listBottom)?-10000:my,dt);if(clip)g.disableScissor();}
        if(!compactDetail||l.split())kiru.swing.ui.ScrollChrome.draw(g,scroll,l.contentX()+l.contentWidth()-2,listTop,listBottom-listTop);
    }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (vertical==0 || x<layout.contentX() || x>=layout.contentX()+layout.contentWidth() || compactDetail && !layout.split()) { return false; }
        if(y<layout.listTop()||y>=layout.listTop()+layout.listHeight())return false;
        boolean changed=scroll.wheel(vertical,layout.stride(),System.nanoTime());if(changed){
            int last=Math.max(0,(indexCount-1)/layout.capacity());
            page=scroll.target()>=scroll.max()?last:(int)(scroll.target()/(layout.rows()*layout.stride()));
            scrollPage=page;
        }
        return changed;
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){
        int top=layout.listTop(),bottom=top+layout.listHeight();
        if(event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT
            &&event.y()>=top&&event.y()<bottom&&(!compactDetail||layout.split())){
            int offset=(int)Math.round(scroll.position());
            for(int i=0;i<displayed.size();i++){
                int x=layout.cardX(i),y=layout.cardY(i)-offset;
                if(event.x()>=x&&event.x()<x+layout.cardWidth()&&event.y()>=y&&event.y()<y+layout.cardHeight()){
                    var module=displayed.get(i);
                    if(RemoteModules.allowed(module.id()))configure(module);
                    return true;
                }
            }
        }
        if(event.y()>=top&&event.y()<bottom)return super.mouseClicked(event,twice);
        var visible=new java.util.ArrayList<net.minecraft.client.gui.components.AbstractWidget>();for(var widget:scrollWidgets.keySet())if(widget.visible){widget.visible=false;visible.add(widget);}
        try{return super.mouseClicked(event,twice);}finally{visible.forEach(widget->widget.visible=true);}
    }
    @Override public void removed(){lastCategory=category;lastPage=page;lastQuery=query;lastSelected=selected;}
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (ModuleHub.hubKey(event)) { onClose(); return true; }
        if (!kiru.swing.web.WebUi.active(this)) {
            if (event.hasControlDown() && event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_F) {
                if(!search.visible){compactDetail=false; rebuildWidgets();}
                return kiru.swing.ui.NativeSearch.shortcut(this,event,search);
            }
            if (search.isFocused() && !query.isBlank()) {
                if(event.isEscape()){search.setValue("");return true;}
                if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER){
                    var found=nativeResults();if(!found.isEmpty()){var first=found.getFirst();configure(first);}return true;
                }
            }
            if(event.isEscape() && compactDetail && !layout.split()){compactDetail=false;rebuildWidgets();return true;}
        }
        return super.keyPressed(event);
    }
    @Override public boolean isPauseScreen() { return false; }

    private final class IndexRow extends Button {
        private final Module module;
        IndexRow(int x,int y,int width,int height,Module module){
            super(x,y,width,height,Component.literal(module.name()),button->configure(module),DEFAULT_NARRATION);
            this.module=module;
            setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(module.description())));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            var view=kiru.swing.ui.UiOptions.current.module(module.id());
            UiTheme.rounded(g,x,y,w,h,isHoveredOrFocused()?kiru.swing.ui.ClientSkin.RAISED:kiru.swing.ui.ClientSkin.CANVAS);
            if(kiru.swing.ui.UiOptions.current.icons && view.icon){
                drawModuleIcon(g,module,x+w/2-13,y+8,26);
            }
            UiTheme.icon(g,"settings",x+w-13,y+3,9,UiTheme.MUTED);
            float scale=.82f;
            var lines=font.split(kiru.swing.front.FrontTheme.type(module.name(),true),(int)((w-7)/scale));
            int count=Math.min(2,lines.size());
            g.pose().pushMatrix();
            try{
                g.pose().translate(x+w/2f,y+h-3-count*8);
                g.pose().scale(scale,scale);
                for(int line=0;line<count;line++){
                    var text=lines.get(line);
                    g.text(font,text,-font.width(text)/2,line*10,UiTheme.TEXT,false);
                }
            }finally{g.pose().popMatrix();}

        }
    }

    private final class ModuleCard extends Button {
        private final Module module;
        ModuleCard(int x, int y, int w, int h, Module module) {
            super(x, y, w, h, kiru.swing.i18n.FrenchUI.component(module.name()), b -> open(module), DEFAULT_NARRATION); this.module = module;
            setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(module.name() + "\n" + (RemoteModules.allowed(module.id())?module.description():"Désactivé par l’administrateur\n"+RemoteModules.reason(module.id())))));
        }
        @Override public boolean isMouseOver(double mouseX, double mouseY) {
            return super.isMouseOver(mouseX, mouseY) && !HubGeometry.toggleContains(getX(), getY(), getWidth(), mouseX, mouseY);
        }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
            boolean chosen = module.id().equals(selected); int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            float selection=kiru.swing.ui.UiMotion.value(HubScreen.this,"card:"+module.id(),chosen?1:0);
            float hover=kiru.swing.ui.UiMotion.value(this,"hover",isHoveredOrFocused()?1:0);
            var preferences=kiru.swing.ui.UiOptions.current;var view=preferences.module(module.id());
            int accent=view.accent.isBlank()?UiTheme.ACCENT:0xFF000000|Integer.parseInt(view.accent,16);
            kiru.swing.ui.SurfacePainter.draw(g,x,y,w,h,preferences.cardStyle(module.id()),accent,hover,chosen,(float)preferences.opacity);
            if(selection>.001f)UiTheme.rounded(g,x+1,y+15+Math.round((1-selection)*(h-30)/2),2,Math.max(1,Math.round((h-30)*selection)),UiTheme.alpha(accent,selection));
            boolean icon=preferences.icons&&view.icon;
            boolean gallery=preferences.layout==kiru.swing.ui.UiOptions.Layout.GALLERY;
            if(icon){int size=gallery?32:22,ix=gallery?x+(w-size)/2:x+10,iy=y+(gallery?12:12);drawModuleIcon(g,module,ix,iy,size);}
            int textX=x+(icon?42:12);
            UiTheme.label(g,module.name(),gallery?x+12:textX,y+(gallery?58:12),gallery?w-24:w-(icon?75:45),1,UiTheme.TEXT,true);
            if(!RemoteModules.allowed(module.id())||preferences.descriptions&&view.description)UiTheme.label(g,RemoteModules.allowed(module.id())?module.description():"Désactivé par l’administrateur",x+12,y+(gallery?83:h<64?36:44),w-24,.85f,UiTheme.MUTED,false);
            if(view.favourite)UiTheme.title(g,font,"★",x+w-17,y+h-14,.7f,accent);
        }
    }
    private static final class ToggleButton extends Button {
        private final BooleanSupplier state;
        ToggleButton(int x, int y, int w, int h, String label, BooleanSupplier state, Runnable action) {
            super(x, y, w, h, kiru.swing.i18n.FrenchUI.component(label.isEmpty() ? "Toggle module" : label), b -> action.run(), DEFAULT_NARRATION); this.state = state;setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(label)));
        }
        @Override public Component getMessage() { return kiru.swing.i18n.FrenchUI.component(super.getMessage().getString() + ": " + (state != null && state.getAsBoolean() ? "Activé" : "Désactivé")); }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
            boolean on = state.getAsBoolean(); int x = getX(), y = getY(), w = getWidth();
            if (w > 30) {
                if (isHoveredOrFocused()) { UiTheme.rounded(g, x, y, w, getHeight(), 0xFF232323); }
                UiTheme.menuTitle(g, net.minecraft.client.Minecraft.getInstance().font, kiru.swing.i18n.FrenchUI.trim(net.minecraft.client.Minecraft.getInstance().font,super.getMessage().getString(), (int) ((w - 30) / .85)), x + 2, y + 7, .85f, UiTheme.TEXT);
                g.fill(x, y + getHeight(), x + w, y + getHeight() + 1, UiTheme.LINE);
            }
            int sx = x + w - 22, sy = y + (getHeight() - 10) / 2;
            float progress=kiru.swing.ui.UiMotion.value(net.minecraft.client.Minecraft.getInstance().gui.screen(),"toggle:"+super.getMessage().getString(),on?1:0);
            UiTheme.roundedRaw(g,sx,sy,20,10,UiTheme.mix(UiTheme.LINE,UiTheme.ACCENT,progress));
            UiTheme.roundedRaw(g,sx+2+Math.round(progress*10),sy+2,6,6,UiTheme.mix(UiTheme.TEXT,UiTheme.contrastingInk(UiTheme.ACCENT),progress));
        }
    }
    private static final class NavButton extends Button {
        private final boolean selected;
        NavButton(int x, int y, int w, String name, boolean selected, Runnable action) {
            super(x, y, w, 24, kiru.swing.i18n.FrenchUI.component(name), b -> action.run(), DEFAULT_NARRATION); this.selected = selected;
            setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(name)));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
            float selection=kiru.swing.ui.UiMotion.value(net.minecraft.client.Minecraft.getInstance().gui.screen(),"nav:"+getMessage().getString(),0);
            float hover=kiru.swing.ui.UiMotion.value(this,"hover",isHoveredOrFocused()?1:0);
            UiTheme.rounded(g,getX(),getY(),getWidth(),getHeight(),UiTheme.alpha(0xFF242424,hover*.6f));
            String icon=switch(getMessage().getString()){case "Minage"->"pickaxe";case "Affichage"->"hud";case "Apparence"->"brush";case "Interfaces"->"chat";case "Commandes"->"wheel";default->"settings";};
            UiTheme.icon(g,icon,getX()+(getWidth()<60?(getWidth()-12)/2:7),getY()+6,12,selected?UiTheme.TEXT:UiTheme.MUTED);
            if(getWidth()>=60)UiTheme.label(g,getMessage().getString(),getX()+27,getY()+8,getWidth()-33,.85f,selected?UiTheme.TEXT:UiTheme.MUTED,selected);
        }
    }
}
