package kiru.swing.menus;

import kiru.swing.ui.UiOptions;
import kiru.swing.ui.ClientSkin;
import kiru.swing.hud.UiTheme;
import kiru.swing.ui.RpgSurfaces;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public class RpgStorageScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    private final int rows,accent;
    private final String label;
    private int panelX,panelY;
    private boolean showcase(){return leftPos>=116;}
    public RpgStorageScreen(T menu,Inventory inventory,Component title,int rows,int accent,String label){
        super(menu,inventory,title,176,rows*18+114);
        this.rows=rows;this.accent=accent;this.label=label;
    }
    @Override protected void init(){
        super.init();panelX=(width-200)/2;panelY=(height-imageHeight-16)/2;leftPos=panelX+12;topPos=panelY+11;
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        RpgSurfaces.screen(g,panelX-(showcase()?100:0),panelY,showcase()?300:200,imageHeight+16,accent);
        if(showcase()){
            var preview=(menu instanceof net.minecraft.world.inventory.ShulkerBoxMenu?net.minecraft.world.item.Items.SHULKER_BOX:net.minecraft.world.item.Items.ENDER_CHEST).getDefaultInstance();
            for(var slot:menu.slots){int sx=leftPos+slot.x,sy=topPos+slot.y;if(mx>=sx&&mx<sx+16&&my>=sy&&my<sy+16&&!slot.getItem().isEmpty()){preview=slot.getItem();break;}}
            RpgSurfaces.label(g,"APERÇU",panelX-84,panelY+17,76,.85f,accent,false);
            RpgSurfaces.showcase(g,preview,panelX-92,panelY+40,84,108,accent);
            RpgSurfaces.label(g,preview.getHoverName().getString(),panelX-84,panelY+161,76,.8f,UiTheme.TEXT,false);
        }
        int hotbarY=topPos+rows*18+89;
        UiTheme.roundedRaw(g,leftPos+4,hotbarY-4,168,24,UiOptions.current.tint(ClientSkin.RAISED));
        RpgSurfaces.rule(g,leftPos+7,topPos+15,162,accent);
        for(var slot:menu.slots){
            int x=leftPos+slot.x,y=topPos+slot.y;
            RpgSurfaces.slot(g,x-1,y-1,18,slot.getItem(),mx>=x&&mx<x+16&&my>=y&&my<y+16,accent);
        }
        RpgSurfaces.rule(g,leftPos+7,topPos+rows*18+17,162,accent);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        kiru.swing.ui.RpgSurfaces.label(g,label,8,3,125,.95f,UiTheme.TEXT,true);
        int occupied=0;for(int i=0;i<rows*9;i++)if(menu.slots.get(i).hasItem())occupied++;
        String capacity=occupied+" / "+rows*9;
        var counter=RpgSurfaces.caption(capacity);g.text(font,counter,170-font.width(counter),4,accent,false);
        kiru.swing.ui.RpgSurfaces.label(g,"INVENTAIRE",8,rows*18+21,160,.8f,UiTheme.MUTED,false);
    }
    @Override protected boolean hasClickedOutside(double mx,double my,int left,int top){
        return mx<panelX-(showcase()?100:0)||my<panelY||mx>=panelX+200||my>=panelY+imageHeight+16;
    }
}
