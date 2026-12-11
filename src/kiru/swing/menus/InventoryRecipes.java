package kiru.swing.menus;

import com.mojang.blaze3d.platform.InputConstants;
import kiru.swing.ui.ClientSkin;
import kiru.swing.ui.ListScroll;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.ui.UiOptions;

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
    public interface Host { InventoryRecipes companionRecipeBrowser(); }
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
    private final int baseX,right,effectsX,y,rows;
    private int x,w,cols;
    private int modalX,modalY;
    private final ListScroll scroll=new ListScroll();
    private ListScroll.Position beforeSearch,restoreAt;
    private static final int GRID_TOP=47,CELL=17,MODAL_W=224;

    public InventoryRecipes(int x,int y,int w,int h){
        this(x,y,w,h,-1);
    }
    public InventoryRecipes(int x,int y,int availableWidth,int h,int effectsX){
        this.x=baseX=x;this.y=y;this.effectsX=effectsX;right=x+availableWidth;
        w=Math.min(234,availableWidth);cols=Math.max(1,(w-8)/CELL);rows=Math.max(1,(h-GRID_TOP-24)/CELL);
        search=new EditBox(mc.font,x+11,y+27,w-22,13,Component.literal("Rechercher une recette"));
        search.setMaxLength(100);search.setBordered(false);search.setTextShadow(false);
        search.setHint(RpgSurfaces.clientComponent(Component.literal("Rechercher…")));
        search.addFormatter((value,index)->RpgSurfaces.clientComponent(Component.literal(value)).getVisualOrderText());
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
    /** Leave the native effect list its text layout when there is room, or its hoverable icon layout. */
    public int effectWidth(int nativeWidth){return Math.min(nativeWidth,right-effectsX>=254?120:32);}
    private void fitEffects(){
        boolean effects=effectsX>=0&&mc.player!=null&&!mc.player.getActiveEffects().isEmpty();
        int left=effects?Math.max(baseX,effectsX+effectWidth(Integer.MAX_VALUE)+5):baseX;
        if(left==x)return;
        if(restoreAt==null)restoreAt=scroll.position();
        x=left;w=Math.min(234,right-x);cols=Math.max(1,(w-8)/CELL);
        search.setX(x+11);search.setWidth(Math.max(1,w-22));
    }
    public void restore(InventoryRecipes previous){
        if(previous==null)return;
        previous.updateFilter();
        search.setValue(previous.search.getValue());
        updateFilter();
        search.setFocused(previous.search.isFocused());
        beforeSearch=previous.beforeSearch;
        restoreAt=previous.restoreAt!=null?previous.restoreAt:previous.scroll.position();
        if(previous.selectedItem!=null){
            var entry=catalogue.get(key(previous.selectedItem.item));
            if(entry!=null){
                open(entry);
                if(!entry.recipes.isEmpty()){
                    recipePage=Math.min(previous.recipePage,entry.recipes.size()-1);
                    selected=entry.recipes.get(recipePage);
                }
            }
        }
    }
    private void updateFilter(){
        String next=search.getValue();
        if(next.equals(query))return;
        if(query.isEmpty())beforeSearch=scroll.position();
        query=next;
        filtered=query.isBlank()?List.copyOf(catalogue.values()):catalogue.values().stream()
            .filter(r->AuctionRules.matches(r.text,query,RarityOutlines.glyphNames())).toList();
        restoreAt=query.isEmpty()?beforeSearch:null;
        page=0;scroll.reset();hits.clear();
    }
    private int visibleRows(){return Math.clamp(Math.ceilDiv(filtered.size(),cols),1,rows);}
    private int pages(){return Math.max(1,Math.ceilDiv(filtered.size(),cols*rows));}
    private int panelHeight(){return GRID_TOP+visibleRows()*CELL+(pages()>1?23:6);}
    public InventoryButtonGeometry.Box bounds(){return new InventoryButtonGeometry.Box(x,y,w,panelHeight());}
    private static boolean inside(double mx,double my,int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    public boolean contains(double mx,double my){return inside(mx,my,x,y,w,panelHeight());}
    public boolean modal(){return selectedItem!=null;}
    private int modalHeight(){return selected==null?78:selectedItem.recipes.size()>1?152:128;}
    public boolean escape(){if(modal()){kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());selectedItem=null;selected=null;return true;}if(search.isFocused()){search.setFocused(false);return true;}return false;}
    private void open(Entry item){selectedItem=item;recipePage=0;selected=item.recipes.isEmpty()?null:item.recipes.getFirst();search.setFocused(false);}
    private void inspect(Entry entry){kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());open(entry);}
    private void recipePage(int delta,boolean cycle){
        if(!modal()||selectedItem.recipes.isEmpty())return;
        int count=selectedItem.recipes.size();
        recipePage=cycle?Math.floorMod(recipePage+delta,count):Math.clamp(recipePage+delta,0,count-1);
        selected=selectedItem.recipes.get(recipePage);
    }
    private void turnPage(int delta){scroll.pageButton();page=Math.floorMod(page+delta,pages());}
    public boolean key(net.minecraft.client.input.KeyEvent event){
        int key=event.key();
        if(key==InputConstants.KEY_ESCAPE)return escape();
        if(modal()){
            if(key==InputConstants.KEY_LEFT)recipePage(-1,true);
            if(key==InputConstants.KEY_RIGHT)recipePage(1,true);
            return true;
        }
        if(event.hasControlDown()&&key==InputConstants.KEY_F){search.setFocused(true);return true;}
        if(!search.isFocused())return false;
        updateFilter();
        if(key==InputConstants.KEY_RETURN||key==InputConstants.KEY_NUMPADENTER){
            if(!filtered.isEmpty())inspect(filtered.get(Math.min(filtered.size()-1,scroll.position().firstItem())));
        }else if(key==InputConstants.KEY_PAGEDOWN||key==InputConstants.KEY_PAGEUP)turnPage(key==InputConstants.KEY_PAGEUP?-1:1);
        else search.keyPressed(event);
        return true;
    }
    public boolean click(MouseButtonEvent e,boolean twice){
        double mx=e.x(),my=e.y();boolean left=e.button()==InputConstants.MOUSE_BUTTON_LEFT;
        if(modal()){
            if(left){
                if(!inside(mx,my,modalX,modalY,MODAL_W,modalHeight())||inside(mx,my,modalX+MODAL_W-27,modalY+7,20,20))escape();
                else if(inside(mx,my,modalX+8,modalY+modalHeight()-25,24,18))recipePage(-1,true);
                else if(inside(mx,my,modalX+MODAL_W-32,modalY+modalHeight()-25,24,18))recipePage(1,true);
            }
            return true;
        }
        if(!contains(mx,my)){search.setFocused(false);return false;}
        if(inside(mx,my,x+5,y+21,w-10,21)){search.setFocused(true);search.mouseClicked(e,twice);return true;}
        search.setFocused(false);
        if(!left)return true;
        if(pages()>1&&my>=y+panelHeight()-21){
            if(mx<x+27)turnPage(-1);else if(mx>=x+w-27)turnPage(1);
        }else if(inside(mx,my,x,y+GRID_TOP,w,visibleRows()*CELL)){
            for(var hit:hits)if(inside(mx,my,hit.x,hit.y,CELL,CELL)){inspect(hit.item);break;}
        }
        return true;
    }
    public boolean wheel(double mx,double my,double amount){
        if(modal()){if(amount!=0)recipePage(amount>0?-1:1,false);return true;}
        if(!contains(mx,my))return false;
        if(amount!=0)page=scroll.wheel(amount);
        return true;
    }
    private void surface(GuiGraphicsExtractor g,int x,int y,int w,int h,int fill,int edge,int radius){
        UiTheme.roundedRaw(g,x,y,w,h,edge,radius);
        UiTheme.roundedRaw(g,x+1,y+1,w-2,h-2,fill,Math.max(1,radius-1));
    }
    private void caption(GuiGraphicsExtractor g,Component text,int x,int y,int width,float scale,int color){
        var styled=RpgSurfaces.clientComponent(text);
        int limit=Math.max(1,(int)(width/scale));
        net.minecraft.network.chat.FormattedText shown=styled;
        if(mc.font.width(styled)>limit){
            var end=RpgSurfaces.clientComponent(Component.literal("…"));
            shown=net.minecraft.network.chat.FormattedText.composite(mc.font.substrByWidth(styled,Math.max(1,limit-mc.font.width(end))),end);
        }
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);
        g.text(mc.font,net.minecraft.locale.Language.getInstance().getVisualOrder(shown),0,0,color,false);g.pose().popMatrix();
    }
    private void nav(GuiGraphicsExtractor g,String text,int x,int y,int width,int height,int mx,int my){
        var ui=UiOptions.current;
        surface(g,x,y,width,height,ui.tint(ClientSkin.RAISED),inside(mx,my,x,y,width,height)?ui.accentColor():ui.line(),4);
        caption(g,Component.literal(text),x+width/2-3,y+(height-9)/2,width-5,1,ui.text());
    }
    public void draw(GuiGraphicsExtractor g,int mx,int my,float dt){
        updateFilter();fitEffects();hits.clear();
        var ui=UiOptions.current;int h=panelHeight(),viewport=visibleRows()*CELL;
        surface(g,x,y,w,h,ui.tint(ClientSkin.CANVAS),ui.line(),7);
        caption(g,Component.literal("Recettes"),x+7,y+6,w-(w>=78?32:12),1,ui.text());
        String total=Integer.toString(filtered.size());
        int countWidth=mc.font.width(RpgSurfaces.clientComponent(Component.literal(total)));
        if(w>=78)caption(g,Component.literal(total),x+w-countWidth-7,y+7,countWidth+1,.85f,ui.muted());
        surface(g,x+5,y+21,w-10,20,ui.tint(ClientSkin.PANEL),search.isFocused()?ui.accentColor():ui.line(),4);
        search.setTextColor(ui.text());search.extractWidgetRenderState(g,mx,my,dt);
        int offset=scroll.prepare(page,filtered.size(),cols,CELL,viewport);
        if(restoreAt!=null){page=scroll.restore(restoreAt);offset=(int)Math.round(scroll.motion.position());restoreAt=null;}
        int first=offset/CELL*cols,gridX=x+(w-cols*CELL)/2,gridY=y+GRID_TOP;
        g.enableScissor(x+2,gridY,x+w-2,gridY+viewport);
        for(int i=first;i<Math.min(filtered.size(),first+(visibleRows()+1)*cols);i++){
            var entry=filtered.get(i);
            int rx=gridX+i%cols*CELL,ry=gridY+i/cols*CELL-offset;
            boolean over=!modal()&&my>=gridY&&my<gridY+viewport&&inside(mx,my,rx,ry,CELL,CELL);
            if(over)UiTheme.roundedRaw(g,rx,ry,CELL,CELL,UiTheme.alpha(ui.accentColor(),.35f),3);
            g.item(entry.item,rx+1,ry+1);hits.add(new Hit(rx,ry,entry));
            if(over)g.setTooltipForNextFrame(mc.font,List.of(entry.title.getVisualOrderText(),Component.literal(entry.recipes.isEmpty()?"Aucune recette connue":entry.recipes.size()+(entry.recipes.size()==1?" recette":" recettes")).getVisualOrderText()),mx,my);
        }
        if(filtered.isEmpty())caption(g,Component.literal("Aucun résultat"),x+7,gridY+4,w-14,.85f,ui.muted());
        g.disableScissor();scroll.bar(g,x+w-4,gridY,viewport);
        if(pages()>1){
            nav(g,"‹",x+5,y+h-19,19,15,mx,my);nav(g,"›",x+w-24,y+h-19,19,15,mx,my);
            String counter=(page+1)+" / "+pages();
            int tw=Math.round(mc.font.width(RpgSurfaces.clientComponent(Component.literal(counter)))*.85f);
            caption(g,Component.literal(counter),x+(w-tw)/2,y+h-15,tw+2,.85f,ui.muted());
        }
        if(modal())detail(g,mx,my);
    }
    private void detail(GuiGraphicsExtractor g,int mx,int my){
        var ui=UiOptions.current;
        g.fill(0,0,g.guiWidth(),g.guiHeight(),0x99000000);
        modalX=(g.guiWidth()-MODAL_W)/2;modalY=(g.guiHeight()-modalHeight())/2;
        int x=modalX,y=modalY;
        surface(g,x,y,MODAL_W,modalHeight(),ui.tint(ClientSkin.CANVAS),ui.line(),8);
        caption(g,selectedItem.title,x+10,y+9,MODAL_W-49,1.12f,ui.text());
        if(selected!=null)caption(g,Component.literal(selected.station),x+10,y+25,MODAL_W-26,.86f,ui.muted());
        nav(g,"×",x+MODAL_W-27,y+7,20,20,mx,my);
        g.fill(x+8,y+39,x+MODAL_W-8,y+40,ui.line());
        if(selected==null){
            g.item(selectedItem.item,x+11,y+49);
            caption(g,Component.literal("Aucune recette connue"),x+36,y+54,MODAL_W-48,1,ui.muted());return;
        }
        for(int i=0;i<9;i++){
            int rx=x+16+i%3*25,ry=y+45+i/3*25;
            surface(g,rx,ry,23,23,ui.tint(ClientSkin.PANEL),ui.line(),4);
            var stack=selected.ingredients.get(i);if(stack.isEmpty())continue;
            g.item(stack,rx+3,ry+3);g.itemDecorations(mc.font,stack,rx+3,ry+3);
            if(inside(mx,my,rx,ry,23,23))g.setTooltipForNextFrame(mc.font,stack,mx,my);
        }
        caption(g,Component.literal("→"),x+108,y+78,23,1.1f,ui.muted());
        surface(g,x+149,y+60,42,42,ui.tint(ClientSkin.RAISED),ui.accentColor(),7);
        g.pose().pushMatrix();g.pose().translate(x+158,y+69);g.pose().scale(1.5f,1.5f);
        g.item(selected.output,0,0);g.itemDecorations(mc.font,selected.output,0,0);g.pose().popMatrix();
        if(inside(mx,my,x+149,y+60,42,42))g.setTooltipForNextFrame(mc.font,selectedItem.title,mx,my);
        if(selectedItem.recipes.size()>1){
            nav(g,"‹",x+8,y+modalHeight()-25,24,18,mx,my);nav(g,"›",x+MODAL_W-32,y+modalHeight()-25,24,18,mx,my);
            String progress="Variante "+(recipePage+1)+" / "+selectedItem.recipes.size();
            int width=mc.font.width(RpgSurfaces.clientComponent(Component.literal(progress)));
            caption(g,Component.literal(progress),x+(MODAL_W-width)/2,y+modalHeight()-20,width+2,1,ui.muted());
        }
    }
}
