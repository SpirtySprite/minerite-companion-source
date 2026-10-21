package kiru.swing.menus;

import kiru.swing.hud.UiTheme;
import kiru.swing.hud.PlayUiSettings;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.List;


public final class CompanionInventoryScreen extends InventoryScreen {
    private net.minecraft.client.gui.components.Button close;
    private InventoryRecipes recipes;
    private final InventoryButtons shortcuts=new InventoryButtons(this);
    private kiru.swing.menus.InventoryButtonGeometry.Box recipeBounds;
    public CompanionInventoryScreen(Player player){super(player);}
    @Override protected void init(){
        recipes=null;recipeBounds=null;
        if((kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().recipeSidebar)&&minecraft.player!=null)minecraft.player.getRecipeBook().setOpen(net.minecraft.world.inventory.RecipeBookType.CRAFTING,false);
        super.init();
        if((kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().recipeSidebar)){
            for(var child:children())if(child instanceof net.minecraft.client.gui.components.ImageButton button){button.visible=false;button.active=false;}
            int shift=Math.min(0,width-(leftPos+197)-8-88);
            shift=Math.max(24-leftPos,shift);
            if(shift!=0){leftPos+=shift;for(var child:children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget)widget.setX(widget.getX()+shift);}
            int rw=Math.min(220,width-(leftPos+188)-16),rx=width-rw-6;
            if(rw>=60){recipes=new InventoryRecipes(rx,6,rw,height-12);recipeBounds=new InventoryButtonGeometry.Box(rx,6,rw,height-12);addWidget(recipes.search);}
        }

        close=addRenderableWidget(new StatsScreen.FlatButton(leftPos+154,topPos-26,22,"×",this::onClose));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        if(close!=null){close.setX(leftPos+154);close.setY(topPos-26);}
        var s=PlayUiSettings.get();if(!kiru.swing.modules.RemoteModules.allowed("inventoryStyle")||!s.inventory){super.extractBackground(g,mx,my,dt);return;}int x=leftPos-12,y=topPos-33;
        g.fill(0,0,width,height,0x60000000);
        UiTheme.panel(g,x,y,200,208,(float)s.inventoryOpacity);
        UiTheme.menuTitle(g,font,"INVENTAIRE",leftPos+2,topPos-23,.9f,UiTheme.TEXT);
        UiTheme.rule(g,leftPos+2,topPos-5,170);
        UiTheme.rounded(g,leftPos+26,topPos+8,49,70,0xFF1B1B1B);
        UiTheme.rounded(g,leftPos+4,topPos+80,168,58,0xFF171C23);
        UiTheme.rounded(g,leftPos+4,topPos+139,168,25,0xFF252C35);
        UiTheme.rounded(g,leftPos+92,topPos+14,80,52,0xFF1C222B);
        for(var slot:menu.slots){
            int sx=leftPos+slot.x,sy=topPos+slot.y;
            int color=slot.index==0?0xFF666052:0xFF3A3A3A;
            UiTheme.rounded(g,sx-1,sy-1,18,18,color);UiTheme.rounded(g,sx,sy,16,16,0xFF202020);
        }
        UiTheme.menuTitle(g,font,"›",leftPos+139,topPos+34,.9f,UiTheme.MUTED);
        if(s.inventoryPlayer&&minecraft.player!=null)
            InventoryScreen.extractEntityInInventoryFollowsMouse(g,leftPos+26,topPos+8,leftPos+75,topPos+78,30,.0625f,mx,my,minecraft.player);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        if(!(kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().inventory)){super.extractLabels(g,mx,my);return;}
        UiTheme.menuTitle(g,font,"FABRICATION",97,7,.6f,UiTheme.MUTED);
        UiTheme.menuTitle(g,font,"OBJETS",8,74,.6f,UiTheme.MUTED);
    }
    @Override protected boolean hasClickedOutside(double mx,double my,int left,int top){
        if(shortcuts.contains(mx,my))return false;
        if(recipes!=null&&(recipes.modal()||recipes.contains(mx,my)))return false;
        if(mx>=leftPos-12&&mx<leftPos+188&&my>=topPos-33&&my<topPos+175)return false;
        return super.hasClickedOutside(mx,my,left,top);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        boolean modal=recipes!=null&&recipes.modal();super.extractRenderState(g,modal?Integer.MIN_VALUE:mx,modal?Integer.MIN_VALUE:my,dt);
        if(recipes!=null)recipes.draw(g,mx,my,dt);
        boolean nativeBook=!(kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().recipeSidebar)&&minecraft.player!=null&&minecraft.player.getRecipeBook().isOpen(net.minecraft.world.inventory.RecipeBookType.CRAFTING);
        shortcuts.draw(g,mx,my,leftPos,topPos,new InventoryButtonGeometry.Box(leftPos-12,topPos-33,200,208),recipeBounds,modal||nativeBook);
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){
        if(!(recipes!=null&&recipes.modal())&&shortcuts.click(event,!menu.getCarried().isEmpty()))return true;
        if(recipes!=null&&recipes.click(event,twice)){setFocused(recipes.search.isFocused()?recipes.search:null);return true;}
        return super.mouseClicked(event,twice);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(recipes!=null&&recipes.wheel(mx,my,dy))return true;return super.mouseScrolled(mx,my,dx,dy);}
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event,double dx,double dy){if(shortcuts.contains(event.x(),event.y())||recipes!=null&&(recipes.modal()||recipes.contains(event.x(),event.y())))return true;return super.mouseDragged(event,dx,dy);}
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){
        if(recipes!=null){
            if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE&&recipes.escape()){setFocused(null);return true;}
            if(recipes.modal())return true;
            if(recipes.search.isFocused()){recipes.search.keyPressed(event);return true;}
        }
        return super.keyPressed(event);
    }
    @Override protected List<Component> getTooltipFromContainerItem(ItemStack stack){
        var original=super.getTooltipFromContainerItem(stack);

        if(stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME))return original;
        return original.stream().map(kiru.swing.i18n.FrenchItemNames::localize).toList();
    }
}
