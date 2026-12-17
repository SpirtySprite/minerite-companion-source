package kiru.swing.modules;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import kiru.swing.front.FrontTheme;
import kiru.swing.hud.HudEditor;
import kiru.swing.hud.UiTheme;
import kiru.swing.ui.ClientSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Keyboard-first navigation shared by both client renderers. */
public final class QuickActionsScreen extends Screen {
    private record Destination(String name,String group,String icon,Runnable open) {}
    private final Screen parent;
    private List<Destination> entries=List.of(),matches=List.of();
    private final List<Result> buttons=new ArrayList<>();
    private String query="";
    private EditBox search;
    private int x,y,w,h,capacity,selected,offset;

    public QuickActionsScreen(Screen parent){super(Component.literal("Accès rapides"));this.parent=parent;}

    public static boolean shortcut(KeyEvent event){
        if(!event.hasControlDown()||event.key()!=InputConstants.KEY_K)return false;
        var mc=Minecraft.getInstance();
        var screen=mc.gui.screen();
        if(screen instanceof QuickActionsScreen palette){palette.onClose();return true;}
        if(screen==null && mc.player!=null){mc.gui.setScreen(new QuickActionsScreen(null));return true;}
        if(screen==null||screen instanceof KeybindScreen||screen instanceof kiru.swing.ui.FirstLaunchScreen)return false;
        if(!screen.getClass().getName().startsWith("kiru.swing.")&&!kiru.swing.web.WebUi.active(screen)
                &&!kiru.swing.front.MinecraftMenuStyle.active())return false;
        mc.gui.setScreen(new QuickActionsScreen(screen));
        return true;
    }

    private List<Destination> destinations(){
        var list=new ArrayList<Destination>();
        list.add(new Destination("Modules","Catalogue","nav_grid",()->minecraft.gui.setScreen(parent instanceof HubScreen?parent:new HubScreen())));
        if(minecraft.player!=null)list.add(new Destination("Éditeur du HUD","Affichage en jeu","hud",()->minecraft.gui.setScreen(new HudEditor(null,this))));
        if(RemoteModules.allowed("localcosmetics")&&RemoteModules.allowed("cosmetics"))
            list.add(new Destination("Catalogue des cosmétiques","Cosmétiques","brush",()->minecraft.gui.setScreen(new kiru.swing.cosmetics.CosmeticCatalogScreen(this))));
        list.add(new Destination("Réglages du client","Apparence et commandes","settings",()->minecraft.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(this))));
        list.add(new Destination("Raccourcis clavier","Commandes","settings",()->minecraft.gui.setScreen(new KeybindScreen(this))));
        list.add(new Destination("Wiki Minerite","Guides du serveur","nav_book",()->kiru.swing.wiki.WikiBrowserScreen.open(this)));
        if(RemoteModules.allowed("session"))list.add(new Destination("Historique des sessions","Statistiques de minage","session",()->ModuleControls.open("session")));
        if(RemoteModules.allowed("crafting"))list.add(new Destination("Calculateur de fabrication","Recettes et matériaux","pickaxe",()->ModuleControls.open("crafting")));
        list.add(new Destination("Extensions","Catalogue et autorisations","nav_more",()->minecraft.gui.setScreen(new kiru.swing.addons.AddonsScreen(this))));
        var ids=new ArrayList<>(ModuleCatalog.ORDER);
        for(var extension:kiru.swing.addons.AddonManager.modules())ids.add(kiru.swing.addons.AddonManager.moduleId(extension));
        for(var extension:kiru.swing.addons.JavaAddons.modules())ids.add(extension.id());
        for(String id:ids)if(RemoteModules.allowed(id)){
            var view=kiru.swing.ui.UiOptions.current.modules.get(id);
            String name=view!=null&&!view.alias.isBlank()?view.alias:ModuleCatalog.name(id);
            list.add(new Destination(name,"Module · "+ModuleCatalog.category(id),"nav_grid",()->ModuleWorkbench.open(id,this)));
        }
        return list;
    }
    @Override protected void init(){
        w=Math.min(376,Math.max(260,width*4/5));capacity=Math.clamp((height*4/5-72)/26,3,7);
        h=72+capacity*26;x=(width-w)/2;y=(height-h)/2;
        entries=destinations();
        search=addRenderableWidget(new EditBox(font,x+12,y+30,w-24,20,Component.literal("Rechercher un outil ou un module")));
        search.setMaxLength(80);search.setHint(Component.literal("Rechercher un outil ou un module…"));search.setValue(query);
        search.setResponder(value->{query=value;selected=0;offset=0;filter();});
        buttons.clear();filter();setInitialFocus(search);
    }
    private void filter(){
        matches=entries.stream().filter(e->query.isBlank()||ModuleCatalog.matches(query,e.name(),e.group())).toList();
        selected=Math.clamp(selected,0,Math.max(0,matches.size()-1));
        showRows();
    }
    private void showRows(){
        for(var button:buttons)removeWidget(button);
        buttons.clear();
        offset=Math.clamp(offset,0,Math.max(0,matches.size()-capacity));
        for(int i=offset;i<Math.min(matches.size(),offset+capacity);i++){
            int index=i;
            var button=addRenderableWidget(new Result(index,x+6,y+55+(i-offset)*26,w-12,matches.get(i)));
            buttons.add(button);
        }
    }
    private void move(int delta){
        if(matches.isEmpty())return;
        selected=Math.clamp(selected+delta,0,matches.size()-1);
        int start=Math.clamp(offset,Math.max(0,selected-capacity+1),selected);
        if(start!=offset){offset=start;showRows();}
    }
    @Override public boolean keyPressed(KeyEvent event){
        if(getFocused()==search){
            switch(event.key()){
                case InputConstants.KEY_UP -> {move(-1);return true;}
                case InputConstants.KEY_DOWN -> {move(1);return true;}
                case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> {if(!matches.isEmpty())matches.get(selected).open().run();return true;}
            }
        }
        return super.keyPressed(event);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){
        if(mx<x||mx>x+w||my<y+50||my>y+h||dy==0)return false;
        offset=Math.clamp(offset+(dy>0?-1:1),0,Math.max(0,matches.size()-capacity));
        selected=Math.clamp(selected,offset,Math.max(offset,Math.min(matches.size()-1,offset+capacity-1)));
        showRows();return true;
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(minecraft.level==null)minecraft.gameRenderer.panorama().extractRenderState(g,width,height);
        UiTheme.screen(g,x,y,w,h);
        UiTheme.label(g,"Accès rapides",x+12,y+11,w-115,1f,UiTheme.TEXT,true);
        UiTheme.label(g,"Ctrl + K",x+w-56,y+11,46,.78f,UiTheme.MUTED,false);
        if(matches.isEmpty())UiTheme.label(g,"Aucun outil trouvé",x+14,y+63,w-28,.9f,UiTheme.MUTED,false);
        UiTheme.label(g,"↑ ↓  Choisir     Entrée  Ouvrir     Échap  Retour",x+12,y+h-14,w-70,.68f,UiTheme.MUTED,false);
        UiTheme.label(g,String.valueOf(matches.size()),x+w-38,y+h-14,28,.68f,UiTheme.MUTED,false);
        super.extractRenderState(g,mx,my,delta);
        if(query.isEmpty()&&search.isFocused())UiTheme.label(g,"Rechercher un outil ou un module…",x+22,y+36,w-44,.8f,UiTheme.MUTED,false);
    }
    private final class Result extends Button {
        private final Destination entry;
        private final int index;
        Result(int index,int x,int y,int width,Destination entry){
            super(x,y,width,25,Component.literal(entry.name()+" · "+entry.group()),b->entry.open().run(),DEFAULT_NARRATION);
            this.index=index;this.entry=entry;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta){
            int x=getX(),y=getY(),w=getWidth();boolean active=isHoveredOrFocused()||index==selected;
            if(active)UiTheme.rounded(g,x,y,w,25,index==selected?ClientSkin.RAISED:ClientSkin.PANEL);
            UiTheme.icon(g,entry.icon(),x+6,y+7,11,active?UiTheme.ACCENT:UiTheme.MUTED);
            int right=Math.min(113,w/3);
            FrontTheme.fit(g,entry.name(),x+23,y+8,w-right-31,.87f,UiTheme.TEXT,active);
            FrontTheme.fit(g,entry.group(),x+w-right,y+9,right-7,.68f,UiTheme.MUTED,false);
        }
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
