package kiru.swing.menus;

import kiru.swing.ui.UiOptions;
import kiru.swing.ui.ClientSkin;
import kiru.swing.hud.UiTheme;
import kiru.swing.hud.PlayUiSettings;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.List;


public final class CompanionInventoryScreen extends InventoryScreen implements InventoryRecipes.Host {
    private net.minecraft.client.gui.components.Button close;
    private InventoryRecipes recipes;
    @Override public InventoryRecipes companionRecipeBrowser(){return recipes;}
    private final InventoryButtons shortcuts=new InventoryButtons(this);
    static boolean showcaseFits(int left,int height){return kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().inventory&&PlayUiSettings.get().inventoryPlayer&&left>=116&&height>=220;}
    private boolean characterShowcase(){return showcaseFits(leftPos,height);}
    public CompanionInventoryScreen(Player player){super(player);}
    @Override protected void init(){
        var previous=recipes;recipes=null;
        if((kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().recipeSidebar)&&minecraft.player!=null)minecraft.player.getRecipeBook().setOpen(net.minecraft.world.inventory.RecipeBookType.CRAFTING,false);
        super.init();
        if((kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().recipeSidebar)){
            for(var child:children())if(child instanceof net.minecraft.client.gui.components.ImageButton button){button.visible=false;button.active=false;}
            int shift=Math.min(0,width-(leftPos+197)-8-88);
            shift=Math.max(24-leftPos,shift);
            if(shift!=0){leftPos+=shift;for(var child:children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget)widget.setX(widget.getX()+shift);}
            int rx=leftPos+194,rw=width-rx-6,ry=Math.max(6,topPos-33);
            if(rw>=60){
                recipes=new InventoryRecipes(rx,ry,rw,height-ry-6,leftPos+imageWidth+2);
                recipes.restore(previous);
                addWidget(recipes.search);
                if(recipes.search.isFocused())setFocused(recipes.search);
            }
        }

        close=addRenderableWidget(new StatsScreen.FlatButton(leftPos+154,topPos-26,22,"×",this::onClose));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        if(close!=null){close.setX(leftPos+154);close.setY(topPos-26);}
        var s=PlayUiSettings.get();if(!kiru.swing.modules.RemoteModules.allowed("inventoryStyle")||!s.inventory){super.extractBackground(g,mx,my,dt);return;}boolean showcase=characterShowcase();int x=leftPos-(showcase?112:12),y=topPos-33;
        g.fill(0,0,width,height,0x60000000);
        kiru.swing.ui.RpgSurfaces.frame(g,x,y,showcase?300:200,208,UiTheme.ACCENT,(float)s.inventoryOpacity);
        if(showcase){
            g.fillGradient(leftPos-106,topPos+8,leftPos-20,topPos+168,UiOptions.current.tint(ClientSkin.RAISED),UiOptions.current.tint(ClientSkin.CANVAS));
            kiru.swing.ui.RpgSurfaces.label(g,"ÉQUIPEMENT",leftPos-100,topPos-23,82,.85f,UiTheme.ACCENT,false);
            if(minecraft.player!=null){
                InventoryScreen.extractEntityInInventoryFollowsMouse(g,leftPos-105,topPos+10,leftPos-22,topPos+135,55,.0625f,mx,my,minecraft.player);
                kiru.swing.ui.RpgSurfaces.label(g,minecraft.player.getName().getString(),leftPos-100,topPos+148,78,.8f,UiTheme.TEXT,false);
                var held=minecraft.player.getMainHandItem();
                kiru.swing.ui.RpgSurfaces.label(g,held.isEmpty()?"MAIN VIDE":"EN MAIN",leftPos+28,topPos+8,56,.7f,UiTheme.MUTED,false);
                if(!held.isEmpty()){g.pose().pushMatrix();g.pose().translate(leftPos+31,topPos+24);g.pose().scale(3,3);g.item(held,0,0);g.pose().popMatrix();}
            }
        }
        kiru.swing.ui.RpgSurfaces.menuTitle(g,font,"INVENTAIRE",leftPos+2,topPos-23,.9f,UiTheme.TEXT);
        kiru.swing.ui.RpgSurfaces.rule(g,leftPos+2,topPos-5,170,UiTheme.ACCENT);
        if(!showcase)g.fillGradient(leftPos+26,topPos+8,leftPos+84,topPos+78,UiOptions.current.tint(ClientSkin.RAISED),UiOptions.current.tint(ClientSkin.CANVAS));
        UiTheme.roundedRaw(g,leftPos+4,topPos+139,168,25,UiOptions.current.tint(ClientSkin.RAISED));
        for(var slot:menu.slots){
            int sx=leftPos+slot.x,sy=topPos+slot.y;
            kiru.swing.ui.RpgSurfaces.slot(g,sx-1,sy-1,18,slot.getItem(),mx>=sx&&mx<sx+16&&my>=sy&&my<sy+16,slot.index==0?UiTheme.ACCENT:kiru.swing.ui.RpgSurfaces.STEEL);
        }
        kiru.swing.ui.RpgSurfaces.menuTitle(g,font,"›",leftPos+139,topPos+34,.9f,UiTheme.MUTED);
        if(s.inventoryPlayer&&!showcase&&minecraft.player!=null)
            InventoryScreen.extractEntityInInventoryFollowsMouse(g,leftPos+26,topPos+8,leftPos+84,topPos+78,33,.0625f,mx,my,minecraft.player);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        if(!(kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().inventory)){super.extractLabels(g,mx,my);return;}
        kiru.swing.ui.RpgSurfaces.label(g,"FABRICATION",97,7,75,.8f,UiTheme.MUTED,false);
        kiru.swing.ui.RpgSurfaces.label(g,"OBJETS",98,74,75,.8f,UiTheme.MUTED,false);
    }
    @Override protected boolean hasClickedOutside(double mx,double my,int left,int top){
        if(shortcuts.contains(mx,my))return false;
        if(recipes!=null&&(recipes.modal()||recipes.contains(mx,my)))return false;
        if(mx>=leftPos-(characterShowcase()?112:12)&&mx<leftPos+188&&my>=topPos-33&&my<topPos+175)return false;
        return super.hasClickedOutside(mx,my,left,top);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        boolean modal=recipes!=null&&recipes.modal();super.extractRenderState(g,modal?Integer.MIN_VALUE:mx,modal?Integer.MIN_VALUE:my,dt);
        if(recipes!=null)recipes.draw(g,mx,my,dt);
        boolean nativeBook=!(kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().recipeSidebar)&&minecraft.player!=null&&minecraft.player.getRecipeBook().isOpen(net.minecraft.world.inventory.RecipeBookType.CRAFTING);
        shortcuts.draw(g,mx,my,leftPos-(characterShowcase()?100:0),topPos,new InventoryButtonGeometry.Box(leftPos-(characterShowcase()?112:12),topPos-33,characterShowcase()?300:200,208),recipes==null?null:recipes.bounds(),modal||nativeBook);
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){
        if(!(recipes!=null&&recipes.modal())&&shortcuts.click(event,!menu.getCarried().isEmpty()))return true;
        if(recipes!=null&&recipes.click(event,twice)){setFocused(recipes.search.isFocused()?recipes.search:null);return true;}
        return super.mouseClicked(event,twice);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(recipes!=null&&recipes.wheel(mx,my,dy))return true;return super.mouseScrolled(mx,my,dx,dy);}
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event){
        if(recipes!=null&&recipes.release(event))return true;
        return super.mouseReleased(event);
    }
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event,double dx,double dy){if(shortcuts.contains(event.x(),event.y())||recipes!=null&&(recipes.ownsPress(event)||recipes.modal()||recipes.contains(event.x(),event.y())))return true;return super.mouseDragged(event,dx,dy);}
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){
        if(recipes!=null&&recipes.key(event)){
            setFocused(recipes.search.isFocused()?recipes.search:null);return true;
        }
        return super.keyPressed(event);
    }
    @Override protected List<Component> getTooltipFromContainerItem(ItemStack stack){
        var original=super.getTooltipFromContainerItem(stack);

        if(stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME))return original;
        return original.stream().map(kiru.swing.i18n.FrenchItemNames::localize).toList();
    }
}
