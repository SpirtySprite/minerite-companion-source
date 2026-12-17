package kiru.swing.hud;
import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.ui.MotionCurve;

public final class ChatMotion {
    // Weak keys here use identity. GuiMessage.hashCode traverses the entire styled message.
    private static final Map<GuiMessage,Long> arrivals=new MapMaker().weakKeys().makeMap();
    private static long latest;
    private static Object chat;private static long opened;
    public static void observe(GuiMessage.Line line,int ticks){
        if(ticks-line.addedTime()<=3 && !arrivals.containsKey(line.parent())){
            latest=System.nanoTime();
            arrivals.put(line.parent(),latest);
        }
    }
    public static float incoming(GuiMessage.Line line){
        var s=ModuleSettings.data.chatStyle;
        if(Minecraft.getInstance().gui.screen() instanceof ChatScreen)return 1;
        chat=null;
        if(line==null||!s.enabled||!s.fadeMessages||!kiru.swing.ui.UiOptions.current.animations)return 1;
        long now=System.nanoTime(), duration=s.fadeMillis*1_000_000L;
        if(now-latest>=duration||!kiru.swing.modules.RemoteModules.allowed("chat"))return 1;
        var since=arrivals.get(line.parent());
        return since==null?1:(float)MotionCurve.ease((now-since)/(double)duration);
    }
    public static float controls(){
        var screen=Minecraft.getInstance().gui.screen();
        if(!(screen instanceof ChatScreen)){chat=null;return 1;}
        if(chat!=screen){chat=screen;opened=System.nanoTime();}
        if(!ModuleSettings.data.chatStyle.fadeControls||!kiru.swing.ui.UiOptions.current.animations)return 1;
        return (float)MotionCurve.ease((System.nanoTime()-opened)/(ModuleSettings.data.chatStyle.fadeMillis*1_000_000.0));
    }
}
