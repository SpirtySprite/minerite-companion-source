package kiru.swing.craft;
import kiru.swing.hud.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
public final class CraftHud {
    public static void draw(GuiGraphicsExtractor g,boolean preview){var mc=Minecraft.getInstance();var profile=CraftingTracker.profile();if(mc.player==null||!preview&&(profile.pinned.isEmpty()||!kiru.swing.hud.HudLayout.gameplay(mc.gui.screen())||mc.gui.hud.isHidden()||!HudLayout.settings.craft.visible))return;
        String id=profile.pinned.isEmpty()?"legendaire_ingot":profile.pinned;var plan=CraftPlanner.plan(id,profile.target,CraftingTracker.owned);var rows=plan.materials();int width=238,height=73+rows.size()*22;var box=HudLayout.place(HudLayout.Widget.CRAFT,g,width,height,g.guiWidth()-width-10,80);
        if(kiru.swing.web.WebHud.collecting()){
            var html=new StringBuilder(kiru.swing.web.WebHud.header("Objectif de fabrication",Long.toString(profile.target)));
            html.append(kiru.swing.web.WebHud.row(kiru.swing.web.WebHud.icon(CraftingTracker.icon(id)),kiru.swing.web.WebHud.rich(CraftingTracker.title(id)),"",-1));
            html.append("<div class='note'>").append(plan.complete()?"Objectif atteint":plan.ready()?"Prêt à fabriquer":"Ingrédients à réunir").append("</div><div class='divider'></div>");
            for(var r:rows)html.append(kiru.swing.web.WebHud.row(kiru.swing.web.WebHud.icon(CraftingTracker.icon(r.id())),kiru.swing.web.WebHud.rich(CraftingTracker.title(r.id())),r.owned()+" / "+r.required(),r.owned()/(double)Math.max(1,r.required())));
            html.append("<div class='foot'>Inventaire à jour · stockages mémorisés</div>");
            kiru.swing.web.WebHud.panel(HudLayout.Widget.CRAFT,box,width,124+rows.size()*26,html.toString());return;
        }
        g.pose().pushMatrix();try{g.pose().translate(box.x(),box.y());g.pose().scale(box.scale(),box.scale());HudLayout.background(g,HudLayout.Widget.CRAFT,width,height);UiTheme.title(g,mc.font,"CRAFTING TARGET",12,11,.75f,UiTheme.MUTED);g.item(CraftingTracker.icon(id),12,26);var title=CraftingTracker.title(id);float scale=TitleFit.scale(mc.font.width(title),width-51);g.pose().pushMatrix();g.pose().translate(35,28);g.pose().scale(scale,scale);kiru.swing.i18n.FrenchUI.draw(g,mc.font,title,0,0,UiTheme.TEXT,false);g.pose().popMatrix();String state=plan.complete()?"Objectif atteint":plan.ready()?"Prêt à fabriquer":"Objectif : "+profile.target+" · ingrédients requis";UiTheme.title(g,mc.font,state,12,46,.7f,UiTheme.MUTED);
            for(int i=0;i<rows.size();i++){var r=rows.get(i);int y=61+i*22;g.item(CraftingTracker.icon(r.id()),12,y);String count=r.owned()+"/"+r.required();var name=CraftingTracker.title(r.id());float fit=TitleFit.scale(mc.font.width(name),width-52-mc.font.width(count));g.pose().pushMatrix();g.pose().translate(34,y+4);g.pose().scale(fit,fit);kiru.swing.i18n.FrenchUI.draw(g,mc.font,name,0,0,UiTheme.TEXT,false);g.pose().popMatrix();kiru.swing.i18n.FrenchUI.draw(g,mc.font,count,width-12-mc.font.width(count),y+4,r.missing()==0?UiTheme.ACCENT:UiTheme.MUTED,false);if(HudLayout.decorations(HudLayout.Widget.CRAFT)){g.fill(34,y+18,width-12,y+19,UiTheme.LINE);g.fill(34,y+18,34+(int)((width-46)*Math.min(1,r.owned()/(double)Math.max(1,r.required()))),y+19,UiTheme.ACCENT);}}
            UiTheme.title(g,mc.font,"Inventaire à jour · stockages mémorisés",12,height-12,.65f,UiTheme.MUTED);
        }finally{kiru.swing.hud.HudLayout.end(g);g.pose().popMatrix();}
    }
}
