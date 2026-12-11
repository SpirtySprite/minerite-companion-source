package kiru.swing.clicker;

import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import kiru.swing.front.FrontTheme;
import kiru.swing.stats.StatsScreen;
import kiru.swing.web.WebUi;

public final class ClickerScreen extends Screen {
    private static final List<String> TABS=List.of("mine","crew","forge","research","expeditions","collection","packs","prestige","camp");
    private static final String[] LABELS={"Mine","Équipe","Forge","Recherche","Expéditions","Collection","Paquets","Prestige","Camp"};
    private final Screen parent;
    private String tab="mine";
    private int page;
    private boolean spaceDown;
    private String confirmation="",confirmationValue="confirm";
    private final java.util.Map<String,StatsScreen.FlatButton> resetControls=new java.util.HashMap<>();
    public ClickerScreen(Screen parent){super(Component.literal("Mine de poche"));this.parent=parent;}
    public com.google.gson.JsonObject model(){return ClickerModel.create(tab);}
    public void action(String id,String value){
        if(!id.startsWith("clicker:"))return;
        String action=id.substring(8);
        if(action.equals("close")){onClose();return;}
        if(action.equals("tab")){if(TABS.contains(value)){tab=value;page=0;confirmation="";if(!WebUi.active(this))rebuildWidgets();}return;}
        ClickerRuntime.action(action,value);
        if(!WebUi.active(this))refreshWidgets();
    }
    @Override protected void init(){
        resetControls.clear();
        ClickerRuntime.game();WebUi.attach(this,this::model,this::action);
        if(WebUi.active(this))return;
        int left=16,w=Math.max(1,width-32),columns=Math.min(7,Math.max(1,w/70)),tabWidth=w/columns;
        for(int i=0;i<TABS.size();i++){
            String choice=TABS.get(i);
            addRenderableWidget(new StatsScreen.FlatButton(left+i%columns*tabWidth,65+i/columns*25,Math.max(1,tabWidth-3),LABELS[i],()->action("clicker:tab",choice)));
        }
        int top=bodyTop(),rowWidth=Math.min(440,w);
        if(!ClickerRuntime.enabled())addRenderableWidget(new StatsScreen.FlatButton(left,top,Math.min(220,w),"Activer la mine de poche",()->action("clicker:enable","")));
        else if(tab.equals("mine")){
            addRenderableWidget(new StatsScreen.FlatButton(left,top,Math.min(220,w),"Donner un coup de pioche",()->action("clicker:mine","")));
            addRenderableWidget(new StatsScreen.FlatButton(left,top+27,Math.min(220,w),"Surcharge ×3",()->action("clicker:ability","overdrive")));
            addRenderableWidget(new StatsScreen.FlatButton(left,top+54,Math.min(220,w),"Rayon de forge",()->action("clicker:ability","laser")));
        }else if(!confirmation.isEmpty()){
            String reset=confirmation,value=confirmationValue;
            var confirm=addRenderableWidget(new StatsScreen.FlatButton(left,top+40,Math.min(330,w),"Confirmer ce nouveau départ",()->{confirmation="";action("clicker:"+reset,value);}));
            confirm.active=ClickerRuntime.enabled();
        }else if(tab.equals("prestige")){
            resetButton("prestige","Préparer le prestige",left,top,Math.min(330,w));
            resetButton("legacy","Préparer l’héritage",left,top+27,Math.min(330,w));
            resetButton("camp:rebirth","Préparer la renaissance",left,top+54,Math.min(330,w));
            resetButton("camp:singularity","Préparer la singularité",left,top+81,Math.min(330,w));
        }else{
            var rows=model().getAsJsonArray(switch(tab){case "crew"->"machines";case "forge"->"upgrades";case "research"->"research";case "expeditions"->"zones";case "packs"->"packs";case "camp"->"campActions";default->"achievements";});
            int count=Math.max(1,(height-42-top)/27);
            page=Math.min(page,Math.max(0,(rows.size()-1)/count));
            int start=page*count;
            for(int i=start;i<Math.min(rows.size(),start+count);i++){
                var row=rows.get(i).getAsJsonObject();
                String id=row.get("id").getAsString(),name=row.get("name").getAsString();
                String label=name+(row.has("cost")?" · "+compact(row.get("cost").getAsDouble()):"");
                var choiceButton=addRenderableWidget(new StatsScreen.FlatButton(left,top+(i-start)*27,rowWidth,label,()->{
                    switch(tab){
                        case "crew","forge"->action("clicker:buy",WebUi.object("id",id,"amount",1).toString());
                        case "research"->action("clicker:research",id);
                        case "expeditions"->action("clicker:zone",id);
                        case "collection"->action("clicker:claim",id);
                        case "packs"->action("clicker:pack",id);
                        case "camp"->{if(row.get("confirm").getAsBoolean()){confirmation=row.get("action").getAsString();confirmationValue=id;rebuildWidgets();}else action("clicker:"+row.get("action").getAsString(),id);}
                        default->{}
                    }
                }));
                if(row.has("enabled"))choiceButton.active=row.get("enabled").getAsBoolean();
            }
            if(rows.size()>count){
                var previous=addRenderableWidget(new StatsScreen.FlatButton(width-106,height-33,40,"<",()->{page=Math.max(0,page-1);rebuildWidgets();}));
                previous.active=page>0;
                var next=addRenderableWidget(new StatsScreen.FlatButton(width-60,height-33,40,">",()->{page=Math.min((rows.size()-1)/count,page+1);rebuildWidgets();}));
                next.active=start+count<rows.size();
            }
        }
        addRenderableWidget(new StatsScreen.FlatButton(16,height-33,Math.min(85,w),confirmation.isEmpty()?"Retour":"Annuler",()->{if(confirmation.isEmpty())onClose();else{confirmation="";rebuildWidgets();}}));
    }
    private void resetButton(String action,String label,int x,int y,int w){
        var button=addRenderableWidget(new StatsScreen.FlatButton(x,y,w,label,()->{confirmation=action;confirmationValue="confirm";rebuildWidgets();}));
        resetControls.put(action,button);
        button.active=resetReady(action);
    }
    private boolean resetReady(String action){
        return switch(action){case "prestige"->ClickerRuntime.game().prestigeReward()>0&&ClickerRuntime.game().state().adventure.challenge.isEmpty();case "camp:rebirth"->ClickerAdventure.rebirthReady(ClickerRuntime.game().state());case "camp:singularity"->ClickerAdventure.singularityReady(ClickerRuntime.game().state());default->ClickerLegacy.ready(ClickerRuntime.game().state());};
    }
    private void refreshWidgets(){
        int focus=children().indexOf(getFocused());
        rebuildWidgets();
        if(focus>=0&&focus<children().size())setFocused(children().get(focus));
    }
    private int bodyTop(){
        int columns=Math.min(7,Math.max(1,Math.max(1,width-32)/70));
        return 75+(TABS.size()+columns-1)/columns*25;
    }
    @Override public void tick(){
        if(!kiru.swing.modules.RemoteModules.allowed("clicker")){onClose();return;}
        if(!WebUi.active(this))resetControls.forEach((action,button)->button.active=ClickerRuntime.enabled()&&resetReady(action));
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){FrontTheme.background(g,minecraft.level!=null);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        FrontTheme.text(g,"Mine de poche",16,15,1.3f,kiru.swing.hud.UiTheme.TEXT,true);
        var s=ClickerRuntime.game().state();
        String common="Crédits "+compact(s.coins)+"   Gemmes "+compact(s.gems);
        String rare="Essence "+compact(s.essence)+"   Étoiles "+compact(s.stars);
        if(width>=480)FrontTheme.text(g,common+"   "+rare,16,42,.8f,kiru.swing.hud.UiTheme.MUTED,false);
        else{
            FrontTheme.text(g,common,16,39,.7f,kiru.swing.hud.UiTheme.MUTED,false);
            FrontTheme.text(g,rare,16,51,.7f,kiru.swing.hud.UiTheme.MUTED,false);
        }
        int top=bodyTop();
        if(tab.equals("mine")&&(width>=480||height>=top+136)){
            int detailX=width>=480?255:16,detailY=width>=480?top+6:top+91;
            FrontTheme.text(g,ClickerCatalog.zone(s.zone).name(),detailX,detailY,1,kiru.swing.hud.UiTheme.TEXT,true);
            FrontTheme.text(g,"Roche : "+compact(s.nodeHealth)+" / "+compact(ClickerRuntime.game().nodeMaxHealth()),detailX,detailY+23,.8f,kiru.swing.hud.UiTheme.MUTED,false);
        }else if(!confirmation.isEmpty()){
            boolean legacy=confirmation.equals("legacy");
            boolean camp=confirmation.startsWith("camp:");
            FrontTheme.text(g,camp?"Cette action recommence l’expédition.":legacy?"La progression et les monnaies seront réinitialisées.":"Crédits, équipe et zones seront réinitialisés.",16,top,.7f,kiru.swing.hud.UiTheme.TEXT,false);
            FrontTheme.text(g,camp?"Collection, artefacts et statistiques conservés.":legacy?"Collection et arbre d’héritage conservés.":"Recherche et monnaies rares conservées.",16,top+14,.7f,kiru.swing.hud.UiTheme.MUTED,false);
            if(confirmation.equals("camp:singularity"))FrontTheme.text(g,"L’arbre de renaissance sera aussi réinitialisé.",16,top+28,.7f,kiru.swing.hud.UiTheme.MUTED,false);
        }
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){
        if(!WebUi.active(this)){
            if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE&&!confirmation.isEmpty()){
                confirmation="";
                rebuildWidgets();
                return true;
            }
            if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_SPACE&&tab.equals("mine")&&getFocused()==null){
                if(!spaceDown){spaceDown=true;action("clicker:mine","");}
                return true;
            }
        }
        return super.keyPressed(event);
    }
    @Override public boolean keyReleased(net.minecraft.client.input.KeyEvent event){
        if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_SPACE)spaceDown=false;
        return super.keyReleased(event);
    }

    @Override public void onClose(){ClickerRuntime.save();minecraft.gui.setScreen(parent);}
    @Override public void removed(){ClickerRuntime.save();super.removed();}
    @Override public boolean isPauseScreen(){return false;}
    private static String compact(double n){if(n<1000)return String.format(java.util.Locale.FRANCE,"%.0f",n);int power=Math.min(12,(int)(Math.log10(n)/3));String[] unit={"","k","M","Md","T","Qa","Qi","Sx","Sp","Oc","No","Dc","Ud"};return String.format(java.util.Locale.FRANCE,"%.1f%s",n/Math.pow(1000,power),unit[power]);}
}
