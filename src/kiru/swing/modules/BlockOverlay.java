package kiru.swing.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.phys.shapes.Shapes;

public final class BlockOverlay {
    private static KeyMapping toggle;
    public static BlockOverlaySettings settings(){return ModuleSettings.data.blockOverlay;}
    public static void initialize(KeyMapping.Category category){toggle=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector.block_overlay",com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue(),category));}
    public static void tick(){while(toggle!=null&&toggle.consumeClick()){var mc=Minecraft.getInstance();if(RemoteModules.allowed("overlay")&&mc.player!=null&&mc.gui.screen()==null){settings().enabled=!settings().enabled;ModuleSettings.save();}}}

    public static void submit(PoseStack pose,SubmitNodeCollector collector,LevelRenderState level){
        var target=level.blockOutlineRenderState;if(target==null)return;
        var mc=Minecraft.getInstance();var s=settings();if(s.onlyMining&&!mc.options.keyAttack.isDown())return;
        var shape=s.fullCube?Shapes.block():target.shape();if(shape.isEmpty())return;
        var camera=level.cameraRenderState.pos;var pos=target.pos();double time=System.nanoTime()/1e9;

        var snapshot=copy(s);
        pose.pushPose();try{
            pose.translate(pos.getX()-camera.x,pos.getY()-camera.y,pos.getZ()-camera.z);
            if(s.style!=BlockOverlaySettings.Style.BORDER&&s.fillOpacity>0){
                collector.order(0).submitCustomGeometry(pose,RenderTypes.debugFilledBox(),(p,v)->shape.forAllBoxes((x0,y0,z0,x1,y1,z1)->box(p,v,snapshot,time,x0,y0,z0,x1,y1,z1)));
            }
            if(s.style!=BlockOverlaySettings.Style.FILLED&&s.borderOpacity>0){
                pose.translate(-.002,-.002,-.002);pose.scale(1.004f,1.004f,1.004f);
                collector.order(1).submitCustomGeometry(pose,RenderTypes.linesTranslucent(),(p,v)->shape.forAllEdges((x0,y0,z0,x1,y1,z1)->{
                    float dx=(float)(x1-x0),dy=(float)(y1-y0),dz=(float)(z1-z0),length=(float)Math.sqrt(dx*dx+dy*dy+dz*dz);if(length==0)return;
                    v.addVertex(p,(float)x0,(float)y0,(float)z0).setColor(BlockOverlayColours.colour(snapshot,false,time,x0,y0,z0)).setNormal(p,dx/length,dy/length,dz/length).setLineWidth((float)snapshot.lineWidth);
                    v.addVertex(p,(float)x1,(float)y1,(float)z1).setColor(BlockOverlayColours.colour(snapshot,false,time,x1,y1,z1)).setNormal(p,dx/length,dy/length,dz/length).setLineWidth((float)snapshot.lineWidth);
                }));
            }
        }finally{pose.popPose();}
    }
    private static BlockOverlaySettings copy(BlockOverlaySettings s){var c=new BlockOverlaySettings();c.style=s.style;c.colourMode=s.colourMode;c.borderHex=s.borderHex;c.fillHex=s.fillHex;c.matchFill=s.matchFill;c.borderOpacity=s.borderOpacity;c.fillOpacity=s.fillOpacity;c.lineWidth=s.lineWidth;c.rainbowSeconds=s.rainbowSeconds;c.saturation=s.saturation;c.brightness=s.brightness;c.spread=s.spread;c.pulse=s.pulse;c.pulseSeconds=s.pulseSeconds;c.pulseMinimum=s.pulseMinimum;return c;}
    private static final int[][] FACES={{0,4,6,2},{1,3,7,5},{0,1,5,4},{2,6,7,3},{0,2,3,1},{4,5,7,6}};
    private static void box(PoseStack.Pose pose,VertexConsumer v,BlockOverlaySettings s,double time,double x0,double y0,double z0,double x1,double y1,double z1){
        for(var face:FACES)for(int corner:face){double x=(corner&1)==0?x0-.002:x1+.002,y=(corner&2)==0?y0-.002:y1+.002,z=(corner&4)==0?z0-.002:z1+.002;
            v.addVertex(pose,(float)x,(float)y,(float)z).setColor(BlockOverlayColours.colour(s,true,time,x,y,z));
        }
    }
}
