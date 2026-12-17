package kiru.swing.modules;

import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class ModuleSettings {
    public static Data data = new Data();
    private static final java.nio.file.Path FILE = FabricLoader.getInstance().getConfigDir().resolve("kiru-modules.json");
    private static final com.google.gson.Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final SettingsWriter writer=new SettingsWriter(FILE,failure->System.getLogger("KiruModules").log(System.Logger.Level.WARNING,"Could not save module settings",failure));
    public static void load() {
        if(!Files.exists(FILE))data.autoMiningEnabled=false;
        try {
            if (Files.exists(FILE)) {
                var loaded = new GsonBuilder().create().fromJson(Files.readString(FILE), Data.class);
                if (loaded != null) { data = loaded; data.setupVersion=Math.max(1,data.setupVersion); }
            }
        } catch (Exception failure) { System.getLogger("KiruModules").log(System.Logger.Level.WARNING, "Could not read module settings", failure); }
        if(data.localCosmetics==null)data.localCosmetics=new kiru.swing.cosmetics.CosmeticSettings();data.localCosmetics.sanitize();
        if(data.cameraLock==null)data.cameraLock=new CameraLockSettings();data.cameraLock.sanitize();
        if(data.zoom==null)data.zoom=new ZoomSettings();data.zoom.sanitize();
        if(data.perspective==null)data.perspective=new PerspectiveSettings();data.perspective.sanitize();
        if(data.motionBlur==null)data.motionBlur=new MotionBlurSettings();data.motionBlur.sanitize();
        data.extraStaff=StaffPresence.cleanExtras(data.extraStaff);
        data.crateSeconds=Math.clamp(data.crateSeconds,5,20);
        if(data.crateLoot==null)data.crateLoot=new LinkedHashMap<>();
        data.crateLoot.values().removeIf(v->v==null||v.name()==null||v.count()<=0);
        if(data.textRules==null)data.textRules=new TextRules.Settings();
        data.textRules.sanitize();
        TextRules.apply(data.textRules);
        if(data.updates==null)data.updates=new kiru.swing.update.UpdateSettings();
        if(data.inventoryButtons==null)data.inventoryButtons=new kiru.swing.menus.InventoryButtonSettings();data.inventoryButtons.sanitize();
        if(data.playUi==null)data.playUi=new kiru.swing.hud.PlayUiSettings();
        data.rarityBorderOpacity=Math.clamp(Double.isFinite(data.rarityBorderOpacity)?data.rarityBorderOpacity:.75,0,1);
        data.rarityFillOpacity=Math.clamp(Double.isFinite(data.rarityFillOpacity)?data.rarityFillOpacity:.07,0,.3);
        data.rarityMuted=Math.clamp(Double.isFinite(data.rarityMuted)?data.rarityMuted:.65,0,1);
        data.playUi.sanitize();
        kiru.swing.ui.InterfaceTheme.apply();
        if(data.blockOverlay==null)data.blockOverlay=new BlockOverlaySettings();
        data.blockOverlay.sanitize();
        if (data.appearance == null) { data.appearance = new Appearance(); }
        if (data.chatStyle == null) { data.chatStyle = new ChatStyle(); }
        data.chatStyle.sanitize();
        if (data.oreSweep == null) data.oreSweep = new OreSweepSettings();
        data.oreSweep.sanitize();
        if (data.autoMining == null) { data.autoMining = new AutoMiningSettings(); }
        if (data.autoMining.target == null) { data.autoMining.target = new ViewTarget(); }
        data.autoMining.target.sanitize();
        if (data.presets == null) { data.presets = new LinkedHashMap<>(); }
        if (data.modelAppearances == null) { data.modelAppearances = new LinkedHashMap<>(); }
        if (data.wheel == null || data.wheel.size() != 8 || data.wheel.stream().anyMatch(java.util.Objects::isNull)) { data.wheel = new Data().wheel; }
        data.appearance.sanitize();
        if (data.presets.isEmpty()) {
            var compact = new Appearance(); compact.size = .75; compact.x = .06; compact.y = -.04; compact.style = "Chop";
            var showcase = new Appearance(); showcase.size = 1.1; showcase.style = "Sweep";
            data.presets.put("Compact", compact); data.presets.put("Standard", new Appearance()); data.presets.put("Showcase", showcase);
        }
    }
    public static void save() {
        rememberAppearance();
        writer.submit(GSON.toJson(data));
    }
    public static void flush(){writer.flush();}
    public static Appearance copy(Appearance input) { return input.copy(); }
    public static void rememberAppearance() { data.rememberAppearance(); }
    public static void selectModel(String model) { data.selectModel(model); }

    public static final class Data {
        public int setupVersion;
        public ArrayList<kiru.swing.hud.HudProfiles.Entry> hudProfiles=new ArrayList<>();
        public int activeHudProfile;
        public NoelCalendar.Settings noel=new NoelCalendar.Settings();
        public kiru.swing.cosmetics.CosmeticSettings localCosmetics=new kiru.swing.cosmetics.CosmeticSettings();
        public kiru.swing.update.UpdateSettings updates=new kiru.swing.update.UpdateSettings();
        public kiru.swing.menus.InventoryButtonSettings inventoryButtons=new kiru.swing.menus.InventoryButtonSettings();
        public ZoomSettings zoom=new ZoomSettings();
        public PerspectiveSettings perspective=new PerspectiveSettings();
        public MotionBlurSettings motionBlur=new MotionBlurSettings();
        public List<String> extraStaff=List.of();
        public boolean quietTnt;
        public boolean hideBlast=true,hideDebris=true,hideFuseSmoke=true,hideFuseFlash=true,muteBlast=true,muteFuse=true;
        public boolean atlas,petStudio;
        public int atlasX=74,atlasY=4;
        public int atlasSize=132,petLook,atlasRange=32;
        public boolean atlasGrid=true,atlasSurface;
        public int crateSeconds=5;
        public Map<String,CrateLoot.Row> crateLoot=new LinkedHashMap<>();
        public TextRules.Settings textRules=new TextRules.Settings();
        public kiru.swing.ui.UiOptions interfaceUi = new kiru.swing.ui.UiOptions();
        public kiru.swing.hud.PlayUiSettings playUi = new kiru.swing.hud.PlayUiSettings();
        public kiru.swing.front.FrontSettings frontMenus = new kiru.swing.front.FrontSettings();
        public kiru.swing.menus.ServerMenus.Settings serverMenus = new kiru.swing.menus.ServerMenus.Settings();
        public BlockOverlaySettings blockOverlay = new BlockOverlaySettings();
        public boolean rarityOutlines = true;
        public double rarityBorderOpacity = .75;
        public boolean rarityBorder=true,rarityHoverCorners=true,raritySelectedFill=true;
        public double rarityFillOpacity=.07,rarityMuted=.65;
        public boolean commandWheel = true;
        public boolean autoMiningEnabled = true;
        public CameraLockSettings cameraLock=new CameraLockSettings();
        public Appearance appearance = new Appearance();
        public ChatStyle chatStyle = new ChatStyle();
        public OreSweepSettings oreSweep = new OreSweepSettings();
        public AutoMiningSettings autoMining = new AutoMiningSettings();
        public Map<String, Appearance> presets = new LinkedHashMap<>();
        public boolean perModelAppearance = true;
        public Map<String, Appearance> modelAppearances = new LinkedHashMap<>();
        public void rememberAppearance(){
            if(perModelAppearance && appearance!=null){
                if(modelAppearances==null)modelAppearances=new LinkedHashMap<>();
                modelAppearances.put(appearance.model==null?"":appearance.model,appearance.copy());
            }
        }
        public void selectModel(String model){
            if(appearance==null)appearance=new Appearance();
            rememberAppearance();
            var saved=perModelAppearance && modelAppearances!=null?modelAppearances.get(model):null;
            appearance=(saved==null?appearance:saved).copy();
            appearance.model=model;appearance.enabled=true;appearance.sanitize();
        }
        public List<Command> wheel = new ArrayList<>(List.of(new Command("Spawn", "spawn"), new Command("Mines", "mines"),
                new Command("Upgrades", "upgrades"), new Command("Sell", "sell"), new Command("Settings", "settings"),
                new Command("Warps", "warp"), new Command("Pickaxe", "pickaxe"), new Command("Balance", "balance")));
    }
    public static final class ChatStyle {
        public boolean enabled = true;
        public boolean commandSuggestions = true;
        public boolean messageCards = true;
        public boolean compactClosed = true;
        public boolean hoverHighlight = true;
        public boolean header = true;
        public boolean fadeMessages=true,fadeControls=true;
        public int fadeMillis=180;
        public double opacity = .85;
        public int lineHeight = 12;
        public void sanitize() {
            fadeMillis=Math.clamp(fadeMillis,60,400);
            opacity = Math.clamp(Double.isFinite(opacity) ? opacity : .85, 0, 1);
            lineHeight = Math.clamp(lineHeight, 9, 16);
        }
    }
    public static final class AutoMiningSettings {
        /** Retained for round-tripping older profiles. Tunnel mining has no mode settings. */
        public boolean adaptive = true;
        public boolean optimiseBps;
        public boolean forward = true;
        public boolean mine = true;
        public boolean applyAngles;
        public ViewTarget target = new ViewTarget();
    }
    public static final class Command {
        public String label;
        public String command;
        public Command(String label, String command) { this.label = label; this.command = command; }
    }
    public static final class Appearance {
        public Appearance copy(){
            var result=new Appearance();result.enabled=enabled;result.glint=glint;result.model=model;
            result.size=size;result.x=x;result.y=y;result.z=z;result.pitch=pitch;result.yaw=yaw;result.roll=roll;
            result.stretchX=stretchX;result.stretchY=stretchY;result.stretchZ=stretchZ;
            result.thirdPerson=thirdPerson==null?null:thirdPerson.copy();result.mirrorLeftHand=mirrorLeftHand;result.authoredAnimation=authoredAnimation;
            result.swingTravel=swingTravel;result.swingPitch=swingPitch;result.swingYaw=swingYaw;result.swingRoll=swingRoll;result.swing=swing;result.style=style;
            return result;
        }
        public boolean enabled = true;
        public boolean glint = true;
        public String model = "";
        public double size = 1;
        public double x, y, z;
        public double pitch, yaw, roll;
        public double stretchX = 1, stretchY = 1, stretchZ = 1;
        public HandPose thirdPerson = new HandPose();
        public boolean mirrorLeftHand = true;
        public boolean authoredAnimation = true;
        public double swingTravel = 1, swingPitch = 1, swingYaw = 1, swingRoll = 1;
        public double swing = 1;
        public String style = "Existing";
        public void sanitize() {
            size = finite(size, .4, 1.6, 1); x = finite(x, -.6, .6, 0); y = finite(y, -.6, .6, 0); z = finite(z, -.6, .6, 0); swing = finite(swing, 0, 1.5, 1);
            pitch=finite(pitch,-180,180,0);yaw=finite(yaw,-180,180,0);roll=finite(roll,-180,180,0);
            stretchX=finite(stretchX,.2,3,1);stretchY=finite(stretchY,.2,3,1);stretchZ=finite(stretchZ,.2,3,1);
            swingTravel=finite(swingTravel,0,3,1);swingPitch=finite(swingPitch,0,3,1);swingYaw=finite(swingYaw,0,3,1);swingRoll=finite(swingRoll,0,3,1);
            if(thirdPerson==null)thirdPerson=new HandPose();thirdPerson.sanitize();
            if (model == null) { model = ""; }
            if (!List.of("Existing", "Chop", "Sweep", "Snap", "Vanilla", "Still").contains(style)) { style = "Existing"; }
        }
        private static double finite(double value, double min, double max, double fallback) { return Math.clamp(Double.isFinite(value) ? value : fallback, min, max); }
    }
    public static final class HandPose {
        public HandPose copy(){var result=new HandPose();result.size=size;result.x=x;result.y=y;result.z=z;result.pitch=pitch;result.yaw=yaw;result.roll=roll;result.stretchX=stretchX;result.stretchY=stretchY;result.stretchZ=stretchZ;return result;}
        public double size=1, x, y, z, pitch, yaw, roll;
        public double stretchX=1, stretchY=1, stretchZ=1;
        public void sanitize(){
            size=Appearance.finite(size,.2,2.5,1);
            x=Appearance.finite(x,-1,1,0);y=Appearance.finite(y,-1,1,0);z=Appearance.finite(z,-1,1,0);
            pitch=Appearance.finite(pitch,-180,180,0);yaw=Appearance.finite(yaw,-180,180,0);roll=Appearance.finite(roll,-180,180,0);
            stretchX=Appearance.finite(stretchX,.2,3,1);stretchY=Appearance.finite(stretchY,.2,3,1);stretchZ=Appearance.finite(stretchZ,.2,3,1);
        }
    }
}
