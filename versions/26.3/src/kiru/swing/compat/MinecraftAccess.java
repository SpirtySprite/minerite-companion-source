package kiru.swing.compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;
public final class MinecraftAccess {
 public static final String SECTION_DRAW_LOOP="extractSectionDrawGroups";
 public static float swing(LocalPlayer player,float partial){return player.getSwingAnimation(partial);}
 public static void swingMainHand(LocalPlayer player){player.swing(net.minecraft.world.InteractionHand.MAIN_HAND,player.getMainHandItem().getInteractAnimation(),false);}
 public static void resetSwing(AvatarRenderState state){state.swingAnimation=0;}
 public static AvatarRenderState preview(LocalPlayer player){return (AvatarRenderState)Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player).createRenderState(player,1);}
 public static void openFolder(java.nio.file.Path path){org.lwjgl.sdl.SDLMisc.SDL_OpenURL(path.toUri().toString());}
 public static InputConstants.Type keyboardType(){return InputConstants.Type.KEYBOARD;}
 public static void confirmLink(Screen parent,String url){net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(parent,java.net.URI.create(url));}
 private MinecraftAccess(){}
}
