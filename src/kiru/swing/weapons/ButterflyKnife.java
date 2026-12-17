package kiru.swing.weapons;

import com.mojang.blaze3d.platform.InputConstants;
import kiru.swing.cosmetics.CosmeticAnimator;
import kiru.swing.cosmetics.CosmeticMesh;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.modules.PickaxeLibrary;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class ButterflyKnife {
    public static final String ID="kiru_library:weapons/vesper_nebula";
    private static final KnifePlayback[] playback={new KnifePlayback(),new KnifePlayback()};
    private static final CosmeticAnimator[] animators=new CosmeticAnimator[2];
    private static CosmeticMesh mesh;
    private static boolean attempted;
    private static KeyMapping inspect;
    private static Object level;
    public static void initialize(KeyMapping.Category category){
        inspect=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector.knife_inspect",InputConstants.UNKNOWN.getValue(),category));
    }
    public static boolean selected(){return ID.equals(ModuleSettings.data.appearance.model);}
    public static boolean matches(Identifier id){return id!=null&&ID.equals(id.toString());}
    private static CosmeticMesh mesh(){
        if(!attempted){
            attempted=true;
            try{mesh=CosmeticMesh.read(ButterflyKnife.class.getResourceAsStream("/assets/kiru/weapons/vesper/model.mesh"));for(int i=0;i<2;i++)animators[i]=new CosmeticAnimator(mesh);}
            catch(java.io.IOException failure){System.getLogger("CompanionWeapons").log(System.Logger.Level.ERROR,"Could not load Vesper Nebula",failure);}
        }
        return mesh;
    }
    public static void tick(){
        var mc=Minecraft.getInstance();
        if(level!=mc.level){level=mc.level;for(int hand=0;hand<2;hand++){playback[hand].reset();if(mesh!=null)animators[hand]=new CosmeticAnimator(mesh);}}
        for(int hand=0;hand<2;hand++){
            ItemStack stack=mc.player==null?ItemStack.EMPTY:hand==0?mc.player.getMainHandItem():mc.player.getOffhandItem();
            if(!matches(PickaxeLibrary.selectedModel(stack)))playback[hand].reset();
        }
        while(inspect!=null&&inspect.consumeClick())if(mc.player!=null&&mc.gui.screen()==null&&matches(PickaxeLibrary.selectedModel(mc.player.getMainHandItem())))playback[0].flourish(clock());
    }
    public static void play(String clip){for(var player:playback)player.play(clip,clock());}
    public static void fold(){for(var player:playback)player.fold(clock());}
    public static boolean append(ItemStackRenderState state,ItemStack stack,ItemDisplayContext context,Identifier override){
        if(!matches(override)&&!matches(stack.get(DataComponents.ITEM_MODEL)))return false;
        var asset=mesh();if(asset==null)return false;
        boolean held=context.firstPerson()||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        var mc=Minecraft.getInstance();
        int hand=mc.player!=null&&context.leftHand()==(mc.player.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT)?0:1;
        ItemStack equipped=mc.player==null?ItemStack.EMPTY:hand==0?mc.player.getMainHandItem():mc.player.getOffhandItem();
        boolean motion=held&&ModuleSettings.data.appearance.authoredAnimation&&matches(PickaxeLibrary.selectedModel(equipped));
        float[] pose;
        if(motion){
            var sample=playback[hand].sample(clock(),mc.gui.screen()==null&&(hand==0?mc.options.keyAttack.isDown():false));
            pose=animators[hand].sample(sample.clip(),sample.seconds(),clock(),sample.loop());
        }else pose=asset.sample("vesper.idle_open",0,false);
        var layer=state.newLayer();
        layer.setUsesBlockLight(false);
        layer.setExtents(()->new org.joml.Vector3fc[]{new org.joml.Vector3f(0,0,0),new org.joml.Vector3f(1,1,1)});
        layer.setupSpecialModel(KnifeRenderer.INSTANCE,new KnifeRenderer.Frame(asset,pose,context));
        state.appendModelIdentityElement(ID);
        if(motion)state.setAnimated();
        return true;
    }
    private static double clock(){var mc=Minecraft.getInstance();return mc.player==null?0:(mc.player.tickCount+mc.getDeltaTracker().getGameTimeDeltaPartialTick(true))/20d;}
    private ButterflyKnife(){}
}
