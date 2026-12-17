package kiru.swing.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.model.HumanoidModel;
import org.joml.Quaternionf;
import org.joml.Vector3f;


public final class PlayerPickaxePreview {
    public static void draw(GuiGraphicsExtractor g,int x,int y,int width,int height,PreviewOrbit orbit){
        draw(g,x,y,width,height,orbit,true);
    }
    public static void draw(GuiGraphicsExtractor g,int x,int y,int width,int height,PreviewOrbit orbit,boolean stage){
        draw(g,x,y,width,height,orbit,stage,null);
    }
    // Only the copied stack during synchronous model resolution may override the saved selection.
    private static ItemStack candidate;
    public static boolean isCandidate(ItemStack stack) { return candidate == stack; }
    public static void draw(GuiGraphicsExtractor g,int x,int y,int width,int height,PreviewOrbit orbit,boolean stage,String model){
        var mc=Minecraft.getInstance();var player=mc.player;if(player==null||width<1||height<1)return;
        if(stage)kiru.swing.ui.PreviewStage.draw(g,x,y,width,height);
        var view=orbit.view(System.nanoTime(),kiru.swing.ui.UiOptions.current.animations);
        var state=kiru.swing.compat.MinecraftAccess.preview(player);
        state.shadowPieces.clear();state.outlineColor=0;state.nameTag=null;state.scoreText=null;state.displayFireAnimation=false;
        state.hasRedOverlay=false;state.deathTime=0;state.isInvisibleToPlayer=false;state.bodyRot=180;state.yRot=0;state.xRot=0;kiru.swing.compat.MinecraftAccess.resetSwing(state);state.walkAnimationSpeed=0;
        state.boundingBoxWidth/=state.scale;state.boundingBoxHeight/=state.scale;state.scale=1;

        ItemStack stack=PickaxeLibrary.pickaxe(player.getMainHandItem())?player.getMainHandItem().copy():new ItemStack(Items.NETHERITE_PICKAXE);
        boolean left=player.getMainArm()==HumanoidArm.LEFT;
        if(left){state.leftHandItemStack=stack;state.leftArmPose=HumanoidModel.ArmPose.ITEM;}
        else{state.rightHandItemStack=stack;state.rightArmPose=HumanoidModel.ArmPose.ITEM;}
        if (model != null) {
            stack.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.parse(model));
            candidate = stack;
        }
        try {
            mc.getItemModelResolver().updateForLiving(state.getMainHandItemState(),stack,left?ItemDisplayContext.THIRD_PERSON_LEFT_HAND:ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,player);
        } finally { candidate = null; }
        float pitch=(float)Math.toRadians(view.pitch()),yaw=(float)Math.toRadians(left?-view.yaw():view.yaw());
        var camera=new Quaternionf().rotateX(pitch).rotateY(yaw);
        var rotation=new Quaternionf().rotateZ((float)Math.PI).mul(camera);
        float scale=Math.min(width/2.8f,height/2.6f)*view.zoom();
        g.entity(state,scale,new Vector3f(0,state.boundingBoxHeight/2,0),rotation,camera,x,y,x+width,y+height);
    }
}
