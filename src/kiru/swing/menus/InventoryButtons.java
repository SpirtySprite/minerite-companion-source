package kiru.swing.menus;

import java.util.*;
import kiru.swing.hud.UiTheme;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.ui.SurfacePainter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import com.mojang.serialization.JsonOps;
import com.google.gson.JsonParser;
import static kiru.swing.menus.InventoryButtonGeometry.Box;


public final class InventoryButtons {
    public record Hit(InventoryButtonSettings.Shortcut button,Box box){}
    private final Screen owner;
    private final List<Hit> hits=new ArrayList<>();
    private List<Hit> cached=List.of();private List<Box> cachedBlocked=List.of();
    private static int revision;private int cachedRevision=-1,cachedWidth,cachedHeight,cachedLeft,cachedTop;
    private Box edit;
    public InventoryButtons(Screen owner){this.owner=owner;}
    public static InventoryButtonSettings settings(){return ModuleSettings.data.inventoryButtons;}
    public static void save(){settings().sanitize();revision++;ModuleSettings.save();}
    public static List<Hit> layout(int width,int height,int left,int top,List<Box> forbidden){
        var blocked=new ArrayList<>(forbidden);var result=new ArrayList<Hit>();
        for(var button:settings().profile().buttons){if(!button.enabled)continue;var box=InventoryButtonGeometry.place(width,height,left,top,button,blocked);if(box!=null){result.add(new Hit(button,box));blocked.add(box);}}
        return result;
    }
    boolean dockable(){
        if(!settings().enabled)return false;
        int i=0;
        for(var button:settings().profile().buttons){
            if(button.x!=-42||button.y!=28*i++||button.size!=24)return false;
        }
        return i>0&&i<=6&&settings().profile().buttons.stream().anyMatch(b->b.enabled);
    }
    void dock(GuiGraphicsExtractor g,int x,int y,int w,int mx,int my,boolean visible){
        hits.clear();edit=null;
        if(!visible)return;
        var ui=kiru.swing.ui.UiOptions.current;
        kiru.swing.ui.RpgSurfaces.clientLabel(g,Component.literal("RACCOURCIS"),x+9,y+10,w-15,1.04f,ui.text());
        int top=y+27;
        for(var button:settings().profile().buttons){
            if(!button.enabled)continue;
            var box=new Box(x+6,top,w-8,25);
            boolean hover=box.contains(mx,my);
            hits.add(new Hit(button,box));
            kiru.swing.ui.RpgSurfaces.card(g,box.x(),top,box.w(),25,hover,false,ui.accentColor());
            paint(g,button,new Box(x+8,top+2,21,21),hover,false);
            kiru.swing.ui.RpgSurfaces.clientLabel(g,Component.literal(button.label),x+34,top+8,w-40,1,ui.text());
            if(hover&&!button.command.isEmpty())g.setTooltipForNextFrame(Minecraft.getInstance().font,Component.literal("/"+button.command),mx,my);
            top+=28;
        }
    }
    public void draw(GuiGraphicsExtractor g,int mx,int my,int left,int top,Box inventory,Box recipes,boolean modal){
        hits.clear();edit=null;if(!settings().enabled||modal)return;
        var blocked=new ArrayList<Box>();blocked.add(inventory);if(recipes!=null)blocked.add(recipes);
        var editor=new InventoryButtonSettings.Shortcut();editor.x=-42;editor.y=-28;editor.size=22;
        edit=InventoryButtonGeometry.place(g.guiWidth(),g.guiHeight(),left,top,editor,blocked);
        if(edit!=null){blocked.add(edit);UiTheme.button(g,edit.x(),edit.y(),22,22,edit.contains(mx,my)?1:0,true);UiTheme.icon(g,"settings",edit.x()+5,edit.y()+5,12,UiTheme.TEXT);if(edit.contains(mx,my))g.setTooltipForNextFrame(Minecraft.getInstance().font,Component.literal("Personnaliser les boutons"),mx,my);}
        if(cachedRevision!=revision||cachedWidth!=g.guiWidth()||cachedHeight!=g.guiHeight()||cachedLeft!=left||cachedTop!=top||!cachedBlocked.equals(blocked)){
            cached=layout(g.guiWidth(),g.guiHeight(),left,top,blocked);cachedBlocked=List.copyOf(blocked);cachedWidth=g.guiWidth();cachedHeight=g.guiHeight();cachedLeft=left;cachedTop=top;cachedRevision=revision;
        }
        hits.addAll(cached);
        for(var hit:hits){boolean over=hit.box.contains(mx,my);paint(g,hit.button,hit.box,over,false);if(over)g.setTooltipForNextFrame(Minecraft.getInstance().font,List.of(Component.literal(hit.button.label).getVisualOrderText(),Component.literal(hit.button.command.isEmpty()?"Commande non définie":"/"+hit.button.command).withStyle(net.minecraft.ChatFormatting.GRAY).getVisualOrderText()),mx,my);}
    }
    public boolean contains(double x,double y){return edit!=null&&edit.contains(x,y)||hits.stream().anyMatch(h->h.box.contains(x,y));}
    public boolean click(MouseButtonEvent event,boolean carrying){
        if(!kiru.swing.modules.RemoteModules.allowed("inventoryStyle"))return false;
        if(!contains(event.x(),event.y()))return false;

        if(event.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||carrying)return true;
        var mc=Minecraft.getInstance();
        if(edit!=null&&edit.contains(event.x(),event.y())){mc.gui.setScreen(new InventoryButtonEditorScreen(owner));return true;}
        var selected=hits.stream().filter(h->h.box.contains(event.x(),event.y())).findFirst();
        if(selected.isPresent()&&mc.getConnection()!=null){String command=selected.get().button.clickCommand(kiru.swing.compat.NativeInput.containerButton(event.button()),carrying,false);if(!command.isEmpty()){mc.gui.setScreen(null);mc.getConnection().sendCommand(command);}}
        return true;
    }
    public static void capture(InventoryButtonSettings.Shortcut button,ItemStack stack){
        button.icon=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();var model=stack.get(DataComponents.ITEM_MODEL);button.model=model==null?"":model.toString();
        var data=stack.get(DataComponents.CUSTOM_MODEL_DATA);button.modelData=data==null?"":CustomModelData.CODEC.encodeStart(JsonOps.INSTANCE,data).result().map(Object::toString).orElse("");
    }
    public static ItemStack icon(InventoryButtonSettings.Shortcut button){
        if(Minecraft.getInstance().level==null||button.icon.startsWith("ui:"))return ItemStack.EMPTY;
        var id=Identifier.tryParse(button.icon);if(id==null||!BuiltInRegistries.ITEM.containsKey(id))return ItemStack.EMPTY;
        var stack=BuiltInRegistries.ITEM.getValue(id).getDefaultInstance();
        if(!button.model.isEmpty()){var model=Identifier.tryParse(button.model);if(model!=null)stack.set(DataComponents.ITEM_MODEL,model);}
        if(!button.modelData.isEmpty())try{CustomModelData.CODEC.parse(JsonOps.INSTANCE,JsonParser.parseString(button.modelData)).result().ifPresent(data->stack.set(DataComponents.CUSTOM_MODEL_DATA,data));}catch(RuntimeException ignored){}
        return stack;
    }
    public static void paint(GuiGraphicsExtractor g,InventoryButtonSettings.Shortcut button,Box box,boolean hover,boolean selected){
        var palette=kiru.swing.ui.UiOptions.current;if(button.theme!=null){palette=new kiru.swing.ui.UiOptions();palette.theme=button.theme;palette.accent=palette.defaultAccent();}
        int accent=button.accent.isBlank()?palette.accentColor():0xFF000000|Integer.parseInt(button.accent,16);
        SurfacePainter.draw(g,box.x(),box.y(),box.w(),box.h(),button.style,accent,hover?1:0,selected,1,palette);
        if(!button.accent.isBlank()&&(button.style==kiru.swing.ui.SurfaceStyle.SOLID||button.style==kiru.swing.ui.SurfaceStyle.GLASS))UiTheme.rounded(g,box.x()+1,box.y()+1,box.w()-2,box.h()-2,UiTheme.alpha(accent,button.style==kiru.swing.ui.SurfaceStyle.GLASS?.1f:.18f));
        var stack=icon(button);int size=Math.min(24,box.w()-6),x=box.x()+(box.w()-size)/2,y=box.y()+(box.h()-size)/2;
        if(!stack.isEmpty()){g.pose().pushMatrix();try{g.pose().translate(x,y);g.pose().scale(size/16f,size/16f);g.item(stack,0,0);}finally{g.pose().popMatrix();}}
        else {String symbol=button.icon.startsWith("ui:")?button.icon.substring(3):"hud";if(!List.of("pickaxe","hud","settings","chat","brush","wheel","check").contains(symbol))symbol="hud";UiTheme.icon(g,symbol,x,y,size,palette.text());}
        if(selected)g.outline(box.x()-2,box.y()-2,box.w()+4,box.h()+4,accent);
    }
}
