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
        if(pause)main.add(Math.min(1,main.size()),Button.builder(Component.literal("Modules"),b->minecraft.gui.setScreen(new kiru.swing.modules.HubScreen())).build());
        else main.add(Button.builder(Component.literal("Minerite Companion"),b->minecraft.gui.setScreen(new kiru.swing.modules.HubScreen())).build());
        if(main.isEmpty()&&!nativeActions.isEmpty())main.add(nativeActions.removeFirst());
        AbstractButton exit=null,options=null;
        for(var button:List.copyOf(nativeActions)){
            String key=FrontButton.key(button);
            if(Set.of("menu.quit","menu.disconnect","menu.returnToMenu").contains(key)){exit=button;nativeActions.remove(button);}
            else if(key.equals("menu.options")){options=button;nativeActions.remove(button);}
        }
        clearWidgets();minerite$layout=FrontLayout.fit(width,height,pause);var l=minerite$layout;
        for(int i=0;i<main.size();i++)addRenderableWidget(new FrontButton(l.x(),l.actionY(i),l.width(),l.row(),main.get(i),i==0));
        addRenderableWidget(new FrontIconButton(l.dockX(0),l.dockY(),l.dockSize(),"nav_grid","Modules",()->minecraft.gui.setScreen(new kiru.swing.modules.HubScreen())));
        addRenderableWidget(new FrontIconButton(l.dockX(1),l.dockY(),l.dockSize(),"brush","Garde-robe",()->minecraft.gui.setScreen(new kiru.swing.modules.CosmeticsScreen())));
        addRenderableWidget(new FrontIconButton(l.dockX(2),l.dockY(),l.dockSize(),"nav_book","Wiki Minerite",()->minecraft.gui.setScreen(new kiru.swing.wiki.WikiScreen(this))));
        addRenderableWidget(new FrontIconButton(l.dockX(3),l.dockY(),l.dockSize(),"settings","Réglages du Companion",()->minecraft.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(this))));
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
        String title=pause?"Partie en pause":"Minerite";
        float scale=pause?1.45f:1.8f;
        int brandWidth=Math.round(FrontTheme.width(title,true)*scale)+44,brandX=(width-brandWidth)/2;
        FrontTheme.logo(g,brandX,l.logoY()+3,32);
        FrontTheme.text(g,title,brandX+44,l.logoY()+3,scale,FrontTheme.TEXT,true);
        String caption=pause?(minecraft.getCurrentServer()==null?"Monde local":minecraft.getCurrentServer().name):"COMPANION";
        float sub=.75f;
        FrontTheme.fit(g,caption,brandX+44,l.logoY()+26,l.width()-44,.8f,FrontTheme.MUTED,false);
        int profileWidth=Math.min(150,width/3);
        UiTheme.rounded(g,l.edge(),l.edge(),profileWidth,l.dockSize(),0x90101115);
        int textX=l.edge()+10;
        if(pause&&minecraft.player!=null){net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g,minecraft.player.getSkin(),l.edge()+6,l.edge()+5,l.dockSize()-10);textX=l.edge()+l.dockSize();}

        FrontTheme.fit(g,minecraft.getUser().getName(),textX,l.edge()+(l.dockSize()-10)/2,profileWidth-(textX-l.edge())-8,.95f,FrontTheme.TEXT,false);
        if(height>=320)FrontTheme.text(g,"Minerite Companion "+FrontTheme.version(),l.edge(),height-12,.65f,FrontTheme.MUTED,false);
        super.extractRenderState(g,mx,my,dt);ci.cancel();
    }
}
