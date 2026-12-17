package kiru.swing.compat;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
public final class NativeInput {
 public static final String PREEDIT="textEditing";
 public static final String NUMPAD_DECIMAL="keypad.period";
 public static boolean isScanCode(InputConstants.Key key){return false;}
 public static int mouseButton(long window,int button){return (org.lwjgl.sdl.SDLMouse.SDL_GetMouseState((java.nio.FloatBuffer)null,(java.nio.FloatBuffer)null)&(1<<(button-1)))!=0?1:0;}
 public static boolean keyDown(Window window,int key){return InputConstants.isKeyDown(key);}
 public static void cursor(long window,double x,double y){org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(window,(float)x,(float)y);}
 public static int containerButton(int button){return button==InputConstants.MOUSE_BUTTON_LEFT?0:button==InputConstants.MOUSE_BUTTON_RIGHT?1:button==InputConstants.MOUSE_BUTTON_MIDDLE?2:button-1;}
 public static boolean shift(int modifiers){return (modifiers&org.lwjgl.sdl.SDLKeycode.SDL_KMOD_SHIFT)!=0;}
 private NativeInput(){}
}
