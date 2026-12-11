package kiru.swing.weapons;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kiru.swing.cosmetics.CosmeticMesh;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import java.util.function.Consumer;

public final class KnifeRenderer implements SpecialModelRenderer<KnifeRenderer.Frame> {
    public record Frame(CosmeticMesh mesh,float[] pose,ItemDisplayContext context){}
    public static final KnifeRenderer INSTANCE=new KnifeRenderer();
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("kiru","weapons/vesper/materials.png");
    @Override public void submit(Frame frame,PoseStack poses,SubmitNodeCollector collector,int light,int overlay,boolean foil,int outline){
        poses.pushPose();
        try{
            poses.translate(.5f,.5f,.5f);
            var context=frame.context();
            if(context.firstPerson()){
                poses.translate(context.leftHand()?.12f:-.12f,.02f,-.08f);
                poses.mulPose(Axis.YP.rotationDegrees(context.leftHand()?25:-25));
                poses.mulPose(Axis.ZP.rotationDegrees(context.leftHand()?-8:8));
                poses.scale(.45f,.45f,.45f);
                poses.translate(.059375f,.4375f,0);
            }else if(context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND){
                poses.mulPose(Axis.YP.rotationDegrees(context.leftHand()?90:-90));
                poses.scale(.55f,.55f,.55f);
                poses.translate(.059375f,.4375f,0);
            }else{
                poses.mulPose(Axis.ZP.rotationDegrees(-35));
                poses.scale(.48f,.48f,.48f);
                poses.translate(.1f,0,0);
            }
            frame.mesh().submit(frame.pose(),poses,collector,TEXTURE,light,overlay,false);
        }finally{poses.popPose();}
    }
    @Override public Frame extractArgument(ItemStack stack){return null;}
    @Override public void getExtents(Consumer<Vector3fc> consumer){consumer.accept(new Vector3f(0,0,0));consumer.accept(new Vector3f(1,1,1));}
    private KnifeRenderer(){}
}
