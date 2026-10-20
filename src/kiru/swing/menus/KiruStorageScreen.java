package kiru.swing.menus;

import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;

 
public final class KiruStorageScreen extends AbstractContainerScreen<ChestMenu> {
    private final MenuRules.Kind kind;
    private int panelX,panelY;
    public KiruStorageScreen(ChestMenu menu,Inventory inventory,Component title,MenuRules.Kind kind){
        super(menu,inventory,title,176,menu.getRowCount()*18+114);this.kind=kind;
    }
    @Override protected void init(){
        super.init();panelX=(width-200)/2;panelY=(height-imageHeight-10)/2;leftPos=panelX+12;topPos=panelY+5;
        addRenderableWidget(new StatsScreen.FlatButton(panelX+178,panelY+3,17,"×",this::onClose));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        UiTheme.screen(g,panelX,panelY,200,imageHeight+10);
        for(var slot:menu.slots){
            int x=leftPos+slot.x,y=topPos+slot.y;
            UiTheme.rounded(g,x-1,y-1,18,18,0xFF323232);UiTheme.rounded(g,x,y,16,16,0xFF222222);
        }
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        UiTheme.label(g,kind.title,8,3,146,.95f,UiTheme.TEXT,true);
        UiTheme.label(g,"Inventaire",8,menu.getRowCount()*18+21,160,.8f,UiTheme.MUTED,false);
    }
    @Override protected boolean hasClickedOutside(double mx,double my,int left,int top){
        return mx<panelX||my<panelY||mx>=panelX+200||my>=panelY+imageHeight+10;
    }
}
