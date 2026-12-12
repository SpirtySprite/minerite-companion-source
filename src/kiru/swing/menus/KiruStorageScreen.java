package kiru.swing.menus;

import kiru.swing.ui.RpgSurfaces;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;

public final class KiruStorageScreen extends RpgStorageScreen<ChestMenu> {
    private final SaleWorkspace sale;
    private StatsScreen.FlatButton pin;
    public KiruStorageScreen(ChestMenu menu,Inventory inventory,Component title,MenuRules.Kind kind){
        super(menu,inventory,title,menu.getRowCount(),kind==MenuRules.Kind.ENDER_CHEST?RpgSurfaces.ENDER:RpgSurfaces.GOLD,
            kind==MenuRules.Kind.ENDER_CHEST?title.getString():kind.title,kind!=MenuRules.Kind.SELL);
        sale=kind==MenuRules.Kind.SELL?new SaleWorkspace(menu):null;
    }
    @Override protected void init(){
        super.init();if(sale==null)return;
        sale.size(width,height);leftPos=sale.gridX();topPos=sale.gridY();
        pin=addRenderableWidget(new StatsScreen.FlatButton(sale.sideX(),sale.buttonY(),sale.sideWidth(),sale.pinLabel(),sale::togglePin));
        pin.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Espace · Épingler ou libérer la case")));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        if(sale==null){super.extractBackground(g,mx,my,dt);return;}
        sale.draw(g,mx,my);
        pin.active=sale.canPin();
        if(!pin.getMessage().getString().equals(sale.pinLabel()))pin.setMessage(Component.literal(sale.pinLabel()));
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        if(sale==null)super.extractLabels(g,mx,my);
    }
    @Override protected boolean hasClickedOutside(double mx,double my,int left,int top){
        return sale==null?super.hasClickedOutside(mx,my,left,top):!sale.inside(mx,my);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){
        if(sale!=null&&sale.inReader(mx,my)){sale.wheel(dy);return true;}
        return super.mouseScrolled(mx,my,dx,dy);
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        if(sale!=null&&sale.inReader(event.x(),event.y())){
            if(event.button()==0&&pin.isMouseOver(event.x(),event.y()))sale.togglePin();
            return true;
        }
        return super.mouseClicked(event,twice);
    }
    @Override public boolean keyPressed(KeyEvent event){
        if(sale!=null&&!event.hasControlDown()&&!event.hasAltDown()){
            var options=minecraft.options;
            if(options.keyInventory.matches(event)||options.keySwapOffhand.matches(event)||options.keyDrop.matches(event)
                ||options.keyPickItem.matches(event))return super.keyPressed(event);
            for(var binding:options.keyHotbarSlots)if(binding.matches(event))return super.keyPressed(event);
            if(sale.key(event.key()))return true;
        }
        return super.keyPressed(event);
    }
    @Override public boolean keyReleased(KeyEvent event){
        if(sale!=null)sale.release(event.key());
        return super.keyReleased(event);
    }
}
