package kiru.swing.hud;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.ui.MotionCurve;

public final class ChatMotion {
    private static final WeakHashMap<GuiMessage,Long> arrivals=new WeakHashMap<>();
    private static Object chat;private static long opened;
    public static void observe(GuiMessage.Line line,int ticks){if(ticks-line.addedTime()<=3)arrivals.putIfAbsent(line.parent(),System.nanoTime());}
    public static float incoming(GuiMessage.Line line){
        var s=ModuleSettings.data.chatStyle;
        if(!(Minecraft.getInstance().gui.screen() instanceof ChatScreen))chat=null;
        if(line==null||!kiru.swing.modules.RemoteModules.allowed("chat")||!s.enabled||!s.fadeMessages||!kiru.swing.ui.UiOptions.current.animations||Minecraft.getInstance().gui.screen() instanceof ChatScreen)return 1;
        var since=arrivals.get(line.parent());return since==null?1:(float)MotionCurve.ease((System.nanoTime()-since)/(s.fadeMillis*1_000_000.0));
    }
    public static float controls(){
        var screen=Minecraft.getInstance().gui.screen();
        if(!(screen instanceof ChatScreen)){chat=null;return 1;}
        if(chat!=screen){chat=screen;opened=System.nanoTime();}
        if(!ModuleSettings.data.chatStyle.fadeControls||!kiru.swing.ui.UiOptions.current.animations)return 1;
        return (float)MotionCurve.ease((System.nanoTime()-opened)/(ModuleSettings.data.chatStyle.fadeMillis*1_000_000.0));
    }
}
