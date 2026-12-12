package kiru.swing.modules;

import com.mojang.blaze3d.platform.InputConstants;
import kiru.swing.modules.mining.*;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.Vec3;

public final class SmartMining {
    public static final double BORDER=10000;
    private static KeyMapping toggle;
    private static final MiningAim aim=new MiningAim();
    private static final DolphinSweep sweep=new DolphinSweep();
    private static int steering;
    private static boolean sweeping;
    private static boolean canSprint;
    private static float previousYaw,previousPitch;
    private static SweepRoute route;
    private static MiningFootprint footprint;
    private static boolean running,advance,mine;
    private static Object world,player;
    private static Vec3 last;
    private static final MiningProgress progress=new MiningProgress();
    private static int recoveries;
    private static Vec3 recoveryOrigin;
    private static String status="À l’arrêt";
    public static SmartMiningSettings settings(){return ModuleSettings.data.smartMining;}
    public static void initialize(KeyMapping.Category category){toggle=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiru.smart_mining",InputConstants.UNKNOWN.getValue(),category));}
    public static String binding(){return toggle==null?"Non attribué":toggle.getTranslatedKeyMessage().getString();}
    private static boolean allowed(Minecraft mc){return RemoteModules.allowed("smartauto")&&settings().enabled&&mc.level!=null&&mc.player!=null&&mc.player.isAlive()&&!mc.player.isSpectator();}
    public static boolean active(){if(!running)return false;var mc=Minecraft.getInstance();return world==mc.level&&player==mc.player&&allowed(mc);}
    public static boolean mining(){return active()&&mine;}
    public static String status(){return status;}
    public static int turns(){return route==null?0:route.turns();}
    public static String rate(){return String.format(java.util.Locale.ROOT,"%.1f BPS · %s",MiningFeedback.bps(),canSprint?"sprint":"marche");}
    public static void enabled(boolean value){settings().enabled=value;if(!value)stop("Module désactivé");ModuleSettings.save();}
    public static void start(){
        var mc=Minecraft.getInstance();settings().sanitize();
        if(!RemoteModules.allowed("smartauto")){status="Désactivé par l’administrateur";return;}
        if(mc.player==null||mc.level==null||!mc.player.isAlive()||mc.player.isSpectator()){status="Rejoignez une mine avant de démarrer";return;}
        if(!mc.player.getMainHandItem().is(ItemTags.PICKAXES)){status="Tenez votre pioche en main";return;}
        if(active())return;
        var size=aim.footprint(mc,settings());
        SweepRoute planned;
        boolean galleries=settings().automaticTechnique?size.width()<SweepRoute.GALLERY_SPACING:settings().stripMining;
        if(galleries&&size.width()>=SweepRoute.GALLERY_SPACING){status="Utilisez une pioche de moins de 5 blocs de large pour garder un mur";return;}
        double margin=Math.max(settings().turnMargin,size.width()/2+size.depth()+Math.ceil(mc.player.blockInteractionRange())+1);
        try{
            if(galleries){
                try{planned=SweepRoute.galleries(BORDER,margin,mc.player.getX(),mc.player.getZ(),mc.player.getYRot());}
                catch(IllegalArgumentException unavailable){
                    if(!settings().automaticTechnique)throw unavailable;
                    planned=new SweepRoute(BORDER,margin,mc.player.getX(),mc.player.getZ(),mc.player.getYRot());galleries=false;
                }
            }else planned=new SweepRoute(BORDER,margin,mc.player.getX(),mc.player.getZ(),mc.player.getYRot());
        }catch(IllegalArgumentException invalid){status=galleries?"Prévoyez 1 000 blocs devant vous et 5 blocs à droite avant la bordure":"Éloignez-vous de la bordure avant de démarrer";return;}
        if(AutoTnt.active())AutoTnt.stop("Minage intelligent activé");
        AutoMining.stop();MiningFeedback.reset();aim.reset();route=planned;footprint=size;running=true;advance=false;mine=false;canSprint=false;
        sweep.reset(mc.player.getYRot(),System.nanoTime());sweeping=!route.galleries()&&settings().dolphinSweep;steering=0;
        world=mc.level;player=mc.player;last=mc.player.position();recoveries=0;recoveryOrigin=last;progress.reset(last.x,last.z,0);
        settings().enabled=true;ModuleSettings.save();status="Parcours démarré";
    }
    public static void stop(String reason){
        if(!running)return;
        running=false;advance=false;mine=false;canSprint=false;world=null;player=null;last=null;status=reason;
        var mc=Minecraft.getInstance();if(mc.player!=null)mc.player.setSprinting(false);
        if(mc.gameMode!=null&&mc.level!=null)mc.gameMode.stopDestroyBlock();MiningFeedback.reset();
    }
    public static void tick(){
        var mc=Minecraft.getInstance();
        while(toggle!=null&&toggle.consumeClick())if(mc.gui.screen()==null&&mc.isWindowActive()){if(running)stop("Arrêt manuel");else start();}
        if(!running)return;
        if(!allowed(mc)||world!=mc.level||player!=mc.player){stop("Session interrompue");return;}
        previousYaw=mc.player.getYRot();previousPitch=mc.player.getXRot();
        var tool=mc.player.getMainHandItem();
        if(!tool.is(ItemTags.PICKAXES)){stop("La pioche n’est plus en main");return;}
        if(tool.isDamageableItem()&&tool.getMaxDamage()-tool.getDamageValue()<=2){stop("Pioche presque cassée");return;}
        if(last!=null&&mc.player.position().distanceTo(last)>8){stop("Téléportation détectée");return;}
        var size=aim.footprint(mc,settings());
        if(!size.equals(footprint)){stop("Gabarit de la pioche modifié : relancez le parcours");return;}
        boolean galleries=route.galleries();
        if(galleries&&(mc.gui.screen()!=null||mc.gui.overlay()!=null)){
            advance=false;mine=false;canSprint=false;mc.player.setSprinting(false);
            last=mc.player.position();progress.reset(last.x,last.z,MiningFeedback.total());
            return;
        }
        double speed=Math.max(Math.hypot(mc.player.getDeltaMovement().x,mc.player.getDeltaMovement().z),last==null?0:Math.hypot(mc.player.getX()-last.x,mc.player.getZ()-last.z));
        int previousTurns=route.turns();
        if(!route.advance(mc.player.getX(),mc.player.getZ(),size.width(),speed*(Math.ceil(90/settings().turnSpeed)+2)+.8)){stop("Limite du parcours atteinte");return;}
        if(galleries&&route.turns()!=previousTurns){
            advance=false;mine=false;
            progress.reset(mc.player.getX(),mc.player.getZ(),MiningFeedback.total());
            if(mc.gameMode!=null)mc.gameMode.stopDestroyBlock();
        }
        if(recoveryOrigin!=null&&Math.hypot(mc.player.getX()-recoveryOrigin.x,mc.player.getZ()-recoveryOrigin.z)>2){recoveries=0;recoveryOrigin=mc.player.position();}
        if(progress.blocked(mc.player.getX(),mc.player.getZ(),advance||mine,mc.player.horizontalCollision,MiningFeedback.total(),route.heading().yaw)){
            if(!recover(mc,size)){stop("Aucun passage libre : parcours arrêté");return;}
        }
        float yaw=route.heading().yaw;
        boolean useSweep=!galleries&&settings().dolphinSweep;
        if(sweeping!=useSweep){sweeping=useSweep;sweep.reset(mc.player.getYRot(),System.nanoTime());aim.reset();}
        if(sweeping){float view=sweep.yaw(yaw,settings(),System.nanoTime());aim.tickSweep(mc,view,size,settings());steering=DolphinSweep.steering(mc.player.getYRot(),yaw);}
        else aim.tick(mc,yaw,size,settings().turnSpeed,settings().optimiseBps,galleries);
        float travelYaw=sweeping?mc.player.getYRot()+steering*45:yaw;
        var support=MiningTerrain.path(mc,travelYaw,speed);
        if(!MiningTerrain.traversable(support)){
            if(!recover(mc,size))stop(support==MiningTerrain.Support.UNLOADED?"Zone non chargée : parcours arrêté":"Vide ou sol trop bas : aucun passage libre");
            return;
        }
        last=mc.player.position();
        advance=aim.aligned()&&(sweeping?!sweep.turning(yaw):Math.abs(MiningAim.wrap(mc.player.getYRot()-yaw))<35);
        mine=aim.aligned()&&(!sweeping||!sweep.turning(yaw)&&aim.sweepSafe());
        canSprint=advance&&settings().optimiseBps&&aim.sprint()&&(!galleries||!route.shifting()&&route.galleryRemaining(last.x,last.z)>3);
        if(!canSprint)mc.player.setSprinting(false);
        if(galleries){
            long remaining=(long)Math.ceil(Math.max(0,route.galleryRemaining(last.x,last.z)));
            status=(route.shifting()?"Jonction":"Galerie "+(route.turns()/2+1))+" · "+remaining+" blocs restants";
            return;
        }
        status=(route.shifting()?(recoveries>0?"Contournement d’un obstacle":"Changement de rangée"):support==MiningTerrain.Support.STEP_DOWN?"Descente vers le sol":sweeping?"Balayage dolphin":"Parcours de la mine")+" · "+size.width()+" × "+size.height()+" × "+size.depth();
    }
    public static boolean input(KeyMapping key,boolean physical){
        var mc=Minecraft.getInstance();
        if(mc.gui.screen()==null&&physical&&(key==mc.options.keyUp||key==mc.options.keyDown||key==mc.options.keyLeft||key==mc.options.keyRight||key==mc.options.keyJump)){stop("Déplacement manuel : parcours arrêté");return physical;}
        if(key==mc.options.keyAttack)return mc.gui.screen()==null&&mc.gui.overlay()==null&&mine||physical;
        if(key==mc.options.keyUp)return advance&&(!sweeping||DolphinSweep.forward(steering));
        if(key==mc.options.keyDown)return advance&&sweeping&&DolphinSweep.back(steering);
        if(key==mc.options.keyLeft)return advance&&sweeping&&DolphinSweep.left(steering);
        if(key==mc.options.keyRight)return advance&&sweeping&&DolphinSweep.right(steering);
        if(key==mc.options.keyShift||key==mc.options.keyJump)return false;
        if(key==mc.options.keySprint)return canSprint;
        return physical;
    }
    public static void finishTick(){
        if(!active()||!sweeping)return;var p=Minecraft.getInstance().player;
        p.yRotO=previousYaw;p.xRotO=previousPitch;p.yHeadRotO=previousYaw;
    }
    public static boolean smoothLook(){return active()&&sweeping;}
    public static float visualYaw(float partial,float actual){return smoothLook()?previousYaw+MiningAim.wrap(actual-previousYaw)*Math.clamp(partial,0,1):actual;}
    public static float visualPitch(float partial,float actual){return smoothLook()?previousPitch+(actual-previousPitch)*Math.clamp(partial,0,1):actual;}
    private static boolean recover(Minecraft mc,MiningFootprint size){
        advance=false;mine=false;canSprint=false;
        if(route.galleries()||++recoveries>4||!route.avoidObstacle(mc.player.getX(),mc.player.getZ(),size.width(),MiningPassage.alternative(mc,route.heading())))return false;
        aim.reset();sweep.reset(mc.player.getYRot(),System.nanoTime());progress.reset(mc.player.getX(),mc.player.getZ(),MiningFeedback.total());
        if(mc.gameMode!=null)mc.gameMode.stopDestroyBlock();
        status="Recherche d’un passage libre";return true;
    }
    private SmartMining(){}
}
