package kiru.swing.menus;

import java.util.*;
import kiru.swing.hud.UiTheme;
import kiru.swing.modules.ModuleCatalog;
import kiru.swing.stats.StatsScreen.FlatButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import static kiru.swing.menus.InventoryButtonGeometry.Box;

public final class InventoryIconPickerScreen extends Screen {
    private record Choice(String id,String name,ItemStack stack){}
    private final Screen parent;private final InventoryButtonSettings.Shortcut button;
    private final List<Choice> choices=new ArrayList<>();private List<Choice> filtered=List.of();private EditBox search;private String query="";private int page,cols,rows,x,y,w,h;private final List<Choice> visible=new ArrayList<>();
    public InventoryIconPickerScreen(Screen parent,InventoryButtonSettings.Shortcut button){super(Component.literal("Choisir une icône"));this.parent=parent;this.button=button;}
    @Override protected void init(){
        w=Math.min(620,width-24);h=Math.min(420,height-24);x=(width-w)/2;y=(height-h)/2;cols=Math.max(1,(w-24)/40);rows=Math.max(1,(h-108)/40);
        choices.clear();
        for(String icon:List.of("pickaxe","hud","settings","chat","brush","wheel","check"))choices.add(new Choice("ui:"+icon,"Pictogramme · "+icon,ItemStack.EMPTY));
        if(minecraft.player!=null)for(int i=0;i<minecraft.player.getInventory().getContainerSize();i++){var stack=minecraft.player.getInventory().getItem(i);if(!stack.isEmpty())choices.add(new Choice(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),stack.getHoverName().getString()+" · inventaire",stack.copyWithCount(1)));}
        for(var id:BuiltInRegistries.ITEM.keySet()){if(id.getPath().equals("air"))continue;var stack=minecraft.level==null?ItemStack.EMPTY:BuiltInRegistries.ITEM.getValue(id).getDefaultInstance();String name=stack.isEmpty()?id.toString():kiru.swing.i18n.FrenchItemNames.localize(stack.getHoverName()).getString();choices.add(new Choice(id.toString(),name,stack));}
        search=addRenderableWidget(new EditBox(font,x+12,y+33,w-24,20,Component.literal("Rechercher une icône")));search.setMaxLength(80);search.setHint(Component.literal("Nom ou identifiant…"));search.setValue(query);search.setResponder(value->{query=value;page=0;filter();});
        addRenderableWidget(new FlatButton(x+12,y+h-29,64,"Retour",this::onClose));
        addRenderableWidget(new FlatButton(x+w-76,y+h-29,28,"<",()->{page=Math.max(0,page-1);rebuildGrid();}));
        addRenderableWidget(new FlatButton(x+w-44,y+h-29,28,">",()->{page=Math.min((filtered.size()-1)/(cols*rows),page+1);rebuildGrid();}));
        filter();
    kiru.swing.web.WebUi.attachPainted(this,this::webModel,this::webAction,(g,id,a,b,size)->{int at=Integer.parseInt(id);if(at<0||at>=choices.size())return;var c=choices.get(at);if(c.id.startsWith("ui:"))UiTheme.icon(g,c.id.substring(3),a,b,size,UiTheme.TEXT);else if(!c.stack.isEmpty()){g.pose().pushMatrix();try{g.pose().translate(a,b);g.pose().scale(size/16f,size/16f);g.item(c.stack,0,0);}finally{g.pose().popMatrix();}}});}
    private void filter(){filtered=choices.stream().filter(c->ModuleCatalog.matches(query,c.name,c.id)).toList();rebuildGrid();}
    private void rebuildGrid(){page=Math.clamp(page,0,Math.max(0,(filtered.size()-1)/(cols*rows)));visible.clear();visible.addAll(filtered.subList(Math.min(filtered.size(),page*cols*rows),Math.min(filtered.size(),(page+1)*cols*rows)));}
    private Box box(int i){return new Box(x+12+i%cols*40,y+66+i/cols*40,34,34);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        UiTheme.screen(g,x,y,w,h);UiTheme.label(g,"Choisir une icône",x+12,y+12,w-24,1.1f,UiTheme.TEXT,true);
        for(int i=0;i<visible.size();i++){var choice=visible.get(i);var box=box(i);var preview=button.copy();preview.icon=choice.id;preview.model="";preview.modelData="";if(!choice.stack.isEmpty())InventoryButtons.capture(preview,choice.stack);InventoryButtons.paint(g,preview,box,box.contains(mx,my),false);if(box.contains(mx,my))g.setTooltipForNextFrame(font,Component.literal(choice.name),mx,my);}
        if(filtered.isEmpty())UiTheme.label(g,"Aucune icône trouvée",x+12,y+70,w-24,.9f,UiTheme.MUTED,false);
        UiTheme.label(g,(page+1)+" / "+Math.max(1,(filtered.size()+cols*rows-1)/(cols*rows)),x+90,y+h-22,w-180,.85f,UiTheme.MUTED,false);
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){
        if(event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)for(int i=0;i<visible.size();i++)if(box(i).contains(event.x(),event.y())){var c=visible.get(i);button.icon=c.id;button.model="";button.modelData="";if(!c.stack.isEmpty())InventoryButtons.capture(button,c.stack);InventoryButtons.save();onClose();return true;}
        return super.mouseClicked(event,twice);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(dy==0)return false;page+=dy>0?-1:1;rebuildGrid();return true;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}

    private int webPage;
    private com.google.gson.JsonObject webModel(){var m=kiru.swing.web.WebCollection.page("Choisir une icône","Objets du pack serveur, blocs et pictogrammes.",query);m.addProperty("grid",true);var list=choices.stream().filter(c->ModuleCatalog.matches(query,c.name,c.id)).toList();webPage=Math.clamp(webPage,0,Math.max(0,(list.size()-1)/72));for(var c:list.subList(Math.min(list.size(),webPage*72),Math.min(list.size(),(webPage+1)*72)))m.getAsJsonArray("entries").add(kiru.swing.web.WebCollection.entry("choose:"+choices.indexOf(c),c.name,c.id,"",Integer.toString(choices.indexOf(c)),false));m.addProperty("status",(webPage+1)+" / "+Math.max(1,(list.size()+71)/72));kiru.swing.web.WebCollection.footer(m,"back","Retour");kiru.swing.web.WebCollection.footer(m,"previous","‹");kiru.swing.web.WebCollection.footer(m,"next","›");return m;}
    private void webAction(String id,String value){if(id.equals("back"))onClose();else if(id.equals("search")){query=value;webPage=0;}else if(id.equals("previous"))webPage=Math.max(0,webPage-1);else if(id.equals("next"))webPage++;else if(id.startsWith("choose:")){int at=Integer.parseInt(id.substring(7));if(at<0||at>=choices.size())return;var c=choices.get(at);button.icon=c.id;button.model="";button.modelData="";if(!c.stack.isEmpty())InventoryButtons.capture(button,c.stack);InventoryButtons.save();onClose();}}

}
