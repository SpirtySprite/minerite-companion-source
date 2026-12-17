package kiru.swing.modules;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;

public final class AutoMining {
    private static KeyMapping toggle;
    private static boolean startingForward;
    private static Object sessionLevel,sessionPlayer;
    private static final kiru.swing.modules.mining.MiningAim aim=new kiru.swing.modules.mining.MiningAim();
    private static String lastStatus="À l’arrêt";
    private static final kiru.swing.modules.mining.AdaptiveMiningPilot pilot=new kiru.swing.modules.mining.AdaptiveMiningPilot();
    public static boolean optimising(){return active()&&!pilot.paused(Minecraft.getInstance());}
    public static boolean mining(){return optimising()&&pilot.mine();}
    public static String status(){return active()?pilot.status():lastStatus;}
    private static int toolSlot(Minecraft mc){
        return mc.player.getMainHandItem().is(ItemTags.PICKAXES)?mc.player.getInventory().getSelectedSlot():-1;
    }
    public static String detectedTool(){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return "En jeu uniquement";
        int slot=toolSlot(mc);
        if(slot<0)return "Aucune pioche disponible";
        return mc.player.getInventory().getItem(slot).getHoverName().getString()+" · case "+(slot+1);
    }
    public static String dimensions(){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return "En jeu uniquement";
        int slot=toolSlot(mc);
        if(slot<0)return "—";
        var size=aim.footprint(mc.player.getInventory().getItem(slot));
        int width=size.width(),height=size.height(),depth=size.depth();
        if(active()){
            var cut=pilot.cut();
            width=Math.max(width,cut.left()+cut.right()+1);
            height=Math.max(height,cut.height());
            depth=Math.max(depth,cut.depth());
        }
        return width+" × "+height+" × "+depth+" blocs · portée "+String.format(java.util.Locale.ROOT,"%.1f",mc.player.blockInteractionRange());
    }
    public static kiru.swing.modules.mining.PickaxeCut activeCut(){
        return optimising()?pilot.cut():null;
    }
    public static void initialize(KeyMapping.Category category) {
        toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector.auto_mining", com.mojang.blaze3d.platform.InputConstants.KEY_J, category));
    }
    public static String binding() { return toggle == null ? "J" : toggle.getTranslatedKeyMessage().getString(); }
    private static boolean allowed(Minecraft mc) {
        return RemoteModules.allowed("auto") && ModuleSettings.data.autoMiningEnabled && mc.player != null && mc.level != null && mc.player.isAlive() && !mc.player.isSpectator();
    }
    public static boolean active() {
        var mc = Minecraft.getInstance();
        return sessionLevel != null && sessionLevel == mc.level && sessionPlayer == mc.player && allowed(mc);
    }
    public static void toggleSession(){
        if(active())stop();
        else{
            start();
            var mc=Minecraft.getInstance();
            if(!active()&&mc.player!=null)notify(mc,lastStatus);
        }
    }
    /** A deliberate Start from settings is equivalent to the module shortcut. */
    public static void start(){
        var mc=Minecraft.getInstance();if(active())return;
        var issue=startIssue();
        if(!issue.isEmpty()){lastStatus=issue;return;}
        if(!ModuleSettings.data.autoMiningEnabled){ModuleSettings.data.autoMiningEnabled=true;ModuleSettings.save();}
        if(OreSweep.active())OreSweep.stop("Minage automatique activé");
        if(AutoTnt.active())AutoTnt.stop("Minage automatique activé");
        startingForward=mc.player.getAbilities().flying&&mc.options.keyUp.isDown();
        sessionLevel=mc.level;sessionPlayer=mc.player;
        kiru.swing.modules.mining.MiningFeedback.reset();
        pilot.start(mc);
    }
    static String startIssue(){
        var mc=Minecraft.getInstance();
        if(!RemoteModules.allowed("auto"))return "Désactivé par l’administrateur";
        if(mc.player==null||mc.level==null||!mc.player.isAlive()||mc.player.isSpectator())return "Rejoignez une mine avant de démarrer";
        if(toolSlot(mc)<0)return "Tenez la pioche à utiliser en main.";
        return "";
    }
    public static void tick() {
        var mc = Minecraft.getInstance();
        if(sessionLevel!=null&&!active())stop();
        while (toggle != null && toggle.consumeClick()) {
            if (!allowed(mc) || !mc.isWindowActive() || mc.gui.screen()!=null) { continue; }
            if (active()) { stop(); notify(mc, "Auto mining off"); }
            else {
                start();
                if(!active())notify(mc,lastStatus);
                else notify(mc,"Minage en galeries démarré");
            }
        }
        if(active()&&!pilot.tick(mc,aim)){
            String reason=pilot.status();
            stop();lastStatus=reason;notify(mc,reason);
        }
    }
    public static void stop() {
        var mc = Minecraft.getInstance();
        if(sessionLevel!=null&&mc.player!=null)mc.player.setSprinting(false);
        if(sessionLevel!=null&&mc.gameMode!=null&&mc.level!=null)mc.gameMode.stopDestroyBlock();
        if(sessionLevel!=null)kiru.swing.modules.mining.MiningFeedback.reset();
        sessionLevel = null;sessionPlayer=null;lastStatus="Arrêt manuel";
    }

    public static boolean input(KeyMapping key, boolean physical) {
        if (!active()) { return physical; }
        var mc = Minecraft.getInstance();
        if(pilot.paused(mc)||mc.gui.screen()!=null)return physical;
        if(key==mc.options.keyUp&&startingForward){
            if(physical)return pilot.forward();
            startingForward=false;
        }
        if(physical&&(key==mc.options.keyUp||key==mc.options.keyDown||key==mc.options.keyLeft||key==mc.options.keyRight||key==mc.options.keyJump)){
            stop();return true;
        }
        if(key==mc.options.keyAttack)return pilot.mine()||physical;
        return movement(key,physical);
    }
    // Read by the player's movement sampler, independently of screen keybindings.
    public static boolean menuMovement(KeyMapping key){
        var mc=Minecraft.getInstance();
        if(mc.gui.screen()==null||!active()||pilot.paused(mc))return key.isDown();
        return movement(key,false);
    }
    private static boolean movement(KeyMapping key,boolean physical){
        var mc=Minecraft.getInstance();
        if(key==mc.options.keyUp)return pilot.forward();
        if(key==mc.options.keyLeft)return pilot.strafe()<0;
        if(key==mc.options.keyRight)return pilot.strafe()>0;
        if(key==mc.options.keySprint)return mc.player.getAbilities().flying&&pilot.cruising();
        return physical;
    }
    public static net.minecraft.world.phys.Vec2 flightCorrection(){
        return optimising()&&Minecraft.getInstance().player.getAbilities().flying?pilot.flightCorrection():null;
    }
    private static void notify(Minecraft mc, String text) { mc.gui.hud.setOverlayMessage(kiru.swing.i18n.FrenchUI.component(text), false); }
}
