package kiru.swing.ui;

import java.util.*;
import kiru.swing.hud.*;
import kiru.swing.modules.*;
import kiru.swing.stats.StatsScreen.FlatButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class FirstLaunchScreen extends Screen {
    private final Screen parent;
    private final UiOptions original,draft;
    private final Set<String> selected=new HashSet<>(SetupPresets.ESSENTIAL);
    private int step,hud,page,x,y,w,h,left;
    private boolean finished;
    public FirstLaunchScreen(Screen parent){super(Component.literal("Bienvenue dans le Companion"));this.parent=parent;original=ModuleSettings.data.interfaceUi;draft=new com.google.gson.Gson().fromJson(new com.google.gson.Gson().toJson(original),UiOptions.class);ModuleSettings.data.interfaceUi=draft;InterfaceTheme.apply();}
    @Override protected void init(){
        w=Math.min(720,width-20);h=Math.min(430,height-20);x=(width-w)/2;y=(height-h)/2;left=w>=560||step==1?w/2:w-32;
        int bx=x+16,by=y+76,bw=left-16;
        if(step==0){
            for(int i=0;i<3;i++){var theme=new UiOptions.Theme[]{UiOptions.Theme.OBSIDIAN,UiOptions.Theme.PAPER,UiOptions.Theme.MOCHA}[i];var label=new UiOptions();label.theme=theme;addRenderableWidget(new FlatButton(bx,by+i*26,bw,label.themeName()+(draft.theme==theme?" · sélectionné":""),()->theme(theme)));}
            addRenderableWidget(new FlatButton(bx,by+84,bw,"Autres thèmes : "+draft.themeName(),()->theme(UiOptions.Theme.values()[(draft.theme.ordinal()+1)%UiOptions.Theme.values().length])));
        }else if(step==1){for(int i=0;i<3;i++){int at=i;addRenderableWidget(new FlatButton(bx,by+i*32,bw,SetupPresets.HUD_NAMES[i]+(hud==i?" · sélectionné":""),()->{hud=at;rebuildWidgets();}));}}
        else{
            int half=(bw-6)/2;addRenderableWidget(new FlatButton(bx,by,half,"Essentiel",()->{selected.clear();selected.addAll(SetupPresets.ESSENTIAL);rebuildWidgets();}));addRenderableWidget(new FlatButton(bx+half+6,by,half,"Confort",()->{selected.clear();selected.addAll(SetupPresets.COMFORT);rebuildWidgets();}));
            int rows=Math.max(1,(h-178)/26),pages=(ModuleCatalog.ORDER.size()+rows-1)/rows;page=Math.clamp(page,0,pages-1);
            for(int i=page*rows;i<Math.min(ModuleCatalog.ORDER.size(),(page+1)*rows);i++){String id=ModuleCatalog.ORDER.get(i);var button=addRenderableWidget(new FlatButton(bx,by+32+(i%rows)*26,bw,(selected.contains(id)?"✓ ":"○ ")+ModuleCatalog.name(id)+(RemoteModules.allowed(id)?"":" · indisponible"),()->{if(!selected.remove(id))selected.add(id);rebuildWidgets();}));button.active=RemoteModules.allowed(id);}
            addRenderableWidget(new FlatButton(bx,y+h-75,half,"< Modules",()->{page=Math.max(0,page-1);rebuildWidgets();}));addRenderableWidget(new FlatButton(bx+half+6,y+h-75,half,"Modules >",()->{page=Math.min(pages-1,page+1);rebuildWidgets();}));
        }
        addRenderableWidget(new FlatButton(x+16,y+h-31,76,step==0?"Plus tard":"Précédent",()->{if(step==0)onClose();else{step--;rebuildWidgets();}}));
        addRenderableWidget(new FlatButton(x+w-110,y+h-31,94,step==2?"Terminer":"Continuer",()->{if(step<2){step++;rebuildWidgets();}else apply();}));
        kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction);
    }
    private com.google.gson.JsonObject webModel(){
        var model=kiru.swing.web.WebUi.page("setup","Votre Companion, à votre façon",new String[]{"Choisissez l’ambiance de vos menus.","Choisissez un point de départ pour votre HUD.","Gardez les outils qui vous sont utiles."}[step]);model.addProperty("step",step);model.addProperty("previewTheme",draft.themeName());var nav=new com.google.gson.JsonArray();for(int i=0;i<3;i++)nav.add(kiru.swing.web.WebUi.object("id","step:"+i,"label",(i+1)+". "+new String[]{"Apparence","Disposition du HUD","Modules"}[i],"selected",step==i));model.add("navigation",nav);var cards=new com.google.gson.JsonArray();if(step==0){for(var theme:UiOptions.Theme.values()){var palette=new UiOptions();palette.theme=theme;cards.add(kiru.swing.web.WebUi.object("id","theme:"+theme.ordinal(),"label",palette.themeName(),"selected",draft.theme==theme,"background",String.format("#%06x",palette.tint(0xFF15171D)&0xFFFFFF),"ink",String.format("#%06x",palette.text()&0xFFFFFF),"accent",palette.defaultAccent(),"style","SOLID","mode","STANDARD"));}}else if(step==1){for(int i=0;i<3;i++)cards.add(kiru.swing.web.WebUi.object("id","hud:"+i,"label",SetupPresets.HUD_NAMES[i],"selected",hud==i,"background","#15171d","ink","#e9eaed","accent",draft.accent,"style","SOLID","mode",i==0?"STANDARD":i==1?"COMPACT":"LIST"));}else for(String id:ModuleCatalog.ORDER)cards.add(kiru.swing.web.WebUi.object("id","module:"+id,"label",ModuleCatalog.name(id),"selected",selected.contains(id),"disabled",!RemoteModules.allowed(id),"help",RemoteModules.allowed(id)?"":RemoteModules.reason(id)));model.add("cards",cards);var footer=new com.google.gson.JsonArray();footer.add(kiru.swing.web.WebUi.object("id","back","label",step==0?"Plus tard":"Précédent"));footer.add(kiru.swing.web.WebUi.object("id","next","label",step==2?"Terminer":"Continuer"));model.add("footer",footer);return model;
    }
    private void webAction(String id,String value){if(id.startsWith("theme:")){int at=Integer.parseInt(id.substring(6));if(at>=0&&at<UiOptions.Theme.values().length)theme(UiOptions.Theme.values()[at]);}else if(id.startsWith("hud:")){int at=Integer.parseInt(id.substring(4));if(at>=0&&at<3)hud=at;}else if(id.startsWith("module:")){String module=id.substring(7);if(ModuleCatalog.ORDER.contains(module)&&RemoteModules.allowed(module)){if(!selected.remove(module))selected.add(module);}}else if(id.startsWith("step:")){int at=Integer.parseInt(id.substring(5));if(at>=0&&at<3){step=at;rebuildWidgets();}}else if(id.equals("back")){if(step==0)onClose();else{step--;rebuildWidgets();}}else if(id.equals("next")){if(step<2){step++;rebuildWidgets();}else apply();}}
    private void theme(UiOptions.Theme theme){draft.theme=theme;draft.accent=draft.defaultAccent();InterfaceTheme.apply();rebuildWidgets();}
    private void apply(){
        SetupPresets.hud(HudLayout.settings,hud);
        for(String id:ModuleCatalog.ORDER)if(RemoteModules.allowed(id)&&ModuleControls.enabled(id)!=selected.contains(id))ModuleControls.toggle(id);
        ModuleSettings.data.autoMiningEnabled=false;AutoMining.stop();
        HudLayout.save();InterfaceTheme.save();FirstLaunch.finish();finished=true;minecraft.gui.setScreen(parent);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        UiTheme.screen(g,x,y,w,h);UiTheme.label(g,"Votre Companion, à votre façon",x+16,y+15,w-32,1.25f,UiTheme.TEXT,true);
        String[] titles={"1 / 3 · Choisir un thème","2 / 3 · Organiser le HUD","3 / 3 · Choisir les modules"};UiTheme.label(g,titles[step],x+16,y+40,w-32,.9f,UiTheme.ACCENT,true);
        if(w>=560||step==1){
            int px=x+left+14,py=y+76,pw=w-left-30,ph=h-131;UiTheme.rounded(g,px,py,pw,ph,0xFF17191E);
            UiTheme.label(g,"Aperçu · données d’exemple",px+12,py+12,pw-24,.8f,UiTheme.MUTED,false);
            if(step==0){for(int i=0;i<3;i++){SurfacePainter.draw(g,px+12,py+40+i*52,pw-24,43,draft.cardStyle,UiTheme.ACCENT,0,i==0,1);UiTheme.label(g,new String[]{"Objectifs de pioche","Session de minage","Recettes du serveur"}[i],px+23,py+52+i*52,pw-46,.85f,UiTheme.TEXT,true);}}
            else if(w<560){g.pose().pushMatrix();try{g.pose().translate(px+5,py+32);g.pose().scale(.5f,.5f);int rw=(pw-10)*2,rh=(ph-36)*2,sz=Math.max(45,(rw-12)/2);preview(g,0,0,sz,"Objectifs","3 / 6",hud==2,true);preview(g,rw-sz,0,sz,"Session","12,4k$",hud==2,true);if(rh>=90)preview(g,rw-sz,rh-44,sz,"Fabrication","48 / 64",hud==2,true);}finally{g.pose().popMatrix();}}
            else{int size=hud==1?64:85;boolean plain=hud==2;preview(g,px+10,py+40,size,"Objectifs","3 / 6",plain,selected.contains("objectives"));preview(g,px+pw-size-10,py+40,size,"Session","12,4k$",plain,selected.contains("session"));preview(g,px+pw-size-10,py+ph-70,size,"Fabrication","48 / 64",plain,selected.contains("crafting"));UiTheme.label(g,SetupPresets.HUD_NAMES[hud],px+12,py+ph-21,pw-24,.8f,UiTheme.MUTED,false);}
        }
        UiTheme.label(g,"Tout reste modifiable dans les réglages. Le minage automatique reste désactivé.",x+16,y+h-49,w-32,.68f,UiTheme.MUTED,false);super.extractRenderState(g,mx,my,dt);
    }
    private static void preview(GuiGraphicsExtractor g,int x,int y,int w,String title,String value,boolean plain,boolean visible){if(!visible)return;if(!plain)UiTheme.rounded(g,x,y,w,44,0xE02A2C32);UiTheme.label(g,title,x+7,y+8,w-14,.65f,UiTheme.MUTED,false);UiTheme.label(g,value,x+7,y+23,w-14,.85f,UiTheme.TEXT,true);}
    @Override public void removed(){if(!finished){ModuleSettings.data.interfaceUi=original;InterfaceTheme.apply();}}
    @Override public void onClose(){if(!finished){ModuleSettings.data.interfaceUi=original;InterfaceTheme.apply();FirstLaunch.finish();}minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
