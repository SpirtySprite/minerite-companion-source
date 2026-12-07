package kiru.swing.modules;

import kiru.swing.front.FrontTheme;
import kiru.swing.hud.HudEditor;
import kiru.swing.hud.UiTheme;
import kiru.swing.ui.ClientBrand;
import kiru.swing.ui.ClientSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A world-overlay launcher. Destinations own their back route to this screen. */
public final class PlayLauncherScreen extends Screen {
    private int left, top, span;
    public PlayLauncherScreen() { super(Component.literal(ClientBrand.name())); }

    @Override protected void init() {
        span=Math.clamp(width*7/10,Math.min(260,width-16),326);
        left=(width-span)/2;
        var pins=ModuleCatalog.ORDER.stream().filter(id->RemoteModules.allowed(id))
                .filter(id->{var pref=kiru.swing.ui.UiOptions.current.modules.get(id);return pref!=null && pref.favourite;})
                .limit(3).toList();
        top=Math.max(2,(height-(pins.isEmpty()?119:145))/2);
        addRenderableWidget(new Tile(left+span-72,top,72,22,"Retour au jeu",null,this::onClose));
        int gap=4, tile=(span-gap*2)/3;
        tile(left,tile,"Modules",Items.COMPARATOR,()->minecraft.gui.setScreen(new HubScreen(this)));
        tile(left+tile+gap,tile,"Modifier le HUD",Items.SPYGLASS,()->minecraft.gui.setScreen(new HudEditor(null,this)));
        var wardrobe=tile(left+(tile+gap)*2,span-2*(tile+gap),"Cosmétiques",Items.ELYTRA,
                ()->minecraft.gui.setScreen(new kiru.swing.cosmetics.CosmeticCatalogScreen(this)));
        wardrobe.active=RemoteModules.allowed("localcosmetics")&&RemoteModules.allowed("cosmetics");
        int half=(span-gap)/2;
        addRenderableWidget(new Tile(left,top+96,half,23,"Réglages",null,()->minecraft.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(this))));
        addRenderableWidget(new Tile(left+half+gap,top+96,span-half-gap,23,"Recherche   Ctrl + K",null,()->minecraft.gui.setScreen(new QuickActionsScreen(this))));
        if(!pins.isEmpty()){
            int cell=(span-(pins.size()-1)*gap)/pins.size();
            int x=left;
            for(String id:pins){
                var pref=kiru.swing.ui.UiOptions.current.modules.get(id);
                String label=pref.alias.isBlank()?ModuleCatalog.name(id):pref.alias;
                addRenderableWidget(new Tile(x,top+122,cell,23,"★ "+label,null,()->ModuleWorkbench.open(id,this)));
                x+=cell+gap;
            }
        }
    }
    private Tile tile(int x,int w,String label,Item item,Runnable action) {
        return addRenderableWidget(new Tile(x,top+30,w,61,label,item,action));
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        UiTheme.rounded(g,left,top,Math.min(span-78,Math.max(76,font.width(ClientBrand.name())+39)),22,ClientSkin.PANEL);
        UiTheme.icon(g,"nav_grid",left+6,top+5,12,UiTheme.ACCENT);
        FrontTheme.fit(g,ClientBrand.name(),left+23,top+5,Math.min(span-112,Math.max(49,font.width(ClientBrand.name())+10)),1.12f,UiTheme.TEXT,true);
        super.extractRenderState(g,mx,my,delta);
    }
    @Override public boolean keyPressed(KeyEvent key) {
        if(ModuleHub.hubKey(key)){onClose();return true;}
        return super.keyPressed(key);
    }
    @Override public boolean isPauseScreen(){return false;}

    private static final class Tile extends Button {
        private final ItemStack stack;
        Tile(int x,int y,int w,int h,String label,Item item,Runnable action) {
            super(x,y,w,h,Component.literal(label),button->action.run(),DEFAULT_NARRATION);
            stack=item==null?ItemStack.EMPTY:new ItemStack(item);
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            boolean focus=active&&isHoveredOrFocused();
            UiTheme.rounded(g,x,y,w,h,focus?ClientSkin.RAISED:ClientSkin.PANEL);
            if(focus)g.fill(x+4,y+h-3,x+w-4,y+h-1,UiTheme.ACCENT);
            if(!stack.isEmpty()){
                g.pose().pushMatrix();
                try {g.pose().translate(x+(w-27)/2,y+6);g.pose().scale(1.7f,1.7f);g.item(stack,0,0);}
                finally {g.pose().popMatrix();}
            }
            FrontTheme.fit(g,getMessage().getString(),x+8,y+(stack.isEmpty()?7:43),w-14,.94f,active?UiTheme.TEXT:UiTheme.MUTED,true);
        }
    }
}
