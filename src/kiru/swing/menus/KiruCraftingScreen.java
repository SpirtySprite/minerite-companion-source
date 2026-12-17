package kiru.swing.menus;

import com.mojang.blaze3d.platform.InputConstants;
import kiru.swing.ui.ClientSkin;
import kiru.swing.ui.ListScroll;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.ui.UiOptions;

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
    private static final int GRID_TOP=78;
    private int pitch=22,tile=20,columnPitch=22,cardWidth=20;
    private final ListScroll listScroll=new ListScroll();
    private ListScroll.Position beforeSearch,restoreAt;
    private int browserRows,browserCols;
    private record Recipe(RecipeDisplayEntry entry,ItemStack output,String search){}
    private record Card(int x,int y,Recipe recipe){}
    private List<Recipe> recipes=List.of();
    private final java.util.Map<RecipeDisplayId,Recipe> byId=new java.util.HashMap<>();
    private net.minecraft.locale.Language language;
    private java.util.Map<String,String> glyphs=java.util.Map.of();
    private String fillHint="";

    private List<Recipe> matching=List.of();private String filteredQuery;
    private final List<Card> cards=new ArrayList<>();
    private Recipe selected;
    private RecipeDisplay availabilityDisplay;
    private List<List<ItemStack>> availabilityIngredients=List.of();
    private record PreviewSlot(int index,ItemStack item){}
    private List<PreviewSlot> preview=List.of();
    private RecipeDisplay previewDisplay;
    private int previewInterval=-1;
    private RecipeDisplay checkedDisplay;
    private int checkedTick=-1;
    private boolean checkedAvailability;
    private EditBox search;
    private net.minecraft.client.gui.components.Button fill,prev,next;
    private int panelX,panelY,panelWidth,panelHeight,browserX,browserWidth,page,pageCount=1,ticks;
    private String previousQuery="";
    private final BatchCraftFlow batch=new BatchCraftFlow();
    public KiruCraftingScreen(CraftingMenu menu,Inventory inventory,Component title){super(menu,inventory,title,176,166);}
    @Override protected void init(){
        String query=search==null?"":search.getValue();
        boolean focused=search!=null&&search.isFocused();
        if(search!=null&&restoreAt==null)restoreAt=listScroll.position();
        super.init();panelWidth=Math.min(644,width-16);panelHeight=Math.min(294,height-16);
        panelX=(width-panelWidth)/2;panelY=(height-panelHeight)/2;
        browserX=panelX+12;browserWidth=panelWidth-207;
        leftPos=panelX+panelWidth-186;topPos=panelY+48;
        boolean gallery=browserWidth>=300&&panelHeight>=259;
        pitch=gallery?(panelHeight-GRID_TOP-37)/2:22;
        tile=pitch-(gallery?6:3);
        browserCols=gallery?3:Math.max(1,(browserWidth-8)/pitch);
        columnPitch=gallery?(browserWidth-4)/browserCols:pitch;
        cardWidth=columnPitch-(gallery?6:3);
        browserRows=Math.max(1,(panelHeight-GRID_TOP-37)/pitch);
        addRenderableWidget(new StatsScreen.FlatButton(panelX+panelWidth-33,panelY+8,23,"×",this::onClose));
        search=addRenderableWidget(new EditBox(font,browserX+9,panelY+55,browserWidth-18,13,Component.literal("Rechercher une recette")));
        search.setBordered(false);search.setTextShadow(false);search.setMaxLength(80);
        search.addFormatter((value,index)->RpgSurfaces.clientComponent(Component.literal(value)).getVisualOrderText());
        search.setHint(RpgSurfaces.clientComponent(Component.literal("Rechercher…")));search.setValue(query);
        if(focused)setFocused(search);
        prev=addRenderableWidget(new StatsScreen.FlatButton(browserX,panelY+panelHeight-28,22,"‹",()->turnPage(-1)));
        next=addRenderableWidget(new StatsScreen.FlatButton(browserX+browserWidth-22,panelY+panelHeight-28,22,"›",()->turnPage(1)));
        int actionY=panelHeight>=250?panelY+panelHeight-28:panelY+39;
        fill=addRenderableWidget(new StatsScreen.FlatButton(leftPos+6,actionY,164,"Remplir la grille",this::craftAction));
        fill.active=selected!=null;fillHint="";
        refresh();
    }
    private void refresh(){
        if(minecraft.player==null||minecraft.level==null)return;
        var currentLanguage=net.minecraft.locale.Language.getInstance();
        var currentGlyphs=kiru.swing.modules.RarityOutlines.glyphNames();
        if(language!=currentLanguage||!glyphs.equals(currentGlyphs)){
            byId.clear();language=currentLanguage;glyphs=java.util.Map.copyOf(currentGlyphs);
        }
        var context=SlotDisplayContext.fromLevel(minecraft.level);
        var found=new ArrayList<Recipe>();var ids=new java.util.HashSet<RecipeDisplayId>();
        for(var collection:minecraft.player.getRecipeBook().getCollections())for(var entry:collection.getRecipes()){
            var display=entry.display();
            if(!(display instanceof ShapedCraftingRecipeDisplay||display instanceof ShapelessCraftingRecipeDisplay)||!ids.add(entry.id()))continue;
            var recipe=byId.get(entry.id());
            boolean unchanged=recipe!=null&&recipe.entry()==entry;
            if(!unchanged||!(display.result() instanceof SlotDisplay.ItemSlotDisplay||display.result() instanceof SlotDisplay.ItemStackSlotDisplay)){
                var outputs=entry.resultItems(context);
                if(outputs.isEmpty()||outputs.getFirst().isEmpty())continue;
                var output=outputs.getFirst();
                if(!unchanged||!ItemStack.matches(recipe.output(),output)){
                    var name=output.getHoverName();
                    recipe=new Recipe(entry,output,AuctionRules.searchText(name.getString()+" "+kiru.swing.i18n.FrenchItemNames.localize(name).getString(),glyphs));
                    byId.put(entry.id(),recipe);
                }
            }
            found.add(recipe);
        }
        byId.keySet().retainAll(ids);
        if(found.equals(recipes))return;
        if(filteredQuery!=null&&restoreAt==null)restoreAt=listScroll.position();
        recipes=List.copyOf(found);filteredQuery=null;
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
    private void updateFilter(){
        String query=MenuRules.normalize(search.getValue());
        if(!query.equals(previousQuery)){
            if(previousQuery.isEmpty())beforeSearch=listScroll.position();
            restoreAt=query.isEmpty()?beforeSearch:null;
            previousQuery=query;page=0;listScroll.reset();
        }
        if(!query.equals(filteredQuery)){
            filteredQuery=query;
            var tokens=AuctionRules.searchTokens(query);
            matching=query.isEmpty()?recipes:recipes.stream().filter(r->AuctionRules.matchesSearch(r.search(),tokens)).toList();
        }
        pageCount=Math.max(1,Math.ceilDiv(matching.size(),browserRows*browserCols));
        page=Math.clamp(page,0,pageCount-1);
    }
    private void turnPage(int delta){
        int nextPage=Math.clamp(page+delta,0,pageCount-1);
        if(page!=nextPage){listScroll.pageButton();page=nextPage;}
    }
    private void select(Recipe recipe){
        batch.stop();selected=recipe;setFocused(null);fillGrid();
    }
    @Override public boolean keyPressed(KeyEvent event){
        if(event.hasControlDown()&&event.key()==InputConstants.KEY_F){setFocused(search);return true;}
        if(search.isFocused()){
            if(event.key()==InputConstants.KEY_ESCAPE){setFocused(null);return true;}
            if(event.key()==InputConstants.KEY_RETURN||event.key()==InputConstants.KEY_NUMPADENTER){
                updateFilter();
                if(!matching.isEmpty())select(matching.get(Math.min(matching.size()-1,listScroll.position().firstItem())));
                return true;
            }
            if(event.key()!=InputConstants.KEY_PAGEUP&&event.key()!=InputConstants.KEY_PAGEDOWN){
                search.keyPressed(event);return true;
            }
        }
        if(event.key()==InputConstants.KEY_PAGEUP||event.key()==InputConstants.KEY_PAGEDOWN){
            turnPage(event.key()==InputConstants.KEY_PAGEUP?-1:1);return true;
        }
        batch.stop();return super.keyPressed(event);
    }
    private boolean overGrid(double mx,double my){
        return mx>=browserX&&mx<browserX+browserWidth&&my>=panelY+GRID_TOP&&my<panelY+GRID_TOP+browserRows*pitch;
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){
        if(!overGrid(mx,my))return super.mouseScrolled(mx,my,dx,dy);
        if(dy!=0)page=listScroll.wheel(dy);
        return true;
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        if(overGrid(event.x(),event.y())){
            if(event.button()==InputConstants.MOUSE_BUTTON_LEFT)for(var card:cards){
                if(event.x()>=card.x()&&event.x()<card.x()+cardWidth&&event.y()>=card.y()&&event.y()<card.y()+tile){
                    select(card.recipe());break;
                }
            }
            return true;
        }
        if(search.isFocused()&&!search.isMouseOver(event.x(),event.y()))setFocused(null);
        if(!menu.getCarried().isEmpty()&&hasClickedOutside(event.x(),event.y(),leftPos,topPos))return true;
        if(event.x()>=leftPos&&event.x()<leftPos+176&&event.y()>=topPos+16&&event.y()<topPos+166)batch.stop();
        return super.mouseClicked(event,twice);
    }
    @Override public void removed(){batch.stop();super.removed();}
    @Override protected boolean hasClickedOutside(double mx,double my,int left,int top){return mx<panelX||my<panelY||mx>=panelX+panelWidth||my>=panelY+panelHeight;}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        var ui=UiOptions.current;
        g.fill(0,0,width,height,UiTheme.alpha(0xff000000,(float)ui.dim*.65f));
        boolean web=kiru.swing.web.WebContainers.draw(g,"craft","FABRICATION",panelX,panelY,panelWidth,panelHeight,
            leftPos-panelX-3,ui.accentColor(),1,menu,leftPos,topPos,mx,my);
        if(!web)kiru.swing.ui.RpgSurfaces.window(g,panelX,panelY,panelWidth,panelHeight,ui.accentColor(),1);
        if(!web)RpgSurfaces.landscape(g,leftPos-3,panelY+35,187,panelHeight-38,.32f);
        kiru.swing.ui.ModuleIdentity.draw(g,"crafting",panelX+11,panelY+8,17);
        if(!web)RpgSurfaces.clientLabel(g,Component.literal("FABRICATION"),panelX+35,panelY+11,panelWidth-82,1.18f,ui.text());
        g.fill(panelX+10,panelY+33,panelX+panelWidth-10,panelY+34,ui.line());
        g.fill(leftPos-4,panelY+40,leftPos-3,panelY+panelHeight-9,ui.line());
        boolean ready=resultReady(),room=ready&&space(),canFill=!ready&&craftable();
        fill.active=batch.active()||live()&&(ready?room:canFill);
        String hint=batch.active()?"Fabrication en cours":selected==null?"Choisissez une recette":
            !menu.getCarried().isEmpty()?"Reposez l’objet tenu":ready?(room?"Résultat disponible":"Inventaire plein"):
            canFill?"Ingrédients disponibles":"Ingrédients manquants";
        if(!fillHint.equals(hint)){
            fillHint=hint;
            fill.setMessage(Component.literal(batch.active()?"Arrêter":ready?"Fabriquer au maximum":"Remplir la grille"));
            String explanation=batch.active()?"Cliquez pour arrêter la fabrication.":ready&&room?"Fabriquer autant que possible avec les ingrédients disponibles.":hint;
            fill.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(explanation)));
        }
        updateFilter();
        RpgSurfaces.clientLabel(g,Component.literal("Recettes"),browserX+2,panelY+38,browserWidth-33,.9f,ui.text());
        String total=Integer.toString(matching.size());
        RpgSurfaces.clientLabel(g,Component.literal(total),browserX+browserWidth-27,panelY+38,26,.86f,ui.muted());
        UiTheme.roundedRaw(g,browserX,panelY+50,browserWidth,21,search.isFocused()?ui.accentColor():ui.line(),4);
        UiTheme.roundedRaw(g,browserX+1,panelY+51,browserWidth-2,19,ui.tint(ClientSkin.PANEL),3);
        search.setTextColor(ui.text());
        if(panelHeight>=250){
            var name=selected==null?Component.literal("Grille de fabrication"):kiru.swing.i18n.FrenchItemNames.localize(selected.output().getHoverName());
            RpgSurfaces.clientLabel(g,name,leftPos+8,panelY+43,160,.98f,ui.text());
            RpgSurfaces.clientLabel(g,Component.literal(hint),leftPos+8,panelY+panelHeight-43,160,.86f,ui.muted());
        }else if(selected!=null){
            var name=kiru.swing.i18n.FrenchItemNames.localize(selected.output().getHoverName());
            RpgSurfaces.clientLabel(g,name,panelX+114,panelY+15,panelWidth-162,.88f,ui.muted());
        }
        for(var slot:menu.slots){
            if(!web)kiru.swing.ui.RpgSurfaces.slot(g,leftPos+slot.x-1,topPos+slot.y-1,18,slot.getItem(),mx>=leftPos+slot.x&&mx<leftPos+slot.x+16&&my>=topPos+slot.y&&my<topPos+slot.y+16,ui.accentColor());
        }
        cards.clear();
        int viewport=browserRows*pitch,offset=listScroll.prepare(page,matching.size(),browserCols,pitch,viewport);
        if(restoreAt!=null){page=listScroll.restore(restoreAt);offset=(int)Math.round(listScroll.motion.position());restoreAt=null;}
        int first=offset/pitch*browserCols,gridX=browserX+(browserWidth-browserCols*columnPitch)/2;
        int gridY=panelY+GRID_TOP;
        g.enableScissor(browserX,gridY,browserX+browserWidth,gridY+viewport);
        for(int i=first;i<Math.min(matching.size(),first+(browserRows+1)*browserCols);i++){
            var recipe=matching.get(i);
            int x=gridX+(i%browserCols)*columnPitch,y=gridY+(i/browserCols)*pitch-offset;
            boolean over=overGrid(mx,my)&&mx>=x&&mx<x+cardWidth&&my>=y&&my<y+tile;
            boolean chosen=selected!=null&&selected.entry().id().equals(recipe.entry().id());
            RpgSurfaces.card(g,x,y,cardWidth,tile,over,chosen,ui.accentColor());
            if(tile>=60){
                var name=recipe.output().getHoverName();
                if(!recipe.output().has(net.minecraft.core.component.DataComponents.CUSTOM_NAME))
                    name=kiru.swing.i18n.FrenchItemNames.localize(name);
                var lines=font.split(RpgSurfaces.clientComponent(name),cardWidth-10);
                for(int line=0;line<Math.min(lines.size(),2);line++){
                    var row=lines.get(line);
                    g.text(font,row,x+(cardWidth-font.width(row))/2,y+tile-(lines.size()>1?24:18)+line*font.lineHeight,ui.text(),false);
                }
                g.fill(x+2,y+tile-3,x+cardWidth-2,y+tile-1,chosen||over?ui.accentColor():ui.line());
            }
            g.pose().pushMatrix();
            try{
                float size=tile>=60?1.8f:1f;
                g.pose().translate(x+(cardWidth-16*size)/2,y+(tile-(tile>=60?22:0)-16*size)/2);
                g.pose().scale(size,size);
                g.item(recipe.output(),0,0);g.itemDecorations(font,recipe.output(),0,0);
            }finally{g.pose().popMatrix();}
            cards.add(new Card(x,y,recipe));
            if(over)g.setTooltipForNextFrame(font,recipe.output(),mx,my);
        }
        g.disableScissor();listScroll.bar(g,browserX+browserWidth-2,gridY,viewport);
        if(matching.isEmpty())RpgSurfaces.clientLabel(g,Component.literal(previousQuery.isEmpty()?"Aucune recette connue":"Aucun résultat"),browserX+3,gridY+5,browserWidth-6,.9f,ui.muted());
        prev.active=page>0;next.active=page+1<pageCount;prev.visible=next.visible=pageCount>1;
        if(pageCount>1){
            String count=(page+1)+" / "+pageCount;
            RpgSurfaces.clientLabel(g,Component.literal(count),browserX+26,panelY+panelHeight-21,browserWidth-52,.85f,ui.muted());
        }
        RpgSurfaces.label(g,"→",leftPos+99,topPos+38,18,1,ui.muted(),false);
        ghost(g,mx,my);
    }
    private void ghost(GuiGraphicsExtractor g,int mx,int my){
        if(selected==null||minecraft.level==null)return;
        var display=selected.entry().display();
        if(previewDisplay!=display||previewInterval!=ticks/20){
            previewDisplay=display;previewInterval=ticks/20;
            var context=SlotDisplayContext.fromLevel(minecraft.level);
            var cells=new ArrayList<PreviewSlot>();
            boolean shaped=display instanceof ShapedCraftingRecipeDisplay;
            var ingredients=shaped?((ShapedCraftingRecipeDisplay)display).ingredients():((ShapelessCraftingRecipeDisplay)display).ingredients();
            int cols=shaped?((ShapedCraftingRecipeDisplay)display).width():3,rows=shaped?((ShapedCraftingRecipeDisplay)display).height():3;
            for(int i=0;i<Math.min(9,ingredients.size());i++){
                int index=MenuRules.recipeGridSlot(i,cols,rows,shaped);
                var item=ingredients.get(i).resolveForFirstStack(context);
                if(index>=1&&!item.isEmpty())cells.add(new PreviewSlot(index,item));
            }
            cells.add(new PreviewSlot(0,selected.output()));
            preview=List.copyOf(cells);
        }
        for(var cell:preview){
            var slot=menu.getSlot(cell.index());
            if(slot.hasItem())continue;
            int x=leftPos+slot.x,y=topPos+slot.y;
            g.item(cell.item(),x,y);
            if(cell.index()==0)g.itemDecorations(font,cell.item(),x,y);
            g.fill(x,y,x+16,y+16,UiTheme.alpha(UiOptions.current.tint(ClientSkin.CANVAS),.55f));
            if(mx>=x&&mx<x+16&&my>=y&&my<y+16)g.setTooltipForNextFrame(font,cell.item(),mx,my);
        }
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        kiru.swing.ui.RpgSurfaces.label(g,"Inventaire",8,73,160,.85f,UiTheme.MUTED,false);
    }
}
