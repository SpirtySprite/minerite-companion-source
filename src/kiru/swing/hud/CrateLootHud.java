package kiru.swing.hud;

import java.util.List;
import kiru.swing.modules.CrateLoot;
import kiru.swing.modules.CrateLoot.Row;
import kiru.swing.ui.ModuleIdentity;
import kiru.swing.web.WebHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

final class CrateLootHud {
    private static final HudLayout.Widget ID=HudLayout.Widget.CRATE_LOOT;
    private static final int WIDTH=196, LIMIT=7;
    private static final List<Row> SAMPLE=List.of(new Row("Clé Pets",2),new Row("Diamant",16));
    static void draw(GuiGraphicsExtractor g,boolean preview){
        if(preview?!HudLayout.previewWidget(ID):!HudLayout.settings.crateLoot.visible)return;
        var rows=CrateLoot.rows();
        if(rows.isEmpty() && preview)rows=SAMPLE;
        if(rows.isEmpty() && !kiru.swing.modules.CrateAura.active())return;
        int pages=Math.max(1,(rows.size()+LIMIT-1)/LIMIT);
        int page=pages==1?0:(int)Math.floorMod(System.nanoTime()/5_000_000_000L,(long)pages);
        int from=page*LIMIT,end=Math.min(from+LIMIT,rows.size());
        String suffix=pages==1?"":(page+1)+" / "+pages;
        int height=28+Math.max(1,Math.min(LIMIT,rows.size()))*15;
        var box=HudLayout.place(ID,g,WIDTH,height,8,Math.max(6,g.guiHeight()-height-68));
        if(WebHud.collecting()){
            var html=new StringBuilder("<header><span class='hud-heading'>").append(ModuleIdentity.svg("crates"))
                    .append("<span class='eyebrow'>Butin des coffres</span></span><span class='muted'>").append(suffix).append("</span></header>");
            if(rows.isEmpty())html.append("<div class='staff-row'>En attente du premier gain…</div>");
            for(int i=from;i<end;i++){
                var row=rows.get(i);
                html.append("<div class='staff-row'><b style='overflow:hidden;white-space:nowrap;text-overflow:ellipsis'>")
                    .append(WebHud.rich(Component.literal(row.name()))).append("</b><span class='staff-time' style='color:#ffbf65'>×")
                    .append(row.count()).append("</span></div>");
            }
            WebHud.panel(ID,box,WIDTH,height,html.toString());
            return;
        }
        var font=Minecraft.getInstance().font;
        g.pose().pushMatrix();
        try{
            g.pose().translate(box.x(),box.y());
            g.pose().scale(box.scale(),box.scale());
            HudLayout.background(g,ID,WIDTH,height);
            ModuleIdentity.draw(g,"crates",7,4,14);
            UiTheme.title(g,font,"BUTIN DES COFFRES",25,8,.81f,UiTheme.TEXT);
            UiTheme.title(g,font,suffix,WIDTH-8-Math.round(font.width(suffix)*.8f),8,.8f,UiTheme.MUTED);
            UiTheme.rule(g,8,21,WIDTH-16);
            if(rows.isEmpty())UiTheme.title(g,font,"En attente du premier gain…",8,27,.85f,UiTheme.MUTED);
            for(int i=from;i<end;i++){
                var row=rows.get(i);
                String amount="×"+row.count();
                int x=WIDTH-8-Math.round(font.width(amount)*.85f),y=27+15*(i-from);
                UiTheme.title(g,font,row.name(),8,y,Math.min(.85f,(float)(x-14)/Math.max(1,font.width(row.name()))),UiTheme.TEXT);
                UiTheme.title(g,font,amount,x,y,.85f,0xFFFFBF65);
            }
        }finally{HudLayout.end(g);g.pose().popMatrix();}
    }
}
