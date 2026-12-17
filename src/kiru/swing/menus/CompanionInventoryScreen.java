package kiru.swing.menus;

import kiru.swing.ui.UiOptions;
import kiru.swing.ui.ClientSkin;
import kiru.swing.hud.UiTheme;
import kiru.swing.ui.RpgSurfaces;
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
    private int extension;
    private boolean framed,recipeMode;
    private boolean docked(){return framed&&shortcuts.dockable();}
    private boolean browsing(){return recipes!=null&&(!docked()||recipeMode||recipes.modal());}
    private void switchBrowser(boolean open){
        recipeMode=open;
        recipes.search.active=recipes.search.visible=browsing();
        setFocused(open?recipes.search:null);
    }
    @Override public InventoryRecipes companionRecipeBrowser(){return recipes;}
    private final InventoryButtons shortcuts=new InventoryButtons(this);
    static boolean showcaseFits(int left,int height){return kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().inventory&&PlayUiSettings.get().inventoryPlayer&&left>=116&&height>=220;}
    private boolean characterShowcase(){return showcaseFits(leftPos,height);}
    public CompanionInventoryScreen(Player player){super(player);}
    @Override protected void init(){
        var previous=recipes;recipes=null;extension=0;framed=false;
        if((kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().recipeSidebar)&&minecraft.player!=null)minecraft.player.getRecipeBook().setOpen(net.minecraft.world.inventory.RecipeBookType.CRAFTING,false);
        super.init();
        if((kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().recipeSidebar)){
            for(var child:children())if(child instanceof net.minecraft.client.gui.components.ImageButton button){button.visible=false;button.active=false;}
            // On wide screens place the browser on the left, with the player in the
            // middle and the native equipment/crafting grid on the right.
            boolean wide=width>=455&&height>=230&&PlayUiSettings.get().inventory;
            int panel=PlayUiSettings.get().inventoryPlayer?300:200;
            if(wide&&height>=244)topPos=(height-241)/2+66;
            int browser=Math.min(158,width-panel-76);
            int start=(width-panel-browser-8)/2;
            int shift=wide?start+browser+8+panel-188-leftPos:Math.max(24-leftPos,Math.min(0,width-leftPos-293));
            if(shift!=0){leftPos+=shift;for(var child:children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget)widget.setX(widget.getX()+shift);}
            int rx=wide?start:leftPos+194,rw=wide?browser:width-rx-6,ry=Math.max(6,topPos-33);
            if(wide)extension=browser+8;
            if(rw>=60){
                recipes=new InventoryRecipes(rx,ry,rw,wide?208:height-ry-6,wide?-1:leftPos+imageWidth+2);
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
        var ui=UiOptions.current;
        float opacity=(float)s.inventoryOpacity;
        int accent=ui.accentColor();
        g.fill(0,0,width,height,UiTheme.alpha(0xff030812,(float)ui.dim));
        boolean web=kiru.swing.web.WebContainers.inventory(g,x,y,showcase?300:200,208,
            showcase?100:0,accent,opacity,menu,leftPos,topPos,mx,my,extension,recipeMode||!shortcuts.dockable());
        framed=web&&extension>0&&extension+(showcase?300:200)>=392&&kiru.swing.web.WebContainers.barHeight(y,extension+(showcase?300:200))>0;
        if(close!=null)close.visible=close.active=!framed;
        if(recipes!=null)recipes.search.visible=recipes.search.active=browsing();
        if(!web)RpgSurfaces.window(g,leftPos-12,y,200,208,accent,opacity);
        if(showcase){
            if(close!=null)close.visible=close.active=!framed;
        if(recipes!=null)recipes.search.visible=recipes.search.active=browsing();
        if(!web)RpgSurfaces.window(g,x,y,95,208,accent,opacity);
            if(!web)RpgSurfaces.landscape(g,x+2,y+2,91,204,.96f*opacity);
            RpgSurfaces.label(g,"ÉQUIPEMENT",x+10,y+11,78,.88f,ui.text(),true);
            if(minecraft.player!=null){
                UiTheme.roundedRaw(g,x+14,y+164,67,5,0x64000000,2);
                InventoryScreen.extractEntityInInventoryFollowsMouse(g,x+4,y+27,x+91,y+168,57,.0625f,mx,my,minecraft.player);
                RpgSurfaces.label(g,minecraft.player.getName().getString(),x+9,y+180,78,.95f,ui.text(),false);
                int filled=0;
                for(int i=5;i<=8;i++)if(menu.slots.get(i).hasItem())filled++;
                for(int i=0;i<4;i++)g.fill(x+9+20*i,y+195,x+26+20*i,y+197,i<filled?accent:ui.line());
                var held=minecraft.player.getMainHandItem();
                RpgSurfaces.label(g,held.isEmpty()?"MAIN VIDE":"EN MAIN",leftPos+30,topPos+8,55,.7f,ui.muted(),false);
                if(!held.isEmpty())RpgSurfaces.showcase(g,held,leftPos+28,topPos+17,54,60,accent);
            }
        }
        kiru.swing.ui.ModuleIdentity.draw(g,"inventory",leftPos,y+8,14);
        if(!web)RpgSurfaces.label(g,"INVENTAIRE",leftPos+20,y+10,127,1.04f,ui.text(),true);
        RpgSurfaces.rule(g,leftPos,y+27,176,accent);
        if(!showcase)RpgSurfaces.landscape(g,leftPos+26,topPos+8,58,70,.85f*opacity);
        g.fill(leftPos+7,topPos+140,leftPos+169,topPos+141,accent);
        if(!web)for(var slot:menu.slots){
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
        int occupied=0;
        for(int i=9;i<36;i++)if(menu.slots.get(i).hasItem())occupied++;
        RpgSurfaces.label(g,"SAC   "+occupied+" / 27",98,73,75,.78f,UiTheme.MUTED,false);
    }
    @Override protected boolean hasClickedOutside(double mx,double my,int left,int top){
        if(framed&&mx>=leftPos-(characterShowcase()?112:12)-extension&&mx<leftPos+188&&my>=topPos-66&&my<topPos+175)return false;
        if(shortcuts.contains(mx,my))return false;
        if(recipes!=null&&(recipes.modal()||recipes.contains(mx,my)))return false;
        if(mx>=leftPos-(characterShowcase()?112:12)&&mx<leftPos+188&&my>=topPos-33&&my<topPos+175)return false;
        return super.hasClickedOutside(mx,my,left,top);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        boolean modal=recipes!=null&&recipes.modal();super.extractRenderState(g,modal?Integer.MIN_VALUE:mx,modal?Integer.MIN_VALUE:my,dt);
        if(browsing())recipes.draw(g,mx,my,dt);
        if(docked()){
            shortcuts.dock(g,recipes.bounds().x(),topPos-33,extension-8,mx,my,!browsing());
            return;
        }
        boolean nativeBook=!(kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&PlayUiSettings.get().recipeSidebar)&&minecraft.player!=null&&minecraft.player.getRecipeBook().isOpen(net.minecraft.world.inventory.RecipeBookType.CRAFTING);
        int anchor=leftPos-(characterShowcase()?100:0);
        if(recipes!=null&&recipes.bounds().x()<anchor)anchor=recipes.bounds().x()+12;
        shortcuts.draw(g,mx,my,anchor,topPos,new InventoryButtonGeometry.Box(leftPos-(characterShowcase()?112:12),topPos-33,characterShowcase()?300:200,208),recipes==null?null:recipes.bounds(),modal||nativeBook);
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){
        if(framed&&recipes!=null&&!recipes.modal()){
            int fullWidth=extension+(characterShowcase()?300:200);
            int tab=kiru.swing.web.WebContainers.tabAt(event.x(),event.y(),leftPos+188-fullWidth,topPos-33,fullWidth);
            if(tab>=0){
                if(event.button()==0&&menu.getCarried().isEmpty()){
                    if(tab==0)switchBrowser(false);
                    if(tab==1)switchBrowser(true);
                    if(tab==3)onClose();
                    if(tab==2)minecraft.gui.setScreen(new InventoryButtonEditorScreen(this));
                }
                return true;
            }
        }
        if(!(docked()&&browsing())&&!(recipes!=null&&recipes.modal())&&shortcuts.click(event,!menu.getCarried().isEmpty()))return true;
        if(browsing()&&recipes.click(event,twice)){setFocused(recipes.search.isFocused()?recipes.search:null);return true;}
        return super.mouseClicked(event,twice);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(browsing()&&recipes.wheel(mx,my,dy))return true;return super.mouseScrolled(mx,my,dx,dy);}
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event){
        if(browsing()&&recipes.release(event))return true;
        return super.mouseReleased(event);
    }
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event,double dx,double dy){if(shortcuts.contains(event.x(),event.y())||recipes!=null&&(recipes.ownsPress(event)||recipes.modal()||recipes.contains(event.x(),event.y())))return true;return super.mouseDragged(event,dx,dy);}
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){
        if(docked()&&!recipes.modal()&&event.hasControlDown()&&event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_F)switchBrowser(true);
        if(browsing()&&recipes.key(event)){
            setFocused(recipes.search.isFocused()?recipes.search:null);return true;
        }
        if(docked()&&recipeMode&&event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE){switchBrowser(false);return true;}
        return super.keyPressed(event);
    }
    @Override protected List<Component> getTooltipFromContainerItem(ItemStack stack){
        var original=super.getTooltipFromContainerItem(stack);

        if(stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME))return original;
        return original.stream().map(kiru.swing.i18n.FrenchItemNames::localize).toList();
    }
}
