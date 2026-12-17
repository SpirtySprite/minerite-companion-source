package kiru.swing.hud;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import kiru.swing.modules.RemoteModules;
import kiru.swing.modules.StaffWatch;
import kiru.swing.ui.ModuleIdentity;
import kiru.swing.web.WebHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;

public final class StaffHud {
    private static final HudLayout.Widget WIDGET=HudLayout.Widget.STAFF;
    private static final int WIDTH=218, ROW_HEIGHT=17;
    private static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault());
    private static final int LIVE=0xff75e4bb, SUGGESTED=0xffffcb80, SPECTATOR=0xffc7b1ff;
    private record Row(int index, String name, boolean spectator, String detail, String style, int color) {}
    private static java.util.List<String> roster;
    private static Row[] rows;
    private static String summary;
    private static long refreshed;
    private static boolean wasActive;
    private StaffHud(){}

    private static void refresh() {
        long now=System.currentTimeMillis();
        var names=StaffWatch.names();
        if (roster==names && wasActive==StaffWatch.active() && now>=refreshed && now-refreshed<500) return;
        if (roster!=names) {
            roster=names;
            rows=new Row[roster.size()];
        }
        refreshed=now;
        wasActive=StaffWatch.active();
        var today=Instant.ofEpochMilli(now).atZone(CLOCK.getZone()).toLocalDate();
        int count=0;
        for (int i=0;i<rows.length;i++) {
            var o=StaffWatch.get(i);
            switch (o.source()) {
                case ROSTER -> {
                    count++;
                    rows[i]=new Row(i,o.name(),o.spectator(),"Depuis "+CLOCK.format(Instant.ofEpochMilli(o.first())),"live",LIVE);
                }
                case SUGGESTED -> rows[i]=new Row(i,o.name(),false,"/msg "+CLOCK.format(Instant.ofEpochMilli(o.last())),"suggested",SUGGESTED);
                case UNKNOWN -> {
                    var last=Instant.ofEpochMilli(o.last());
                    var format=last.atZone(CLOCK.getZone()).toLocalDate().equals(today)?CLOCK:DATE;
                    rows[i]=new Row(i,o.name(),false,o.last()==0?"Inconnu":"Vu "+format.format(last),"unknown",UiTheme.MUTED);
                }
            }
        }
        summary=wasActive?count+(count>1?" confirmés":" confirmé"):"Aperçu";
    }

    private static String html() {
        var html=new StringBuilder("<header><span class='hud-heading'>").append(ModuleIdentity.svg("staff"))
                .append("<span class='eyebrow'>Staff</span></span><span class='muted'>").append(summary).append("</span></header>");
        for (Row row:rows) {
            html.append("<div class='staff-row ").append(row.style()).append("'>").append(WebHud.staffHead(row.index()))
                    .append("<b>").append(WebHud.escape(row.name())).append("</b>");
            if (row.spectator()) html.append("<span class='staff-mode'>Spectateur</span>");
            html.append("<span class='staff-time'>").append(row.detail()).append("</span></div>");
        }
        return html.toString();
    }

    static void draw(GuiGraphicsExtractor g,boolean preview,int y) {
        if (!RemoteModules.allowed("staff") || (preview?!HudLayout.previewWidget(WIDGET)
                :(!HudLayout.settings.staff.visible || !StaffWatch.active()))) return;
        refresh();
        int height=31+ROW_HEIGHT*rows.length;
        var bounds=HudLayout.place(WIDGET,g,WIDTH,height,10,y);
        if (WebHud.collecting()) {
            WebHud.panel(WIDGET,bounds,WIDTH,height,html());
            return;
        }
        var font=Minecraft.getInstance().font;
        g.pose().pushMatrix();
        try {
            g.pose().translate(bounds.x(),bounds.y());
            g.pose().scale(bounds.scale(),bounds.scale());
            HudLayout.background(g,WIDGET,WIDTH,height);
            ModuleIdentity.draw(g,"staff",7,4,14);
            UiTheme.title(g,font,"STAFF",25,8,.85f,UiTheme.TEXT);
            UiTheme.title(g,font,summary,WIDTH-8-Math.round(font.width(summary)*.8f),8,.8f,LIVE);
            UiTheme.rule(g,8,21,WIDTH-16);
            int top=26;
            for (Row row:rows) {
                PlayerFaceExtractor.extractRenderState(g,StaffWatch.face(row.index()),8,top,12);
                int color=row.style().equals("unknown")?UiTheme.MUTED:UiTheme.TEXT;
                int right=WIDTH-8-Math.round(font.width(row.detail())*.78f);
                float scale=Math.min(.91f,(right-30-(row.spectator()?48:0))/(float)Math.max(1,font.width(row.name())));
                UiTheme.title(g,font,row.name(),25,top+2,scale,color);
                if (row.spectator()) {
                    int x=29+Math.round(font.width(row.name())*scale);
                    float modeScale=Math.min(.72f,(right-x-2)/(float)Math.max(1,font.width("Spectateur")));
                    UiTheme.title(g,font,"Spectateur",x,top+3,modeScale,SPECTATOR);
                }
                UiTheme.title(g,font,row.detail(),right,top+3,.78f,row.color());
                top+=ROW_HEIGHT;
            }
        } finally { HudLayout.end(g); g.pose().popMatrix(); }
    }
}
