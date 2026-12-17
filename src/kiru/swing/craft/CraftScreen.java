package kiru.swing.craft;
import kiru.swing.hud.*;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class CraftScreen extends Screen {
    private final kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();private int x,y,w,h,rows,page;private String selected,quantity="1",message="Uses inventory plus last-seen storage";private EditBox amount;private StatsScreen.FlatButton pinButton;
    public CraftScreen(){super(kiru.swing.i18n.FrenchUI.component("Crafting calculator"));selected=CraftingTracker.profile().pinned.isEmpty()?"legendaire_ingot":CraftingTracker.profile().pinned;quantity=Long.toString(CraftingTracker.profile().target);}
    private Screen parent;
    public CraftScreen(Screen parent){this();this.parent=parent;}
    public CraftScreen(String recipe,Screen parent){this();if(CraftRecipes.ITEMS.containsKey(recipe)&&!CraftRecipes.ITEMS.get(recipe).recipe().isEmpty()){selected=recipe;quantity="1";}this.parent=parent;}
    @Override protected void init(){w=Math.min(760,width-20);h=Math.min(460,height-20);x=(width-w)/2;y=(height-h)/2;rows=Math.max(1,(h-190)/27);
        var crafts=CraftRecipes.crafts();int cell=(w-28)/crafts.size();for(int i=0;i<crafts.size();i++){var item=crafts.get(i);addRenderableWidget(new RecipeButton(x+14+i*cell,y+48,cell-4,item));}
        amount=addRenderableWidget(new EditBox(font,x+60,y+100,66,22,kiru.swing.i18n.FrenchUI.component("Target quantity")));amount.setMaxLength(7);amount.setValue(quantity);amount.setResponder(v->{quantity=v;page=0;updatePinLabel();});
        pinButton=addRenderableWidget(new StatsScreen.FlatButton(x+w-150,y+100,64,matchesPin()?"Unpin":"Pin target",()->{long n=quantity();if(n>0){if(matchesPin()){CraftingTracker.unpin();message="Target unpinned";}else{CraftingTracker.pin(selected,n);HudLayout.settings.craft.visible=true;HudLayout.save();message="Pinned / close the menu to see your target";}updatePinLabel();}}));
        button("Prestige",x+w-91,y+9,77,()->minecraft.gui.setScreen(new PrestigeScreen(this)));
        button("Storage",x+w-78,y+100,64,()->minecraft.gui.setScreen(new StorageScreen(this)));
        button("Module hub",x+14,y+h-29,88,this::onClose);button("Extra owned",x+108,y+h-29,84,()->minecraft.gui.setScreen(new ExtraOwnedScreen(this)));
        button("<",x+w-68,y+h-29,22,()->{listScroll.pageButton();page=Math.max(0,page-1);});button(">",x+w-38,y+h-29,22,()->{listScroll.pageButton();if((page+1)*rows<plan().rows().size())page++;});
        kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction,id->CraftingTracker.icon(id));
    }
    private com.google.gson.JsonObject webModel(){
        var model=kiru.swing.web.WebUi.page("calculator","Calculateur de fabrication",message);model.addProperty("quantity",quantity);var nav=new com.google.gson.JsonArray();for(var craft:CraftRecipes.crafts())nav.add(kiru.swing.web.WebUi.object("id","recipe:"+craft.id(),"label",CraftingTracker.title(craft.id()).getString(),"selected",selected.equals(craft.id())));model.add("navigation",nav);var rows=new com.google.gson.JsonArray();for(var row:plan().rows())rows.add(kiru.swing.web.WebUi.object("id",row.id(),"icon",row.id(),"label",CraftingTracker.title(row.id()).getString(),"help",row.depth()==0?"Résultat souhaité":row.missing()==0?"Disponible":row.raw()?"À collecter : "+row.missing():"À fabriquer : "+row.missing(),"owned",row.owned(),"required",row.required(),"ready",row.missing()==0));model.add("materials",rows);var footer=new com.google.gson.JsonArray();for(String[] pair:new String[][]{{"prestigePlan","Prochain prestige"},{"pin",matchesPin()?"Désépingler":"Épingler l’objectif"},{"storage","Stockages"},{"extra","Ajout manuel"},{"back","Retour"}})footer.add(kiru.swing.web.WebUi.object("id",pair[0],"label",pair[1]));model.add("footer",footer);return model;
    }
    private void webAction(String id,String value){if(id.startsWith("recipe:")){String next=id.substring(7);if(CraftRecipes.crafts().stream().anyMatch(c->c.id().equals(next)))selected=next;return;}switch(id){case "prestigePlan"->minecraft.gui.setScreen(new PrestigeScreen(this));case "quantity"->quantity=value.substring(0,Math.min(7,value.length())).replaceAll("[^0-9]","");case "pin"->{long n=quantity();if(n>0){if(matchesPin())CraftingTracker.unpin();else{CraftingTracker.pin(selected,n);HudLayout.settings.craft.visible=true;HudLayout.save();}}}case "storage"->minecraft.gui.setScreen(new StorageScreen(this));case "extra"->minecraft.gui.setScreen(new ExtraOwnedScreen(this));case "back"->onClose();default->{}}}
    private void button(String s,int a,int b,int width,Runnable run){addRenderableWidget(new StatsScreen.FlatButton(a,b,width,s,run));}
    private boolean matchesPin(){try{return selected.equals(CraftingTracker.profile().pinned)&&Long.parseLong(quantity)==CraftingTracker.profile().target;}catch(Exception e){return false;}}
    private void updatePinLabel(){if(pinButton!=null)pinButton.setMessage(kiru.swing.i18n.FrenchUI.component(matchesPin()?"Unpin":"Pin target"));}
    private long quantity(){try{long n=Long.parseLong(quantity);if(n<1||n>1_000_000)throw new NumberFormatException();return n;}catch(Exception e){message="Target must be 1 to 1,000,000";return -1;}}
    private CraftPlanner.Plan plan(){long n;try{n=Long.parseLong(quantity);}catch(Exception e){n=1;}return CraftPlanner.plan(selected,Math.clamp(n,1,1_000_000),CraftingTracker.owned);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        UiTheme.screen(g,x,y,w,h);kiru.swing.i18n.FrenchUI.menu(g,font,"Crafting calculator",x+16,y+17,UiTheme.TEXT,false);UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,message,(int)((w-32)/.8)),x+16,y+33,.8f,UiTheme.MUTED);kiru.swing.i18n.FrenchUI.menu(g,font,"Target",x+16,y+107,UiTheme.MUTED,false);
        var plan=plan();var list=plan.rows();page=Math.min(page,Math.max(0,(list.size()-1)/rows));
        int offset=listScroll.prepare(page,list.size(),1,27,rows*27-2);g.enableScissor(x+14,y+132,x+w-14,y+132+rows*27-2);
        for(int i=Math.max(0,offset/27);i<Math.min(list.size(),offset/27+rows+2);i++){
            var r=list.get(i);int ry=y+132+i*27-offset;UiTheme.rounded(g,x+14,ry,w-28,25,kiru.swing.ui.ClientSkin.PANEL);int indent=Math.min(18,r.depth()*3);g.item(CraftingTracker.icon(r.id()),x+20+indent,ry+4);
            String count=r.owned()+" / "+r.required();var title=CraftingTracker.title(r.id());float scale=TitleFit.scale(font.width(title),w-92-indent-font.width(count));g.pose().pushMatrix();g.pose().translate(x+42+indent,ry+4);g.pose().scale(scale,scale);kiru.swing.i18n.FrenchUI.menu(g,font,title,0,0,UiTheme.TEXT,false);g.pose().popMatrix();kiru.swing.i18n.FrenchUI.menu(g,font,count,x+w-24-font.width(count),ry+4,r.missing()==0?UiTheme.ACCENT:UiTheme.MUTED,false);
            UiTheme.menuTitle(g,font,r.depth()==0?"Target output":r.missing()==0?"Owned":r.raw()?"Still needed: "+r.missing():"To craft: "+r.missing(),x+42+indent,ry+16,.65f,UiTheme.MUTED);
            if(mx>=x+14&&mx<x+w-14&&my>=ry&&my<ry+25&&my>=y+132&&my<y+132+rows*27-2)g.setTooltipForNextFrame(title.copy().append(" / Inventaire : "+CraftingTracker.inventory.getOrDefault(r.id(),0L)+" / Stockages : "+CraftingTracker.stored.getOrDefault(r.id(),0L)+" / Ajout manuel : "+CraftingTracker.profile().extra.getOrDefault(r.id(),0L)),mx,my);
        }
        g.disableScissor();listScroll.bar(g,x+w-16,y+132,rows*27-2);
        String state=plan.complete()?"Target already owned":plan.ready()?"Materials ready / craft the intermediates":"Collect the missing materials";UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,state,(int)((w-32)/.8)),x+16,y+h-55,.8f,UiTheme.TEXT);
        String ec=CraftingTracker.profile().storage.containsKey("ender")?"EC: last seen":"EC: run /ec to scan";UiTheme.menuTitle(g,font,ec+(CraftingTracker.unknownShulkers>0?" / "+CraftingTracker.unknownShulkers+" unscanned boxes":""),x+16,y+h-43,.65f,UiTheme.MUTED);
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(mx<x+14||mx>x+w-14||my<y+132||my>=y+132+rows*27-2)return false;page=listScroll.wheel(dy);return true;}
    @Override public void onClose(){minecraft.gui.setScreen(parent==null?new kiru.swing.modules.HubScreen():parent);}
    @Override public boolean isPauseScreen(){return false;}
    private final class RecipeButton extends Button {
        private final CraftRecipes.Item item;
        RecipeButton(int a,int b,int width,CraftRecipes.Item item){super(a,b,width,43,kiru.swing.i18n.FrenchUI.component(item.name()),v->{selected=item.id();page=0;listScroll.reset();updatePinLabel();},DEFAULT_NARRATION);this.item=item;setTooltip(Tooltip.create(kiru.swing.i18n.FrenchUI.component(item.name())));}
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){UiTheme.surface(g,getX(),getY(),getWidth(),getHeight(),selected.equals(item.id()));g.item(CraftingTracker.icon(item.id()),getX()+getWidth()/2-8,getY()+5);String name=item.id().equals("netherite")?"Normal":item.name().split(" ")[0];UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,name,(int)((getWidth()-8)/.75)),getX()+4,getY()+29,.75f,UiTheme.TEXT);}
    }
}
