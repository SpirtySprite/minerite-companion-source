package kiru.swing.ui;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.*;
import kiru.swing.front.FrontTheme;
import kiru.swing.hud.HudLayout;
import kiru.swing.hud.UiTheme;
import kiru.swing.modules.*;
import kiru.swing.stats.StatsScreen.FlatButton;
import kiru.swing.web.WebUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class FirstLaunchScreen extends Screen {
    private static final String[] STEPS = {"Palette","HUD","Modules"};
    private static final String[] TITLES = {"Choisir une palette","Placer les informations en jeu","Activer les modules"};
    private static final String[] HELP = {
            "Les menus utilisent immédiatement les couleurs choisies.",
            "Choisissez un point de départ. Le HUD se déplace ensuite avec F10.",
            "Vous retrouverez ces outils avec Maj droite."
    };
    private final Screen parent;
    private final UiOptions original, draft;
    private final Set<String> selected = new HashSet<>();
    private boolean finished, hudChanged;
    private int step, hud, page, x, y, w, h;

    public FirstLaunchScreen(Screen parent) {
        super(Component.literal("Configurer " + ClientBrand.name()));
        this.parent = parent;
        if(FirstLaunch.pending()) selected.addAll(SetupPresets.ESSENTIAL);
        else for(String id:ModuleCatalog.ORDER) if(id.equals("auto")?ModuleSettings.data.autoMiningEnabled:ModuleControls.enabled(id))selected.add(id);
        original = ModuleSettings.data.interfaceUi;
        var gson = new Gson();
        draft = gson.fromJson(gson.toJson(original),UiOptions.class);
        ModuleSettings.data.interfaceUi = draft;
        InterfaceTheme.apply();
    }

    private void navigate(int target) { step = Math.clamp(target,0,2);page = 0;rebuildWidgets(); }
    private void preset(Set<String> ids) { selected.clear();selected.addAll(ids);rebuildWidgets(); }
    private void theme(int index) {
        draft.theme = UiOptions.Theme.values()[index];
        draft.accent = draft.defaultAccent();
        InterfaceTheme.apply();
        rebuildWidgets();
    }
    private void chooseHud(int index) { hud = index;hudChanged = true;rebuildWidgets(); }
    private void module(String id) { if(RemoteModules.allowed(id)){if(!selected.remove(id))selected.add(id);rebuildWidgets();} }
    private void back() { if(step==0)onClose();else navigate(step-1); }
    private void next() { if(step==2)apply();else navigate(step+1); }

    @Override protected void init() {
        w = Math.min(484,width-2*ClientSkin.PAD);
        h = Math.min(308,height-2*ClientSkin.PAD);
        x=(width-w)/2;y=(height-h)/2;
        int left=x+ClientSkin.PAD, usable=w-2*ClientSkin.PAD, gap=4;
        int tabWidth=(usable-gap*2)/3;
        for(int i=0;i<STEPS.length;i++){
            int index=i;
            addRenderableWidget(new FlatButton(left+i*(tabWidth+gap),y+34,tabWidth,STEPS[i],()->navigate(index)));
        }
        List<String> labels=new ArrayList<>(), ids=new ArrayList<>();
        if(step==0) {
            for(var palette:UiOptions.Theme.values()){
                var sample=new UiOptions();sample.theme=palette;
                labels.add((draft.theme==palette?"✓ ":"")+sample.themeName());ids.add("theme:"+palette.ordinal());
            }
        } else if(step==1) {
            for(int i=0;i<SetupPresets.HUD_NAMES.length;i++){
                labels.add((i==hud?"✓ ":"")+SetupPresets.HUD_NAMES[i]);ids.add("hud:"+i);
            }
        } else {
            for(String id:ModuleCatalog.ORDER){
                if(id.equals("oresweep"))continue;
                labels.add((selected.contains(id)?"✓ ":"")+ModuleCatalog.name(id));ids.add("module:"+id);
            }
        }
        int columns=step==1?3:(w>=410?3:2);
        int start=y+88;
        int rows=Math.max(1,(y+h-59-start)/24);
        int capacity=columns*rows, pages=(ids.size()+capacity-1)/capacity;
        page=Math.clamp(page,0,Math.max(0,pages-1));
        int buttonWidth=(usable-(columns-1)*gap)/columns;
        for(int i=page*capacity;i<Math.min(ids.size(),(page+1)*capacity);i++){
            int index=i%capacity;String id=ids.get(i);
            var button=addRenderableWidget(new FlatButton(left+(index%columns)*(buttonWidth+gap),start+index/columns*24,buttonWidth,labels.get(i),()->action(id,"")));
            if(step==2)button.active=RemoteModules.allowed(id.substring(7));
        }
        if(pages>1) {
            var previous=addRenderableWidget(new FlatButton(x+w-76,y+h-55,26,"‹",()->{page--;rebuildWidgets();}));
            var after=addRenderableWidget(new FlatButton(x+w-44,y+h-55,26,"›",()->{page++;rebuildWidgets();}));
            previous.active=page>0;after.active=page<pages-1;
        }
        if(step==2){
            int bw=Math.min(75,(usable-90)/2);
            addRenderableWidget(new FlatButton(left,y+h-55,bw,"Essentiel",()->preset(SetupPresets.ESSENTIAL)));
            addRenderableWidget(new FlatButton(left+bw+gap,y+h-55,bw,"Confort",()->preset(SetupPresets.COMFORT)));
        }
        int bottom=y+h-27;
        addRenderableWidget(new FlatButton(left,bottom,66,step==0?"Plus tard":"Précédent",this::back));
        if(step==0&&FirstLaunch.pending()){
            int bw=Math.min(121,usable-151);
            addRenderableWidget(new FlatButton(x+w-ClientSkin.PAD-bw-77,bottom,bw,"Démarrage rapide",this::apply));
        }
        addRenderableWidget(new FlatButton(x+w-ClientSkin.PAD-73,bottom,73,step==2?"Terminer":"Continuer",this::next));
        WebUi.attach(this,this::webModel,this::action);
    }

    private JsonObject webModel(){
        var model=WebUi.page("setup",getTitle().getString(),HELP[step]);
        model.addProperty("step",step);model.addProperty("previewTheme",draft.themeName());
        var nav=new JsonArray();
        for(int i=0;i<STEPS.length;i++)nav.add(WebUi.object("id","step:"+i,"label",(i+1)+" · "+STEPS[i],"selected",step==i));
        model.add("navigation",nav);
        var cards=new JsonArray();
        if(step==0)for(var theme:UiOptions.Theme.values()){
            var palette=new UiOptions();palette.theme=theme;
            cards.add(WebUi.object("id","theme:"+theme.ordinal(),"label",palette.themeName(),"selected",draft.theme==theme,
                    "ink","#"+ClientSkin.hex(palette.text()),"accent",palette.defaultAccent()));
        } else if(step==1)for(int i=0;i<3;i++){
            cards.add(WebUi.object("id","hud:"+i,"label",SetupPresets.HUD_NAMES[i],"selected",hud==i,"mode",List.of("STANDARD","COMPACT","LIST").get(i)));
        } else for(String id:ModuleCatalog.ORDER){
            if(id.equals("oresweep"))continue;
            cards.add(WebUi.object("id","module:"+id,"label",ModuleCatalog.name(id),"selected",selected.contains(id),"disabled",!RemoteModules.allowed(id)));
        }
        model.add("cards",cards);
        var footer=new JsonArray();
        footer.add(WebUi.object("id","back","label",step==0?"Plus tard":"Précédent"));
        if(step==0&&FirstLaunch.pending())footer.add(WebUi.object("id","quick","label","Démarrage rapide"));
        if(step==2){
            footer.add(WebUi.object("id","essential","label","Essentiel"));
            footer.add(WebUi.object("id","comfort","label","Confort"));
        }
        footer.add(WebUi.object("id","next","label",step==2?"Terminer":"Continuer"));
        model.add("footer",footer);
        return model;
    }
    private void action(String id,String unused){
        if(id.startsWith("module:")){String key=id.substring(7);if(ModuleCatalog.ORDER.contains(key))module(key);return;}
        if(id.startsWith("theme:")){int i=Integer.parseInt(id.substring(6));if(i>=0&&i<UiOptions.Theme.values().length)theme(i);return;}
        if(id.startsWith("hud:")){int i=Integer.parseInt(id.substring(4));if(i>=0&&i<3)chooseHud(i);return;}
        if(id.startsWith("step:")){navigate(Integer.parseInt(id.substring(5)));return;}
        switch(id){
            case "back" -> back();
            case "next" -> next();
            case "quick" -> {if(step==0&&FirstLaunch.pending())apply();}
            case "essential" -> preset(SetupPresets.ESSENTIAL);
            case "comfort" -> preset(SetupPresets.COMFORT);
        }
    }
    private void apply(){
        if(FirstLaunch.pending()||hudChanged)SetupPresets.hud(HudLayout.settings,hud);
        for(String id:ModuleCatalog.ORDER)if(!id.equals("auto")&&!id.equals("autotnt")&&!id.equals("oresweep")&&RemoteModules.allowed(id)&&ModuleControls.enabled(id)!=selected.contains(id))ModuleControls.toggle(id);
        ModuleSettings.data.autoMiningEnabled=!FirstLaunch.pending()&&selected.contains("auto")&&RemoteModules.allowed("auto");
        if(!ModuleSettings.data.autoMiningEnabled)AutoMining.stop();
        ModuleSettings.save();
        HudLayout.save();InterfaceTheme.save();FirstLaunch.finish();finished=true;minecraft.gui.setScreen(parent);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        int left=x+ClientSkin.PAD, usable=w-2*ClientSkin.PAD;
        UiTheme.screen(g,x,y,w,h);
        FrontTheme.logo(g,left,y+7,18);
        UiTheme.label(g,ClientBrand.name(),left+24,y+10,usable-110,1.05f,UiTheme.TEXT,true);
        UiTheme.label(g,"Premiers pas",x+w-79,y+12,68,.75f,UiTheme.MUTED,false);
        UiTheme.rule(g,left,y+29,usable);
        int tabWidth=(usable-8)/3;
        UiTheme.rounded(g,left+step*(tabWidth+4),y+55,tabWidth,2,UiTheme.ACCENT);
        UiTheme.label(g,TITLES[step],left,y+61,usable,1f,UiTheme.TEXT,true);
        UiTheme.label(g,HELP[step],left,y+75,usable,.68f,UiTheme.MUTED,false);
        if(step==1 && h>=208){
            int py=y+121,pw=Math.min(172,usable);
            UiTheme.panel(g,left,py,pw,Math.min(60,h-169));
            UiTheme.label(g,"Objectifs",left+5,py+5,pw/2,.67f,UiTheme.MUTED,false);
            UiTheme.label(g,"Session",left+pw/2,py+5,pw/2-5,.67f,UiTheme.MUTED,false);
            if(hud!=2)UiTheme.rounded(g,left+5,py+17,hud==1?18:32,2,UiTheme.ACCENT);
        }
        UiTheme.rule(g,left,y+h-31,usable);
        super.extractRenderState(g,mx,my,delta);
    }
    @Override public void removed(){if(!finished){ModuleSettings.data.interfaceUi=original;InterfaceTheme.apply();}}
    @Override public void onClose(){if(!finished){ModuleSettings.data.interfaceUi=original;InterfaceTheme.apply();FirstLaunch.finish();}minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
