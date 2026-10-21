package kiru.swing.compat;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
public final class NativeInput {
 public static int mouseButton(long window,int button){return org.lwjgl.glfw.GLFW.glfwGetMouseButton(window,button);}
 public static boolean keyDown(Window window,int key){return InputConstants.isKeyDown(window,key);}
 public static void cursor(long window,double x,double y){org.lwjgl.glfw.GLFW.glfwSetCursorPos(window,x,y);}
 public static int containerButton(int button){return button;}
 public static boolean shift(int modifiers){return (modifiers&1)!=0;}
 private NativeInput(){}
}
