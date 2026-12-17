package kiru.swing.hud;

import kiru.swing.web.WebHud;

import java.util.EnumMap;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ServerCounters {
    private static String lastBalance="", balanceText="";
    public static boolean enabled(){
        var server=Minecraft.getInstance().getCurrentServer();
        return kiru.swing.modules.RemoteModules.allowed("counters")&&HudLayout.settings.serverCounters&&server!=null&&server.ip.toLowerCase(Locale.ROOT).contains("minerite");
    }
    public static String wallet(){
        if(enabled() && Minecraft.getInstance().gui.hud.getBossOverlay() instanceof ServerBossAccess access){
            for(var event:access.companion$events()){
                var value=ServerCounterRules.parse(event.getName().getString()).get(ServerCounterRules.Counter.MONEY);
                if(value!=null)return value+" $";
            }
        }
        return "";
    }
    public static void draw(GuiGraphicsExtractor g,boolean preview){
        var mc=Minecraft.getInstance();
        if(mc.player==null||!preview&&(!enabled()||mc.gui.hud.isHidden()||!HudLayout.gameplay(mc.gui.screen())))return;
        boolean examples = preview && (!(mc.gui.screen() instanceof HudEditor editor) || editor.examples());
        var values=new EnumMap<ServerCounterRules.Counter,String>(ServerCounterRules.Counter.class);
        if(enabled()&&mc.gui.hud.getBossOverlay() instanceof ServerBossAccess access)
            for(var event:access.companion$events())values.putAll(ServerCounterRules.parse(event.getName().getString()));
        int width = 160, height = 34;
        int cellWidth=1,cellHeight=1;
        for(var widget:new HudLayout.Widget[]{HudLayout.Widget.BALANCE,HudLayout.Widget.GEMS,HudLayout.Widget.PRESTIGE}){
            var size=HudLayout.panel(widget).bounds(g.guiWidth(),g.guiHeight(),width,height,0,0);
            cellWidth=Math.max(cellWidth,size.width());cellHeight=Math.max(cellHeight,size.height());
        }
        for(var counter:ServerCounterRules.Counter.values()){
            HudLayout.Widget widget=switch(counter){case MONEY->HudLayout.Widget.BALANCE;case GEMS->HudLayout.Widget.GEMS;case PRESTIGE->HudLayout.Widget.PRESTIGE;};
            if(preview&&!HudLayout.previewWidget(widget))continue;
            if(!preview&&(!HudLayout.panel(widget).visible||!values.containsKey(counter)))continue;
            String label=switch(counter){case MONEY->"Solde";case GEMS->"Gemmes";case PRESTIGE->"Prestige";};
            String value=values.getOrDefault(counter,examples?switch(counter){case MONEY->"2,036,867";default->"0";}:"·");
            if(counter==ServerCounterRules.Counter.MONEY){
                if(!value.equals(lastBalance)){
                    balanceText=ServerCounterRules.displayBalance(value);
                    lastBalance=value;
                }
                value=balanceText;
            }
            int[] automatic=ServerCounterRules.position(g.guiWidth(),cellWidth,cellHeight,counter.ordinal());
            var box=HudLayout.place(widget,g,width,height,automatic[0],(examples?82:8)+automatic[1]);
            String icon = switch (counter) { case MONEY -> "balance"; case GEMS -> "gems"; case PRESTIGE -> "prestige"; };
            if (WebHud.collecting()) {
                String html = "<div class='ledger-counter'>" + WebHud.serverIcon(icon) + "<span>" + WebHud.text(label)
                        + "</span><strong>" + WebHud.text(value) + "</strong></div>";
                WebHud.panel(widget, box, width, height, html);
                continue;
            }
            g.pose().pushMatrix();try{
                g.pose().translate(box.x(),box.y());g.pose().scale(box.scale(),box.scale());HudLayout.background(g,widget,width,height);
                ServerIcons.draw(g, icon, 6, 6, 16);
                UiTheme.title(g, mc.font, label, 25, 11, .74f, UiTheme.MUTED);
                int valueLimit = width - 34 - Math.round(mc.font.width(label) * .74f);
                float scale = Math.min(1f, valueLimit / (float) Math.max(1, mc.font.width(value)));
                UiTheme.title(g, mc.font, value, width - 7 - Math.round(mc.font.width(value) * scale), 10, scale, UiTheme.TEXT);
            }finally{kiru.swing.hud.HudLayout.end(g);g.pose().popMatrix();}
        }
    }
}
