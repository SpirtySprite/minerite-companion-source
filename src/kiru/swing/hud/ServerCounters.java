package kiru.swing.hud;

import java.util.EnumMap;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ServerCounters {
    public static boolean enabled(){
        var server=Minecraft.getInstance().getCurrentServer();
        return kiru.swing.modules.RemoteModules.allowed("counters")&&HudLayout.settings.serverCounters&&server!=null&&server.ip.toLowerCase(Locale.ROOT).contains("minerite");
    }
    public static void draw(GuiGraphicsExtractor g,boolean preview){
        var mc=Minecraft.getInstance();
        if(mc.player==null||!preview&&(!enabled()||mc.gui.hud.isHidden()||mc.gui.screen()!=null))return;
        var values=new EnumMap<ServerCounterRules.Counter,String>(ServerCounterRules.Counter.class);
        if(enabled()&&mc.gui.hud.getBossOverlay() instanceof ServerBossAccess access)
            for(var event:access.companion$events())values.putAll(ServerCounterRules.parse(event.getName().getString()));
        int cellWidth=1,cellHeight=1;
        for(var widget:new HudLayout.Widget[]{HudLayout.Widget.BALANCE,HudLayout.Widget.GEMS,HudLayout.Widget.PRESTIGE}){
            var size=HudLayout.panel(widget).bounds(g.guiWidth(),g.guiHeight(),148,38,0,0);
            cellWidth=Math.max(cellWidth,size.width());cellHeight=Math.max(cellHeight,size.height());
        }
        for(var counter:ServerCounterRules.Counter.values()){
            HudLayout.Widget widget=switch(counter){case MONEY->HudLayout.Widget.BALANCE;case GEMS->HudLayout.Widget.GEMS;case PRESTIGE->HudLayout.Widget.PRESTIGE;};
            if(!preview&&(!HudLayout.panel(widget).visible||!values.containsKey(counter)))continue;
            String label=switch(counter){case MONEY->"Solde";case GEMS->"Gemmes";case PRESTIGE->"Prestige";};
            String value=values.getOrDefault(counter,preview?switch(counter){case MONEY->"2,036,867";default->"0";}:"·");
            int width=148,height=kiru.swing.web.WebHud.collecting()?46:38;
            int[] automatic=ServerCounterRules.position(g.guiWidth(),cellWidth,cellHeight,counter.ordinal());
            var box=HudLayout.place(widget,g,width,height,automatic[0],(preview?82:8)+automatic[1]);
            if(kiru.swing.web.WebHud.collecting()){String icon=switch(counter){case MONEY->"balance";case GEMS->"gems";case PRESTIGE->"prestige";};kiru.swing.web.WebHud.panel(widget,box,width,height,"<div class='counter'>"+kiru.swing.web.WebHud.serverIcon(icon)+"<div><div class='label'>"+kiru.swing.web.WebHud.text(label)+"</div><div class='value'>"+kiru.swing.web.WebHud.text(value)+"</div></div></div>");continue;}
            g.pose().pushMatrix();try{
                g.pose().translate(box.x(),box.y());g.pose().scale(box.scale(),box.scale());HudLayout.background(g,widget,width,height);
                UiTheme.rounded(g,7,8,22,22,0xFF252525);
                String icon=switch(counter){case MONEY->"balance";case GEMS->"gems";case PRESTIGE->"prestige";};
                ServerIcons.draw(g,icon,10,11,16);
                UiTheme.title(g,mc.font,label,37,7,.65f,UiTheme.MUTED);
                UiTheme.title(g,mc.font,value,37,20,Math.min(1,(width-45f)/Math.max(1,mc.font.width(value))),UiTheme.TEXT);
            }finally{kiru.swing.hud.HudLayout.end(g);g.pose().popMatrix();}
        }
    }
}
