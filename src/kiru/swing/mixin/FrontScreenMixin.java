package kiru.swing.mixin;

import java.util.*;
import kiru.swing.front.*;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={TitleScreen.class,PauseScreen.class},remap=false)
public abstract class FrontScreenMixin extends Screen {
    @Unique private boolean minerite$styled;
    @Unique private FrontLayout minerite$layout;
    protected FrontScreenMixin(Component title){super(title);}
    @Inject(method="init",at=@At("RETURN"))
    private void minerite$init(CallbackInfo ci){
        boolean pause=(Object)this instanceof PauseScreen;
        minerite$styled=(kiru.swing.modules.RemoteModules.allowed("frontmenus")&&FrontSettings.get().enabled)&&(((Object)this).getClass()==TitleScreen.class||((Object)this).getClass()==PauseScreen.class)
            &&(!pause||((PauseScreen)(Object)this).showsPauseMenu());
        if(!minerite$styled)return;
        var nativeActions=new ArrayList<AbstractButton>();for(var child:children())if(child instanceof AbstractButton button)nativeActions.add(button);
        var main=new ArrayList<AbstractButton>();
        String[] keys=pause?new String[]{"menu.returnToGame","menu.options"}:new String[]{"menu.multiplayer","menu.singleplayer"};
        for(String key:keys)for(var button:List.copyOf(nativeActions))if(FrontButton.key(button).equals(key)){main.add(button);nativeActions.remove(button);break;}
        if(main.isEmpty()&&!nativeActions.isEmpty())main.add(nativeActions.removeFirst());
        AbstractButton exit=null,options=null;
        for(var button:List.copyOf(nativeActions)){
            String key=FrontButton.key(button);
            if(Set.of("menu.quit","menu.disconnect","menu.returnToMenu").contains(key)){exit=button;nativeActions.remove(button);}
            else if(key.equals("menu.options")){options=button;nativeActions.remove(button);}
        }
        var clicker=Button.builder(Component.literal("Mine de poche"),b->kiru.swing.clicker.ClickerRuntime.open(this)).build();clicker.active=kiru.swing.modules.RemoteModules.allowed("clicker");nativeActions.add(clicker);
        clearWidgets();minerite$layout=FrontLayout.fit(width,height,pause);var l=minerite$layout;
        for(int i=0;i<main.size();i++)addRenderableWidget(new FrontButton(l.actionX(i,main.size()),l.y(),l.width(),l.row(),main.get(i),i==0));
        addRenderableWidget(new FrontIconButton(l.dockX(0),l.dockY(),l.dockSize(),"nav_grid","Modules",()->minecraft.gui.setScreen(new kiru.swing.modules.HubScreen())));
        addRenderableWidget(new FrontIconButton(l.dockX(1),l.dockY(),l.dockSize(),"brush","Garde-robe",()->minecraft.gui.setScreen(new kiru.swing.modules.CosmeticsScreen())));
        addRenderableWidget(new FrontIconButton(l.dockX(2),l.dockY(),l.dockSize(),"nav_book","Wiki Minerite",()->kiru.swing.wiki.WikiBrowserScreen.open(this)));
        addRenderableWidget(new FrontIconButton(l.dockX(3),l.dockY(),l.dockSize(),"settings","Réglages de " + kiru.swing.ui.ClientBrand.name(),()->minecraft.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(this))));
        var more=List.copyOf(nativeActions);
        addRenderableWidget(new FrontIconButton(l.dockX(4),l.dockY(),l.dockSize(),"nav_more","Autres options",()->minecraft.gui.setScreen(new FrontActionsScreen(this,more))));
        if(options!=null)addRenderableWidget(new FrontIconButton(width-l.edge()-l.dockSize()*2-6,l.edge(),l.dockSize(),"settings",options));
        if(exit!=null){if(pause&&width>=600)addRenderableWidget(new FrontButton(width-l.edge()-115,height-l.edge()-l.dockSize(),115,l.dockSize(),exit,false));
            else addRenderableWidget(new FrontIconButton(width-l.edge()-l.dockSize(),l.edge(),l.dockSize(),"nav_close",exit));}
        kiru.swing.web.FrontWeb.attach(this,pause,main,more,options,exit);
    }
    @Inject(method="extractBackground",at=@At("HEAD"),cancellable=true)
    private void minerite$background(GuiGraphicsExtractor g,int mx,int my,float dt,CallbackInfo ci){if(minerite$styled)ci.cancel();}
    @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true)
    private void minerite$render(GuiGraphicsExtractor g,int mx,int my,float dt,CallbackInfo ci){
        if(kiru.swing.web.WebUi.active(this))return;
        if(!minerite$styled)return;
        boolean pause=(Object)this instanceof PauseScreen;var l=minerite$layout;
        FrontTheme.background(g,pause);
        String title=pause?"Partie en pause":kiru.swing.ui.ClientBrand.name();
        float scale=pause?1.55f:2.05f;
        FrontTheme.logo(g,l.logoX(),l.logoY(),l.logoSize());
        FrontTheme.text(g,title,(width-Math.round(FrontTheme.width(title,true)*scale))/2,l.logoY()+l.logoSize()+5,scale,kiru.swing.ui.ClientSkin.TEXT,true);
        int profileWidth=Math.min(150,width/3);
        UiTheme.rounded(g,l.edge(),l.edge(),profileWidth,l.dockSize(),(kiru.swing.ui.ClientSkin.PANEL & 0xFFFFFF) | 0xDF000000);
        int textX=l.edge()+10;
        if(pause&&minecraft.player!=null){net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g,minecraft.player.getSkin(),l.edge()+6,l.edge()+5,l.dockSize()-10);textX=l.edge()+l.dockSize();}

        FrontTheme.fit(g,minecraft.getUser().getName(),textX,l.edge()+(l.dockSize()-10)/2,profileWidth-(textX-l.edge())-8,.95f,FrontTheme.TEXT,false);
        if(height>=320)FrontTheme.text(g,kiru.swing.ui.ClientBrand.name()+" "+FrontTheme.version(),l.edge(),height-12,.65f,FrontTheme.MUTED,false);
        super.extractRenderState(g,mx,my,dt);ci.cancel();
    }
}
