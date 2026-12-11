package kiru.swing.menus;

import kiru.swing.ui.ClientSkin;

import java.util.ArrayList;
import java.util.List;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.*;


public final class KiruCraftingScreen extends AbstractContainerScreen<CraftingMenu> {
    private final kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();private int browserRows,browserCols;
    private record Recipe(RecipeDisplayEntry entry,ItemStack output,String search){}
    private record Card(int x,int y,Recipe recipe){}
    private List<Recipe> recipes=List.of();
    private List<Recipe> matching=List.of();private String filteredQuery;
    private final List<Card> cards=new ArrayList<>();
    private Recipe selected;
    private RecipeDisplay availabilityDisplay;
    private List<List<ItemStack>> availabilityIngredients=List.of();
    private RecipeDisplay checkedDisplay;
    private int checkedTick=-1;
    private boolean checkedAvailability;
    private EditBox search;
    private net.minecraft.client.gui.components.Button fill;
    private int panelX,panelY,panelWidth,panelHeight,browserX,browserWidth,page,capacity,ticks;
    private String previousQuery="";
    private final BatchCraftFlow batch=new BatchCraftFlow();
    public KiruCraftingScreen(CraftingMenu menu,Inventory inventory,Component title){super(menu,inventory,title,176,166);}
    @Override protected void init(){
        super.init();panelWidth=Math.min(660,width-16);panelHeight=Math.min(330,height-16);
        panelX=(width-panelWidth)/2;panelY=(height-panelHeight)/2;
        browserX=panelX+16;browserWidth=panelWidth-220;
        leftPos=panelX+panelWidth-188;topPos=panelY+48;
        addRenderableWidget(new StatsScreen.FlatButton(panelX+panelWidth-38,panelY+12,24,"×",this::onClose));
        search=addRenderableWidget(new EditBox(font,browserX+7,panelY+55,browserWidth-14,18,kiru.swing.i18n.FrenchUI.component("Search recipes")));
        search.addFormatter((value,index)->kiru.swing.front.FrontTheme.type(value,false).getVisualOrderText());search.setTextShadow(false);search.setHint(kiru.swing.i18n.FrenchUI.component("Search recipes…"));search.setMaxLength(80);
        addRenderableWidget(new StatsScreen.FlatButton(browserX,panelY+panelHeight-27,24,"‹",()->{listScroll.pageButton();page=Math.max(0,page-1);}));
        addRenderableWidget(new StatsScreen.FlatButton(browserX+browserWidth-24,panelY+panelHeight-27,24,"›",()->{listScroll.pageButton();page++;}));
        fill=addRenderableWidget(new StatsScreen.FlatButton(leftPos+6,panelY+43,164,"Remplir la grille",this::craftAction));
        fill.active=selected!=null;
        refresh();
    }
    private void refresh(){
        if(minecraft.player==null||minecraft.level==null)return;
        var context=SlotDisplayContext.fromLevel(minecraft.level);var found=new ArrayList<Recipe>();var ids=new java.util.HashSet<RecipeDisplayId>();
        for(var collection:minecraft.player.getRecipeBook().getCollections())for(var entry:collection.getRecipes()){
            if(!(entry.display() instanceof ShapedCraftingRecipeDisplay)&&!(entry.display() instanceof ShapelessCraftingRecipeDisplay))continue;
            if(!ids.add(entry.id()))continue;
            var outputs=entry.resultItems(context);if(!outputs.isEmpty()&&!outputs.getFirst().isEmpty()){var output=outputs.getFirst();found.add(new Recipe(entry,output,AuctionRules.searchText(output.getHoverName().getString()+" "+kiru.swing.i18n.FrenchItemNames.localize(output.getHoverName()).getString(),kiru.swing.modules.RarityOutlines.glyphNames())));}
        }
        recipes=List.copyOf(found);
        filteredQuery=null;
        if(selected!=null)selected=recipes.stream().filter(r->r.entry().id().equals(selected.entry().id())).findFirst().orElse(null);
    }
    private boolean live(){return kiru.swing.modules.RemoteModules.allowed("servermenus")&&selected!=null&&minecraft.gameMode!=null&&minecraft.player!=null&&minecraft.player.containerMenu==menu&&menu.getCarried().isEmpty();}
    private boolean resultReady(){return live()&&!menu.slots.getFirst().getItem().isEmpty()&&ItemStack.isSameItemSameComponents(menu.slots.getFirst().getItem(),selected.output());}
    private boolean craftable(){
        if(!live())return false;
        if(checkedTick==ticks&&checkedDisplay==selected.entry().display())return checkedAvailability;
        checkedTick=ticks;checkedDisplay=selected.entry().display();
        return checkedAvailability=computeCraftable();
    }
    private boolean computeCraftable(){
        var contents=new net.minecraft.world.entity.player.StackedItemContents();



        for(int i=1;i<menu.slots.size();i++)contents.accountStack(menu.slots.get(i).getItem());
        if(!selected.entry().canCraft(contents))return false;
        var display=selected.entry().display();
        if(display!=availabilityDisplay){
            availabilityDisplay=display;
            var slots=display instanceof ShapedCraftingRecipeDisplay shaped?shaped.ingredients():((ShapelessCraftingRecipeDisplay)display).ingredients();
            var context=SlotDisplayContext.fromLevel(minecraft.level);
            availabilityIngredients=slots.stream().filter(slot->!(slot instanceof SlotDisplay.Empty)).map(slot->slot.resolveForStacks(context)).toList();
        }
        var inventory=new ArrayList<ItemStack>();for(int i=1;i<menu.slots.size();i++)inventory.add(menu.slots.get(i).getItem());
        return CraftingAvailability.canFill(availabilityIngredients,inventory);
    }
    private boolean space(){
        if(!live())return false;
        ItemStack output=selected.output();int room=0;
        for(int i=10;i<menu.slots.size();i++){
            var stack=menu.slots.get(i).getItem();
            if(stack.isEmpty())room+=output.getMaxStackSize();
            else if(ItemStack.isSameItemSameComponents(stack,output))room+=Math.max(0,stack.getMaxStackSize()-stack.getCount());
        }
        return room>=output.getCount();
    }
    private void fillGrid(){if(live()&&craftable())minecraft.gameMode.handlePlaceRecipe(menu.containerId,selected.entry().id(),false);}
    private void craftAction(){
        if(batch.active()){batch.stop();return;}
        if(!live())return;
        if(resultReady()){batch.start(true);advanceBatch();}else fillGrid();
    }
    private void advanceBatch(){
        if(!batch.active())return;
        if(!live()){batch.stop();return;}
        switch(batch.next(menu.getStateId(),ticks,resultReady(),craftable(),space())){
            case FILL_MAX -> minecraft.gameMode.handlePlaceRecipe(menu.containerId,selected.entry().id(),true);
            case TAKE_MAX -> slotClicked(menu.slots.getFirst(),0,0,net.minecraft.world.inventory.ContainerInput.QUICK_MOVE);
            default -> { }
        }
    }
    @Override protected void containerTick(){ticks++;if(ticks%20==0)refresh();advanceBatch();}
    @Override public boolean keyPressed(KeyEvent event){
        if(search.isFocused()){
            if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE){search.setFocused(false);setFocused(null);return true;}
            return search.keyPressed(event);
        }
        batch.stop();return super.keyPressed(event);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(mx<browserX||mx>=browserX+browserWidth||my<panelY+82||my>=panelY+82+browserRows*38-6)return false;page=listScroll.wheel(dy);return true;}
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        for(var card:cards)if(event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&event.y()>=panelY+82&&event.y()<panelY+82+browserRows*38-6&&event.x()>=card.x()&&event.x()<card.x()+32&&event.y()>=card.y()&&event.y()<card.y()+32){
            batch.stop();selected=card.recipe();search.setFocused(false);setFocused(null);fillGrid();return true;
        }


        for(var child:children())if(child.mouseClicked(event,twice)){setFocused(child);setDragging(false);return true;}
        search.setFocused(false);setFocused(null);
        if(event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT)for(var slot:menu.slots){
            int sx=leftPos+slot.x,sy=topPos+slot.y;
            if(event.x()>=sx&&event.x()<sx+16&&event.y()>=sy&&event.y()<sy+16){
                batch.stop();slotClicked(slot,slot.index,kiru.swing.compat.NativeInput.containerButton(event.button()),event.hasShiftDown()?net.minecraft.world.inventory.ContainerInput.QUICK_MOVE:net.minecraft.world.inventory.ContainerInput.PICKUP);return true;
            }
        }
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
        if(search.isFocused())search.mouseDragged(event,dx,dy);return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event){
        for(var child:children())child.mouseReleased(event);setDragging(false);return true;
    }
    @Override public void removed(){batch.stop();super.removed();}
    @Override protected boolean hasClickedOutside(double mx,double my,int left,int top){return mx<panelX||my<panelY||mx>=panelX+panelWidth||my>=panelY+panelHeight;}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        kiru.swing.ui.RpgSurfaces.screen(g,panelX,panelY,panelWidth,panelHeight,kiru.swing.ui.RpgSurfaces.GOLD);
        boolean ready=resultReady(),room=ready&&space(),canFill=!ready&&craftable();
        fill.active=batch.active()||live()&&(ready?room:canFill);
        fill.setMessage(Component.literal(batch.active()?"Arrêter":ready?"Fabriquer au maximum":"Remplir la grille"));
        fill.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
            batch.active()?"Fabrication en cours. Cliquez pour arrêter.":selected==null?"Choisissez une recette à gauche.":
            !menu.getCarried().isEmpty()?"Reposez d’abord l’objet tenu par le curseur.":
            ready?(room?"Fabriquer autant que possible avec les objets de votre inventaire.":"Libérez de la place dans votre inventaire."):
            canFill?"Placer les ingrédients dans la grille.":"Vous n’avez pas tous les ingrédients.")));
        String heading="Fabrication";
        kiru.swing.ui.RpgSurfaces.menuTitle(g,font,heading,panelX+16,panelY+15,Math.min(.85f,(panelWidth-68f)/Math.max(1,font.width(heading))),UiTheme.TEXT);
        kiru.swing.ui.RpgSurfaces.rule(g,panelX+16,panelY+38,panelWidth-32,kiru.swing.ui.RpgSurfaces.GOLD);
        UiTheme.rounded(g,browserX-5,panelY+48,browserWidth+10,panelHeight-82,ClientSkin.CANVAS);
        for(var slot:menu.slots){
            kiru.swing.ui.RpgSurfaces.slot(g,leftPos+slot.x-1,topPos+slot.y-1,18,slot.getItem(),mx>=leftPos+slot.x&&mx<leftPos+slot.x+16&&my>=topPos+slot.y&&my<topPos+slot.y+16,kiru.swing.ui.RpgSurfaces.GOLD);
        }
        String query=MenuRules.normalize(search.getValue());if(!query.equals(previousQuery)){page=0;previousQuery=query;listScroll.reset();}
        if(!query.equals(filteredQuery)){filteredQuery=query;var tokens=AuctionRules.searchTokens(query);matching=query.isEmpty()?recipes:recipes.stream().filter(r->AuctionRules.matchesSearch(r.search(),tokens)).toList();}
        var shown=matching;
        int cols=Math.max(1,browserWidth/38),rows=Math.max(1,(panelHeight-119)/38);capacity=cols*rows;
        int pages=Math.max(1,(shown.size()+capacity-1)/capacity);page=Math.clamp(page,0,pages-1);cards.clear();
        browserRows=rows;browserCols=cols;int viewport=rows*38-6,offset=listScroll.prepare(page,shown.size(),cols,38,viewport),first=offset/38*cols;
        var visible=shown.subList(Math.min(first,shown.size()),Math.min(shown.size(),first+(rows+2)*cols));
        g.enableScissor(browserX,panelY+82,browserX+browserWidth,panelY+82+viewport);
        for(int i=0;i<visible.size();i++){
            var recipe=visible.get(i);int x=browserX+(i%cols)*38,y=panelY+82+((i+first)/cols)*38-offset;
            boolean over=mx>=x&&mx<x+32&&my>=y&&my<y+32&&my>=panelY+82&&my<panelY+82+viewport,chosen=selected!=null&&selected.entry().id().equals(recipe.entry().id());
            kiru.swing.ui.RpgSurfaces.card(g,x,y,32,32,over,chosen,kiru.swing.ui.RpgSurfaces.accent(recipe.output()));
            g.item(recipe.output(),x+8,y+8);g.itemDecorations(font,recipe.output(),x+8,y+8);cards.add(new Card(x,y,recipe));
            if(over)g.setTooltipForNextFrame(font,recipe.output(),mx,my);
        }
        g.disableScissor();listScroll.bar(g,browserX+browserWidth-2,panelY+82,viewport);
        if(shown.isEmpty())kiru.swing.ui.RpgSurfaces.menuTitle(g,font,"No known recipes",browserX+5,panelY+91,.75f,UiTheme.MUTED);
        String count=(page+1)+" / "+pages;
        kiru.swing.ui.RpgSurfaces.menuTitle(g,font,count,browserX+30,panelY+panelHeight-20,.75f,UiTheme.MUTED);
        ghost(g);
    }
    private void ghost(GuiGraphicsExtractor g){
        if(selected==null||minecraft.level==null)return;
        var display=selected.entry().display();List<SlotDisplay> ingredients;int recipeWidth,recipeHeight;boolean isShaped;
        if(display instanceof ShapedCraftingRecipeDisplay shaped){ingredients=shaped.ingredients();recipeWidth=shaped.width();recipeHeight=shaped.height();isShaped=true;}
        else if(display instanceof ShapelessCraftingRecipeDisplay shapeless){ingredients=shapeless.ingredients();recipeWidth=3;recipeHeight=3;isShaped=false;}else return;
        var context=SlotDisplayContext.fromLevel(minecraft.level);
        for(int i=0;i<ingredients.size()&&i<9;i++){
            int index=MenuRules.recipeGridSlot(i,recipeWidth,recipeHeight,isShaped);if(index<1)continue;
            var slot=menu.slots.get(index);if(slot.hasItem())continue;
            var stack=ingredients.get(i).resolveForFirstStack(context);if(stack.isEmpty())continue;
            g.item(stack,leftPos+slot.x,topPos+slot.y);g.fill(leftPos+slot.x,topPos+slot.y,leftPos+slot.x+16,topPos+slot.y+16,0x990F0F0F);
        }
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        kiru.swing.ui.RpgSurfaces.label(g,"Inventaire",8,73,160,.85f,UiTheme.MUTED,false);
    }
}
