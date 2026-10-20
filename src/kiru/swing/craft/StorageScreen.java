package kiru.swing.craft;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
public final class StorageScreen extends Screen {
    private final kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();private final kiru.swing.ui.WidgetViewport viewport=new kiru.swing.ui.WidgetViewport();
    private boolean buildingRows;private final Screen parent;private int x,y,w,h,rows,page;
    public StorageScreen(Screen parent){super(kiru.swing.i18n.FrenchUI.component("Storage snapshots"));this.parent=parent;}
    private List<Map.Entry<String,CraftData.Storage>> sources(){return new ArrayList<>(CraftingTracker.profile().storage.entrySet());}
    @Override protected void init(){w=Math.min(620,width-20);h=Math.min(420,height-20);x=(width-w)/2;y=(height-h)/2;rows=Math.max(1,(h-126)/46);viewport.clear();var list=sources();page=Math.min(page,Math.max(0,(list.size()-1)/rows));
        buildingRows=true;for(int i=0;i<list.size();i++){var entry=list.get(i);var s=entry.getValue();int ry=y+76+i*46;button(s.included?"Included":"Excluded",x+w-146,ry+4,70,()->{s.included=!s.included;CraftingTracker.changed();rebuildWidgets();});button("Forget",x+w-70,ry+4,54,()->{CraftingTracker.profile().storage.remove(entry.getKey());CraftingTracker.changed();rebuildWidgets();});}
        buildingRows=false;button("Calculator",x+14,y+h-30,86,this::onClose);button("Unpin",x+108,y+h-30,64,()->CraftingTracker.unpin());button("<",x+w-68,y+h-30,22,()->{listScroll.pageButton();page=Math.max(0,page-1);rebuildWidgets();});button(">",x+w-38,y+h-30,22,()->{listScroll.pageButton();if((page+1)*rows<sources().size())page++;rebuildWidgets();});
    }
    private static String storageKind(String kind){return switch(kind){case "ender"->"Coffre de l’Ender";case "world"->"Shulker posée";case "carried"->"Shulker transportée";case "unlinked"->"Shulker non associée";default->kind;};}
    private void button(String s,int a,int b,int width,Runnable r){var widget=addRenderableWidget(new StatsScreen.FlatButton(a,b,width,s,r));if(buildingRows)viewport.add(widget);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){UiTheme.screen(g,x,y,w,h);kiru.swing.i18n.FrenchUI.menu(g,font,"Storage snapshots",x+16,y+17,UiTheme.TEXT,false);UiTheme.menuTitle(g,font,"Last seen / refresh by opening the container",x+16,y+36,.75f,UiTheme.MUTED);UiTheme.menuTitle(g,font,"Hidden shulkers: use unique names, then open them",x+16,y+50,.65f,UiTheme.MUTED);
        var list=sources();int offset=listScroll.prepare(page,list.size(),1,46,rows*46-4);viewport.move(offset,x+12,y+76,w-24,rows*46-4);g.enableScissor(x+12,y+76,x+w-12,y+76+rows*46-4);for(int i=Math.max(0,offset/46);i<Math.min(list.size(),offset/46+rows+2);i++){var s=list.get(i).getValue();int ry=y+76+i*46-offset;UiTheme.rounded(g,x+12,ry,w-24,42,0xFF222222);UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,s.name,(int)((w-180)/.85)),x+20,ry+8,.85f,UiTheme.TEXT);String time=java.time.format.DateTimeFormatter.ofPattern("dd MMM HH:mm",java.util.Locale.FRANCE).withZone(java.time.ZoneId.systemDefault()).format(java.time.Instant.ofEpochMilli(s.updated));UiTheme.menuTitle(g,font,time+" / "+storageKind(s.kind),x+20,ry+28,.65f,UiTheme.MUTED);if(mx>x+12&&mx<x+w-152&&my>=ry&&my<ry+42&&my>=y+76&&my<y+76+rows*46-4){var tip=kiru.swing.i18n.FrenchUI.component(s.name+" / "+storageKind(s.kind));s.counts.forEach((id,n)->tip.append("\n"+kiru.swing.i18n.FrenchUI.text(CraftRecipes.ITEMS.get(id).name())+" : "+n));g.setTooltipForNextFrame(tip,mx,my);}}
        g.disableScissor();listScroll.bar(g,x+w-14,y+76,rows*46-4);
        if(list.isEmpty())kiru.swing.i18n.FrenchUI.menu(g,font,"Run /ec, then open your shulkers",x+20,y+86,UiTheme.MUTED,false);viewport.render(this,g,mx,my,dt);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(mx<x+12||mx>x+w-12||my<y+76||my>=y+76+rows*46-4)return false;page=listScroll.wheel(dy);return true;}
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){return viewport.click(event,()->super.mouseClicked(event,twice));}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
