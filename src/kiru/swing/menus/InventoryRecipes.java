package kiru.swing.menus;

import kiru.swing.ui.ClientSkin;

import java.util.*;
import kiru.swing.craft.*;
import kiru.swing.hud.UiTheme;
import kiru.swing.modules.RarityOutlines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.*;


public final class InventoryRecipes {
    private record Signature(RecipeItemIdentity item,int count,Map<RecipeItemIdentity,Integer> ingredients){}
    private final java.util.Set<Signature> recipeSignatures=new HashSet<>();
    private record Recipe(ItemStack output,Component title,List<ItemStack> ingredients,String station,String key){}
    private static final class Entry {
        final ItemStack item;final Component title;final String text;final List<Recipe> recipes=new ArrayList<>();
        Entry(ItemStack item,Component title,String text){this.item=item.copyWithCount(1);this.title=kiru.swing.i18n.FrenchItemNames.localize(title);this.text=text;}
    }
    private record Hit(int x,int y,Entry item){}
    public final EditBox search;
    private final Minecraft mc=Minecraft.getInstance();
    private final Map<RecipeItemIdentity,Entry> catalogue=new LinkedHashMap<>();
    private final List<Hit> hits=new ArrayList<>();
    private List<Entry> filtered=List.of();
    private int page,recipePage;
    private Entry selectedItem;
    private Recipe selected;
    private String query="";
    private int x,y,w,h,cols,rows,modalX,modalY;
    public InventoryRecipes(int x,int y,int w,int h){
        this.x=x;this.y=y;this.w=w;this.h=h;cols=Math.max(1,w/18);rows=Math.max(1,(h-54)/18);
        search=new EditBox(mc.font,x+5,y+h-19,w-10,16,Component.literal("Rechercher une recette"));
        search.setMaxLength(100);search.setHint(Component.literal("Rechercher\u2026"));search.setBordered(false);
        if(mc.player==null||mc.level==null)return;
        var context=SlotDisplayContext.fromLevel(mc.level);var ids=new HashSet<RecipeDisplayId>();
        for(var collection:mc.player.getRecipeBook().getCollections())for(var entry:collection.getRecipes()){
            if(!ids.add(entry.id()))continue;var outputs=entry.resultItems(context);if(outputs.isEmpty()||outputs.getFirst().isEmpty())continue;
            var display=entry.display();var ingredients=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));String station="";
            if(display instanceof ShapedCraftingRecipeDisplay shaped){
                for(int i=0;i<shaped.ingredients().size();i++){int slot=MenuRules.recipeGridSlot(i,shaped.width(),shaped.height(),true)-1;if(slot>=0&&slot<9)ingredients.set(slot,shaped.ingredients().get(i).resolveForFirstStack(context));}station="Table de fabrication";
            }else if(display instanceof ShapelessCraftingRecipeDisplay shapeless){
                for(int i=0;i<Math.min(9,shapeless.ingredients().size());i++)ingredients.set(i,shapeless.ingredients().get(i).resolveForFirstStack(context));station="Fabrication sans disposition";
            }else if(display instanceof FurnaceRecipeDisplay furnace){ingredients.set(4,furnace.ingredient().resolveForFirstStack(context));ingredients.set(7,furnace.fuel().resolveForFirstStack(context));station="Cuisson";
            }else if(display instanceof StonecutterRecipeDisplay cutter){ingredients.set(4,cutter.input().resolveForFirstStack(context));station="Tailleur de pierre";
            }else if(display instanceof SmithingRecipeDisplay smith){ingredients.set(3,smith.template().resolveForFirstStack(context));ingredients.set(4,smith.base().resolveForFirstStack(context));ingredients.set(5,smith.addition().resolveForFirstStack(context));station="Table de forge";
            }else continue;
            var output=outputs.getFirst();if(!serverRecipe(output,ingredients))continue;addRecipe(new Recipe(output,output.getHoverName(),ingredients,station,searchText(output,output.getHoverName())));
        }
        for(var recipe:CraftRecipes.crafts()){
            var ingredients=new ArrayList<ItemStack>();
            for(var ingredient:recipe.recipe())for(int i=0;i<ingredient.amount()&&ingredients.size()<9;i++)ingredients.add(CraftingTracker.icon(ingredient.id()));
            while(ingredients.size()<9)ingredients.add(ItemStack.EMPTY);
            var output=CraftingTracker.icon(recipe.id());if(output.isEmpty())continue;var title=CraftingTracker.title(recipe.id());

            var existing=catalogue.get(key(output));
            if(existing==null||existing.recipes.isEmpty())addRecipe(new Recipe(output,title,ingredients,"Recette Minerite",searchText(output,title)+" "+recipe.id().replace('_',' ')));
        }
        for(var reference:VanillaRecipeReferences.all()){
            var inputIds=reference.ingredients().stream().flatMap(List::stream).toList();
            if(!BrowserRecipeRules.conversion(reference.output(),inputIds))continue;
            var outputItem=net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(reference.output()));
            var output=outputItem.getDefaultInstance();if(output.isEmpty())continue;output.setCount(reference.count());
            var ingredients=new ArrayList<ItemStack>();boolean complete=true;
            for(var options:reference.ingredients()){
                var stack=resolve(options);if(!options.isEmpty()&&stack.isEmpty()){complete=false;break;}ingredients.add(stack);
            }
            if(complete)addRecipe(new Recipe(output,output.getHoverName(),ingredients,reference.station()+" \u00b7 r\u00e9f\u00e9rence Minecraft",searchText(output,output.getHoverName())));
        }
        filtered=List.copyOf(catalogue.values());
    }
    private boolean serverRecipe(ItemStack output,List<ItemStack> ingredients){
        if(custom(output)||ingredients.stream().anyMatch(this::custom))return true;
        String id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(output.getItem()).toString();
        var inputs=ingredients.stream().filter(stack->!stack.isEmpty()).map(stack->net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()).toList();
        return BrowserRecipeRules.conversion(id,inputs);
    }
    private boolean custom(ItemStack stack){
        if(stack.isEmpty())return false;var model=stack.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
        String name=stack.getHoverName().getString();boolean glyph=stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)||stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA)||stack.has(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA)||RarityOutlines.glyphNames().keySet().stream().anyMatch(name::contains);
        String item=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return BrowserRecipeRules.custom(item,model==null?"":model.toString(),glyph);
    }
    private static RecipeItemIdentity key(ItemStack stack){return RecipeItemIdentity.of(stack);}
    private Entry addItem(ItemStack stack,Component title){
        return catalogue.computeIfAbsent(key(stack),k->new Entry(stack,title,searchText(stack,title)));
    }
    private void addRecipe(Recipe recipe){
        var counts=new LinkedHashMap<RecipeItemIdentity,Integer>();for(var stack:recipe.ingredients)if(!stack.isEmpty())counts.merge(key(stack),stack.getCount(),Integer::sum);
        if(recipeSignatures.add(new Signature(key(recipe.output),recipe.output.getCount(),Map.copyOf(counts))))addItem(recipe.output,recipe.title).recipes.add(recipe);
    }
    private ItemStack resolve(List<String> options){
        for(String option:options){
            if(option.startsWith("#")){
                var tag=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,net.minecraft.resources.Identifier.parse(option.substring(1)));
                var holders=mc.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ITEM).get(tag);
                if(holders.isPresent())for(var holder:holders.get()){var stack=holder.value().getDefaultInstance();if(!stack.isEmpty())return stack;}
            }else{var stack=net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(option)).getDefaultInstance();if(!stack.isEmpty())return stack;}
        }return ItemStack.EMPTY;
    }
    private String searchText(ItemStack stack,Component title){return title.getString()+" "+kiru.swing.i18n.FrenchItemNames.localize(title).getString()+" "+String.join(" ",Screen.getTooltipFromItem(mc,stack).stream().map(Component::getString).toList());}
    public boolean contains(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    public boolean modal(){return selectedItem!=null;}
    public boolean escape(){if(selectedItem!=null){selectedItem=null;selected=null;return true;}if(search.isFocused()){search.setFocused(false);return true;}return false;}
    private void open(Entry item){selectedItem=item;recipePage=0;selected=item.recipes.isEmpty()?null:item.recipes.getFirst();}
    private void recipePage(int delta){if(selectedItem==null||selectedItem.recipes.isEmpty())return;recipePage=Math.floorMod(recipePage+delta,selectedItem.recipes.size());selected=selectedItem.recipes.get(recipePage);}
    private int pages(){return Math.max(1,(filtered.size()+cols*rows-1)/(cols*rows));}
    public boolean click(MouseButtonEvent e,boolean twice){
        if(selectedItem!=null){
            if(e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT){
                if(e.x()<modalX||e.x()>modalX+212||e.y()<modalY||e.y()>modalY+157||e.x()>modalX+181&&e.y()<modalY+24){selectedItem=null;selected=null;}
                else if(e.y()>=modalY+29&&e.y()<modalY+43){if(e.x()<modalX+34)recipePage(-1);else if(e.x()>modalX+177)recipePage(1);}
            }
            return true;
        }
        if(!contains(e.x(),e.y())){search.setFocused(false);return false;}
        if(e.y()>=y+h-23){search.setFocused(true);search.mouseClicked(e,twice);return true;}
        search.setFocused(false);
        if(e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&e.y()<y+21){if(e.x()<x+20)page=Math.floorMod(page-1,pages());else if(e.x()>x+w-20)page=(page+1)%pages();return true;}
        if(e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)for(var hit:hits)if(e.x()>=hit.x&&e.x()<hit.x+18&&e.y()>=hit.y&&e.y()<hit.y+18){open(hit.item);break;}
        return true;
    }
    public boolean wheel(double mx,double my,double amount){if(selectedItem!=null){recipePage(amount>0?-1:1);return true;}if(!contains(mx,my))return false;page=Math.floorMod(page+(amount>0?-1:1),pages());return true;}
    public void draw(GuiGraphicsExtractor g,int mx,int my,float dt){
        String next=search.getValue();if(!next.equals(query)){query=next;filtered=catalogue.values().stream().filter(r->AuctionRules.matches(r.text,query,RarityOutlines.glyphNames())).toList();page=0;}
        page=Math.clamp(page,0,pages()-1);hits.clear();
        UiTheme.rounded(g,x,y,18,18,UiTheme.alpha(ClientSkin.RAISED,.84f));UiTheme.rounded(g,x+w-18,y,18,18,UiTheme.alpha(ClientSkin.RAISED,.84f));
        kiru.swing.ui.RpgSurfaces.label(g,"\u2039",x+6,y+5,10,.85f,UiTheme.TEXT,false);kiru.swing.ui.RpgSurfaces.label(g,"\u203a",x+w-12,y+5,10,.85f,UiTheme.TEXT,false);
        String counter=(page+1)+" / "+pages();kiru.swing.ui.RpgSurfaces.label(g,counter,x+(int)((w-mc.font.width(counter)*.8f)/2),y+5,w-40,.8f,UiTheme.TEXT,false);
        int capacity=cols*rows,start=page*capacity;
        for(int i=start;i<Math.min(filtered.size(),start+capacity);i++){
            Entry entry=filtered.get(i);int local=i-start,rx=x+(w-cols*18)/2+local%cols*18,ry=y+24+local/cols*18;
            boolean over=selectedItem==null&&mx>=rx&&mx<rx+18&&my>=ry&&my<ry+18;
            if(over)g.fill(rx,ry,rx+18,ry+18,UiTheme.alpha(UiTheme.ACCENT,.32f));
            g.item(entry.item,rx+1,ry+1);hits.add(new Hit(rx,ry,entry));
            if(over)g.setTooltipForNextFrame(mc.font,List.of(entry.title.getVisualOrderText(),Component.literal(entry.recipes.isEmpty()?"Aucune recette connue":entry.recipes.size()+(entry.recipes.size()==1?" recette":" recettes")+" \u00b7 cliquer pour consulter").getVisualOrderText()),mx,my);
        }
        UiTheme.rounded(g,x,y+h-24,w,24,search.isFocused()?ClientSkin.RAISED:ClientSkin.CANVAS);search.extractWidgetRenderState(g,mx,my,dt);
        if(selectedItem!=null)detail(g,mx,my);
    }
    private void detail(GuiGraphicsExtractor g,int mx,int my){
        g.fill(0,0,g.guiWidth(),g.guiHeight(),0xA0000000);modalX=(g.guiWidth()-212)/2;modalY=(g.guiHeight()-157)/2;
        kiru.swing.ui.RpgSurfaces.frame(g,modalX,modalY,212,157,kiru.swing.ui.RpgSurfaces.GOLD,1);kiru.swing.ui.RpgSurfaces.label(g,selected==null?"Recettes":selected.station,modalX+12,modalY+13,166,.8f,UiTheme.MUTED,false);
        kiru.swing.ui.RpgSurfaces.label(g,"\u00d7",modalX+190,modalY+12,14,1,UiTheme.TEXT,false);
        if(selected==null){
            g.item(selectedItem.item,modalX+98,modalY+56);
            kiru.swing.ui.RpgSurfaces.label(g,"Aucune recette transmise par le serveur",modalX+12,modalY+98,188,.75f,UiTheme.MUTED,false);
            return;
        }
        if(selectedItem.recipes.size()>1){kiru.swing.ui.RpgSurfaces.label(g,"\u2039",modalX+15,modalY+30,16,.85f,UiTheme.TEXT,false);kiru.swing.ui.RpgSurfaces.label(g,(recipePage+1)+" / "+selectedItem.recipes.size(),modalX+87,modalY+30,64,.75f,UiTheme.MUTED,false);kiru.swing.ui.RpgSurfaces.label(g,"\u203a",modalX+190,modalY+30,16,.85f,UiTheme.TEXT,false);}
        for(int i=0;i<9;i++){int rx=modalX+14+i%3*25,ry=modalY+45+i/3*25;UiTheme.rounded(g,rx,ry,23,23,ClientSkin.RAISED);var stack=selected.ingredients.get(i);if(stack.isEmpty())continue;g.item(stack,rx+3,ry+3);if(mx>=rx&&mx<rx+23&&my>=ry&&my<ry+23)g.setTooltipForNextFrame(mc.font,stack,mx,my);}
        kiru.swing.ui.RpgSurfaces.label(g,"\u2192",modalX+104,modalY+77,24,1,UiTheme.MUTED,false);
        kiru.swing.ui.RpgSurfaces.medallion(g,modalX+148,modalY+64,35,kiru.swing.ui.RpgSurfaces.GOLD);g.item(selected.output,modalX+157,modalY+73);g.itemDecorations(mc.font,selected.output,modalX+157,modalY+73);
        if(mx>=modalX+148&&mx<modalX+183&&my>=modalY+64&&my<modalY+99)g.setTooltipForNextFrame(mc.font,selected.title,mx,my);
        var title=kiru.swing.i18n.FrenchItemNames.localize(selected.title);float scale=Math.min(.8f,188f/Math.max(1,mc.font.width(title)));
        g.pose().pushMatrix();g.pose().translate(modalX+12,modalY+130);g.pose().scale(scale,scale);g.text(mc.font,title,0,0,UiTheme.TEXT,false);g.pose().popMatrix();
    }
}
