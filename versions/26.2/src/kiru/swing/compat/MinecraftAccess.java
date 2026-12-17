package kiru.swing.compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;
public final class MinecraftAccess {
 public static final String SECTION_DRAW_LOOP="prepareChunkRenders";
 public static float swing(LocalPlayer player,float partial){return player.getAttackAnim(partial);}
 public static void swingMainHand(LocalPlayer player){player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);}
 public static void resetSwing(AvatarRenderState state){state.attackTime=0;}
 public static AvatarRenderState preview(LocalPlayer player){return Minecraft.getInstance().getEntityRenderDispatcher().getPlayerRenderer(player).createRenderState(player,1);}
 public static void openFolder(java.nio.file.Path path){net.minecraft.util.Util.getPlatform().openPath(path);}
 public static InputConstants.Type keyboardType(){return InputConstants.Type.KEYSYM;}
 public static void confirmLink(Screen parent,String url){net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(parent,url);}
 private MinecraftAccess(){}
}
