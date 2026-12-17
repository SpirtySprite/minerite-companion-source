package kiru.swing.menus;

import com.mojang.blaze3d.platform.InputConstants;
import kiru.swing.ui.UiOptions;
import kiru.swing.menus.ServerNavigator.Group;
import kiru.swing.menus.ServerNavigator.Route;
import kiru.swing.ui.ClientBrand;
import kiru.swing.ui.ClientSkin;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import kiru.swing.hud.UiTheme;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.modules.RarityOutlines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;


public final class ServerMenuView {
    @FunctionalInterface public interface Click {void click(Slot slot,int index,int button,ContainerInput type);}
    private record Hit(int x,int y,int w,int h,Runnable action,Slot slot){
        boolean contains(double mx,double my){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
    }
    private final Minecraft mc=Minecraft.getInstance();
    private final ChestMenu menu;
    private final String title;
    private final Click click;
    public final EditBox search;
    private MenuRules.Kind kind;
    private MenuRules.Layout layout;
    private final List<Hit> hits=new ArrayList<>();
    private boolean original,choosing,navigating;
    private int contentPages=1;
    private final ServerNavigator navigator;
    private boolean restoreSearchFocus;
    private long navigationRevision;
    private int heldNavigationKey=-1;
    private Object lastCommandTree;
    private List<Route> destinations=List.of();
    // Only commands that open a view. Actions such as selling or prestiging stay on their server slots.
    private static final List<MenuRules.Kind> DESTINATIONS=List.of(MenuRules.Kind.SERVERS,MenuRules.Kind.SHOP,
        MenuRules.Kind.AUCTIONS,MenuRules.Kind.UPGRADES,MenuRules.Kind.ORES,MenuRules.Kind.BALTOP,MenuRules.Kind.ENDER_CHEST);
    private kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();
    private MenuRules.Layout previousGrid;
    private int page,selected=-1,detailScroll,mouseButton,modifiers;
    private String lastQuery="";
    private String oreCategory="";
    private record OreInfo(String world,String rarity){}
    private final Map<ItemLore,OreInfo> oreByLore=new WeakHashMap<>();
    private AutosellRules.State autosellFilter;
    private final CatalogueGrid<AutosellRules.State> autosellGrid=new CatalogueGrid<>();
    private CatalogueGrid<Void> oreGrid=new CatalogueGrid<>();
    private Slot inspectedSlot;
    private ItemStack inspectedStack=ItemStack.EMPTY;
    private boolean holdOreFocus;
    private int heldRuleKey=-1;
    private final Map<ItemLore,AutosellRules.Rule> autosellByLore=new WeakHashMap<>();
    private final PrestigeSheet prestigeSheet=new PrestigeSheet();
    private int prestigePage=-1;
    private Slot prestigeSlot;
    private Slot prestigeBeforeSearch;
    private int heldPrestigeKey=-1;
    private PrestigeSheet.Status prestigeStatus;
    private List<PurchaseRules.Cell> workshopCells=List.of();
    private List<UpgradeRules.Row> workshopRows=List.of(),shownUpgrades=List.of();
    private List<List<Slot>> workshopGroups=List.of();
    private String workshopQuery;
    private int focusedUpgrade=-1;
    private int heldUpgradeKey=-1;
    private kiru.swing.ui.ListScroll.Position workshopBeforeSearch;
    private int focusBeforeSearch=-1;
    private MenuRules.Kind searchHintKind;
    private ItemStack prestigeStack=ItemStack.EMPTY;
    private boolean closing;
    private String shopFilter="Tous";
    private boolean shopSearch;
    private boolean readingProduct;
    private int heldShopAction=-1;
    private ItemStack shopSelection=ItemStack.EMPTY;
    private int shopSlot=-1;
    private boolean firstShopPage=true;
    private record ShopPlace(kiru.swing.ui.ListScroll.Position scroll,int slot,ItemStack selection){}
    private ShopPlace beforeSearch;
    private AuctionBrowser.Place listingsBeforeSearch;
    private AuctionInspection inspectedListing;
    private boolean listingSpaceHeld;
    private boolean holdAuctionFocus;
    private final BalanceTable rankings=new BalanceTable();
    private int heldRankKey=-1;
    private int pointerX,pointerY;
    private List<Slot> shopProducts=List.of();
    private static String shopGroup(ItemStack stack){
        if(stack.isDamageableItem())return "Outils";
        if(stack.getItem() instanceof net.minecraft.world.item.BlockItem)return "Blocs";
        if(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().matches(".*(ingot|nugget|shard|diamond|emerald|raw_.*)"))return "Minerais";
        return "Autres";
    }
    private AuctionBrowser auctionBrowser;
    private List<Slot> previousAuctionEntries;
    private final Map<ItemLore,AuctionRules.Terms> termsByLore=new WeakHashMap<>();
    public void tick(){
        if(!kiru.swing.modules.RemoteModules.allowed("servermenus")||auctionBrowser==null||closing||navigating)return;
        auctionBrowser.view(search.getValue(),page,search.isFocused());
        auctionBrowser.details(selected,detailScroll);
        if(inspectedListing!=null)auctionBrowser.interact();
        auctionBrowser.tick(title);
    }
    private final Runnable close;
    public void closing(){closing=true;navigator.close();search.setFocused(false);search.visible=false;search.active=false;}
    public EditBox searchBox(){return navigating?navigator.field:search;}
    public List<EditBox> searchFields(){return List.of(search,navigator.field);}
    public ServerMenuView(ChestMenu menu,Component title,Click click,Runnable close){
        this.menu=menu;this.title=title.getString();this.click=click;
        this.close=()->{closing();close.run();};
        oreCategory=ServerMenus.oreSelection();
        search=searchField(kiru.swing.i18n.FrenchUI.component("Search items…"));
        navigator=new ServerNavigator(searchField(Component.literal("Rechercher un menu ou une action…")));
    }
    private EditBox searchField(Component hint){
        var field=new EditBox(mc.font,0,0,100,20,hint);
        field.setMaxLength(80);field.setHint(hint);
        field.addFormatter((value,index)->RpgSurfaces.dossierComponent(Component.literal(value)).getVisualOrderText());
        field.setBordered(false);field.setTextColor(UiTheme.TEXT);field.setTextShadow(false);
        field.visible=false;field.active=false;return field;
    }
    public boolean active(){
        if(closing)return true;
        if(original||!ServerMenus.eligible()){
            search.visible=false;search.active=false;search.setFocused(false);
            navigator.field.visible=navigator.field.active=false;navigator.field.setFocused(false);return false;
        }
        if(kind==null)kind=ServerMenus.identify(title,menu);
        if(kind==MenuRules.Kind.SHOP||kind==MenuRules.Kind.PURCHASE_CONFIRM||kind==MenuRules.Kind.QUANTITY){
            boolean quantity=PurchaseRules.quantity(purchaseCells());
            if(quantity)kind=MenuRules.Kind.QUANTITY;
            else if(kind==MenuRules.Kind.QUANTITY&&!ServerMenus.loading(menu.containerId))kind=PurchaseRules.confirmationTitle(title)?MenuRules.Kind.PURCHASE_CONFIRM:MenuRules.Kind.SHOP;
        }
        if(kind!=null&&kind.auction()&&!MenuRules.sourcePage(title).isEmpty()&&auctionBrowser==null){
            auctionBrowser=AuctionBrowser.attach(menu,title,kind,click);
            selected=auctionBrowser.selected();detailScroll=auctionBrowser.detailScroll();
            search.setValue(auctionBrowser.query());search.setFocused(auctionBrowser.focused());page=auctionBrowser.localPage();lastQuery=MenuRules.normalize(search.getValue());listScroll=auctionBrowser.scroll();
            listingsBeforeSearch=auctionBrowser.searchOrigin();
            inspectedListing=auctionBrowser.inspected;
        }
        boolean active=choosing||(kind!=null&&ServerMenus.settings().enabled(kind))||ServerMenus.loading(menu.containerId);
        if(kind!=MenuRules.Kind.SHOP)readingProduct=false;
        navigator.field.visible=navigator.field.active=active&&navigating;
        search.visible=active&&!navigating&&!readingProduct&&inspectedSlot==null&&inspectedListing==null&&!choosing&&kind!=null&&!kind.transaction()&&(kind!=MenuRules.Kind.SHOP||shopSearch);search.active=search.visible;
        if(!active)search.setFocused(false);
        return active;
    }
    public boolean choosing(){return choosing;}
    public boolean key(int key,boolean control,boolean alt){
        if(!active() && key!=InputConstants.KEY_F8)return false;
        if(key==heldNavigationKey||key==heldPrestigeKey)return true;
        if(key==InputConstants.KEY_SPACE&&kind!=null&&kind.auction()&&!navigating&&!choosing&&!search.isFocused()&&!control&&!alt){
            if(listingSpaceHeld)return true;
            listingSpaceHeld=true;
        }
        if(kind!=null&&kind.transaction()&&!choosing&&checkout.key(key))return true;
        if(readingProduct||inspectedSlot!=null){
            if(key==InputConstants.KEY_F6||key==InputConstants.KEY_F7||key==InputConstants.KEY_F8)closeItemSheet();
            else return productKey(key);
        }
        if(inspectedListing!=null){
            switch(key){
                case InputConstants.KEY_ESCAPE,InputConstants.KEY_SPACE -> leaveListing();
                case InputConstants.KEY_T -> toggleListingText();
                case InputConstants.KEY_UP -> detailScroll=Math.max(0,detailScroll-1);
                case InputConstants.KEY_DOWN -> detailScroll++;
                case InputConstants.KEY_HOME -> detailScroll=0;
                case InputConstants.KEY_END -> detailScroll=Integer.MAX_VALUE;
                case InputConstants.KEY_F6,InputConstants.KEY_F7,InputConstants.KEY_F8 -> leaveListing();
                default -> {return true;}
            }
            if(key!=InputConstants.KEY_F6&&key!=InputConstants.KEY_F7&&key!=InputConstants.KEY_F8)return true;
        }
        if(navigating)return navigationKey(key,control,alt);
        if(!choosing && kind!=null && !kind.transaction()){
            if(key==InputConstants.KEY_F7){heldNavigationKey=key;openNavigation();return true;}
            if(alt&&key==InputConstants.KEY_LEFT){
                mouseButton=0;modifiers=0;
                for(var slot:nativeEntries(""))if(isServerBack(slot)){follow(slotRoute(slot));return true;}
            }
            if(control && key==InputConstants.KEY_F){
                if(kind==MenuRules.Kind.SHOP)setShopSearch(true);
                search.visible=true;search.active=true;search.setFocused(true);
                return true;
            }
        }
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_F8&&ServerMenus.eligible()&&menu.getCarried().isEmpty()){
            kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());original=false;choosing=!choosing;search.setFocused(false);return true;
        }
        if(!active())return false;
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_F6){AuctionBrowser.close();original=true;search.setFocused(false);return true;}
        if(key==InputConstants.KEY_ESCAPE&&kind==MenuRules.Kind.SHOP&&shopSearch){setShopSearch(false);return true;}
        if(kind==MenuRules.Kind.SHOP&&!choosing&&!closing&&!control&&!alt&&shopKey(key))return true;
        if(kind!=null&&kind.auction()&&!choosing&&!closing&&!control&&!alt&&auctionKey(key))return true;
        if(kind==MenuRules.Kind.UPGRADES&&!choosing&&!closing&&!control&&!alt&&workshopKey(key))return true;
        if(kind==MenuRules.Kind.AUTOSELL&&!choosing&&!closing&&!control&&!alt&&autosellKey(key))return true;
        if(kind==MenuRules.Kind.ORES&&!choosing&&!closing&&!control&&!alt&&oreKey(key))return true;
        if(kind==MenuRules.Kind.BALTOP&&!choosing&&!closing&&!control&&!alt&&rankKey(key))return true;
        if(kind==MenuRules.Kind.PRESTIGE&&!choosing&&!closing&&!control&&!alt&&prestigeKey(key))return true;
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE&&search.isFocused()){search.setFocused(false);return true;}
        if(!search.isFocused()&&(key==com.mojang.blaze3d.platform.InputConstants.KEY_PAGEUP||key==com.mojang.blaze3d.platform.InputConstants.KEY_PAGEDOWN)){kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());page+=key==com.mojang.blaze3d.platform.InputConstants.KEY_PAGEUP?-1:1;return true;}
        return false;
    }
    private boolean navigationKey(int key,boolean control,boolean alt){
        navigator.update();
        switch(key){
            case InputConstants.KEY_ESCAPE -> {heldNavigationKey=key;if(navigator.field.getValue().isEmpty())closeNavigation();else navigator.clearQuery();}
            case InputConstants.KEY_F7 -> {heldNavigationKey=key;closeNavigation();}
            case InputConstants.KEY_F6 -> {closeNavigation();AuctionBrowser.close();original=true;}
            case InputConstants.KEY_F -> {if(control)navigator.field.setFocused(true);else return !navigator.field.isFocused();}
            case InputConstants.KEY_LEFT,InputConstants.KEY_RIGHT -> {if(alt)navigator.cycle(key==InputConstants.KEY_LEFT?-1:1);else if(navigator.field.isFocused()&&!navigator.field.getValue().isEmpty())return false;else navigator.move(key==InputConstants.KEY_LEFT?-1:1);}
            case InputConstants.KEY_UP -> navigator.vertical(-1);
            case InputConstants.KEY_DOWN -> navigator.vertical(1);
            case InputConstants.KEY_TAB -> navigator.move(1);
            case InputConstants.KEY_PAGEUP -> navigator.page(-1);
            case InputConstants.KEY_PAGEDOWN -> navigator.page(1);
            case InputConstants.KEY_RETURN,InputConstants.KEY_NUMPADENTER -> {var target=navigator.selected();if(target!=null){heldNavigationKey=key;mouseButton=0;modifiers=0;follow(target);}}
            default -> {return !navigator.field.isFocused();}
        }
        return true;
    }
    public boolean click(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){
        if(!active())return false;
        if(closing||kind==null&&!choosing)return true;
        mouseButton=kiru.swing.compat.NativeInput.containerButton(event.button());modifiers=event.modifiers();
        if(auctionBrowser!=null)auctionBrowser.interact();
        var field=searchBox();
        if(!choosing&&kind!=null&&!kind.transaction()&&layout!=null&&field.visible&&inside(event.x(),event.y(),field.getX()-8,field.getY()-7,field.getWidth()+16,21)){
            field.setFocused(true);field.mouseClicked(event,doubleClick);return true;
        }
        boolean keepFocus=field==search&&field.isFocused();field.setFocused(false);
        if(mouseButton==0||mouseButton==1){
            for(int i=hits.size()-1;i>=0;i--)if(hits.get(i).contains(event.x(),event.y())){hits.get(i).action.run();break;}
        }
        if(keepFocus&&navigating)restoreSearchFocus=true;
        return true;
    }
    public boolean scroll(double x,double y,double amount){
        if(!active())return false;
        if(kind!=null&&kind.transaction()&&!choosing){checkout.scroll(amount);return true;}
        if(inspectedListing!=null||readingProduct||inspectedSlot!=null){
            if(amount!=0)detailScroll=Math.max(0,detailScroll+(amount>0?-2:2));
            return true;
        }
        if(navigating){navigator.wheel(amount);return true;}
        if(kind==MenuRules.Kind.PRESTIGE&&!choosing&&layout!=null){
            if(x>=layout.bodyX()&&x<layout.bodyX()+layout.bodyWidth()&&y>=layout.bodyY()&&y<layout.bodyY()+layout.cardHeight())prestigeSheet.wheel(amount);
            else if(layout.rail()>0&&x>=layout.x()&&x<layout.x()+layout.rail()&&y>=layout.y()+60&&y<layout.y()+layout.height()-85&&amount!=0)page=Math.clamp(page+(amount>0?-1:1),0,contentPages-1);
            return true;
        }
        if(auctionBrowser!=null)auctionBrowser.interact();
        if(layout!=null&&layout.detail()>0&&x>=layout.x()+layout.width()-layout.detail()-16){detailScroll=Math.max(0,detailScroll+(amount>0?-2:2));}
        else page=listScroll.wheel(amount);
        return true;
    }
    private void activate(Slot slot){
        if(auctionBrowser!=null&&auctionBrowser.owns(slot)){
            selected=slot.index;detailScroll=0;auctionBrowser.select(slot);return;
        }
        if(auctionBrowser!=null){AuctionBrowser.close();auctionBrowser=null;}


        if(slot.index>=0&&slot.index<menu.getRowCount()*9&&menu.slots.get(slot.index)==slot&&!slot.getItem().isEmpty()){
            if(kind==null||!kind.auction()||!navigation(slot)){selected=slot.index;detailScroll=0;}
            var target=MenuRules.title(slot.getItem().getHoverName().getString());
            if(target!=null)ServerMenus.navigation(target);
            if(kind==MenuRules.Kind.ORES&&oreCategories().contains(slot)){
                oreCategory=MenuRules.oreCategory(slot.getItem().getHoverName().getString());
                ServerMenus.oreCategoryClick(oreCategory);search.setValue("");page=0;listScroll.reset();selected=-1;oreGrid=new CatalogueGrid<>();
            }
            click.click(slot,slot.index,mouseButton,kiru.swing.compat.NativeInput.shift(modifiers)?ContainerInput.QUICK_MOVE:ContainerInput.PICKUP);
        }
    }
    public void render(GuiGraphicsExtractor g,int mx,int my,float dt,int width,int height){
        try{renderContents(g,mx,my,dt,width,height);}
        finally{kiru.swing.web.WebContainers.finish();}
    }
    private void renderContents(GuiGraphicsExtractor g,int mx,int my,float dt,int width,int height){
        if(closing)return;
        if(kind==null&&!choosing){g.fill(0,0,width,height,0x99000000);return;}
        var categories=oreCategories();
        boolean workshopMenu=kind==MenuRules.Kind.UPGRADES&&!choosing;
        boolean personal=kind==MenuRules.Kind.MY_AUCTIONS&&!choosing;
        if(workshopMenu&&!navigating)refreshWorkshop();
        int entryCount=workshopMenu?workshopRows.size():-1;
        List<Slot> all=null;
        if(personal&&!navigating&&inspectedListing==null){
            all=nativeEntries("");
            entryCount=auctionBrowser==null?(int)all.stream().filter(slot->!navigation(slot)).count():auctionBrowser.settledListingCount();
        }
        layout=MenuRules.fit(width,height,kind==null?MenuRules.Kind.SERVERS:kind,!choosing&&!categories.isEmpty(),entryCount);hits.clear();
        var l=layout;int rail=choosing?0:l.rail();
        if(pointerX!=mx||pointerY!=my){holdAuctionFocus=false;holdOreFocus=false;pointerX=mx;pointerY=my;}
        if(inspectedListing!=null){listingSheet(g,width,height,mx,my);return;}
        if(readingProduct||inspectedSlot!=null){itemSheet(g,width,height,mx,my);return;}
        if(!choosing&&kind!=null&&kind.transaction()){transaction(g,mx,my,width,height);return;}
        int x=l.x()+rail,y=l.y(),w=l.width()-rail,h=l.height();
        boolean shop=kind==MenuRules.Kind.SHOP&&!choosing;
        if(navigating){
            if(navigationRevision!=ServerMenus.contentRevision(menu.containerId))openNavigation();
            navigator.draw(this,g,l,kind,mx,my,dt,this::follow);return;
        }
        if(searchHintKind!=kind){
            search.setHint(menuSearchHint());
            searchHintKind=kind;
        }
        if(personal){
            personalHeader(g,l,mx,my);
        }else if(!choosing && market()){
            marketHeader(g,l,mx,my);
        }
        else{
            marketFrame(g,x,y,w,h);
            int accent = menuAccent();
            int headerColor=UiOptions.current.tint(ClientSkin.PANEL);
            g.fillGradient(x+2,y+2,x+w-2,y+55,UiTheme.mix(headerColor,accent,.19f),headerColor);
            RpgSurfaces.medallion(g,x+16,y+12,34,accent);
            boolean workshop=!choosing && kind==MenuRules.Kind.UPGRADES;
            var held=mc.player==null?ItemStack.EMPTY:mc.player.getMainHandItem();
            if(workshop&&!held.isEmpty())item(g,held,x+20,y+15,1.55f);
            else kiru.swing.ui.ModuleIdentity.draw(g,menuIdentity(),x+20,y+16,26);
            label(g,choosing?"Choisir une présentation":kind.title,x+62,y+13,w-(w>=420?228:163),1.35f,UiTheme.TEXT,true);
            label(g,choosing?"Menu du serveur":workshop&&!held.isEmpty()?held.getHoverName().getString():section(),x+62,y+35,w-(w>=420?228:163),.8f,UiTheme.MUTED,false);
            if(!choosing&&!kind.transaction()&&w>=420)button(g,x+w-210,y+17,69,23,"Navigation",this::openNavigation,mx,my);
            if(!choosing&&!kind.transaction()&&w<420)button(g,x+w-137,y+17,77,23,"Navigation",this::openNavigation,mx,my);
            if(choosing||kind.transaction()||w>=420)button(g,x+w-137,y+17,77,23,"Original",()->{AuctionBrowser.close();original=true;search.setFocused(false);},mx,my);
            button(g,x+w-52,y+17,36,23,"×",close,mx,my);
            RpgSurfaces.rule(g,x+16,y+57,w-32,menuAccent());
        }
        if(!choosing&&kind==MenuRules.Kind.AUCTIONS)auctionColumns(g,l);
        if(!choosing&&kind==MenuRules.Kind.BALTOP)rankColumns(g,l);
        if(!choosing&&!market()&&!kind.transaction()&&w>550)small(g,kind.subtitle,x+285,y+71,w-301);
        if(choosing){
            var options=java.util.Arrays.stream(MenuRules.Kind.values()).filter(k->k!=MenuRules.Kind.SELL&&k!=MenuRules.Kind.ENDER_CHEST&&k!=MenuRules.Kind.CRAFTING).toList();
            int chooserRows=(options.size()+1)/2,step=Math.min(37,(h-105)/chooserRows),optionWidth=(w-38)/2;
            for(int i=0;i<options.size();i++){
                var option=options.get(i);int cx=x+16+i%2*(optionWidth+6),cy=y+70+i/2*step;
                button(g,cx,cy,optionWidth,step-4,option.title,()->{
                    kind=option;choosing=false;page=0;selected=-1;ServerMenus.bind(title,menu,option);
                },mx,my);
            }
            small(g,"Only assign layouts to server menus. F8 closes this chooser.",x+16,y+h-22,w-32);return;
        }
        int searchWidth=shop?(rail>0?Math.min(150,w/3):w-157):Math.min(l.bodyWidth(),250);
        if(personal)searchWidth=Math.min(300,l.bodyWidth()-104);
        if(kind==MenuRules.Kind.AUTOSELL)searchWidth=l.bodyWidth();
        if(kind==MenuRules.Kind.BALTOP){
            searchWidth=l.bodyWidth()-79;
            boolean filtering=!search.getValue().isBlank();
            button(g,x+21+searchWidth,y+l.top()-47,74,21,filtering?"Effacer":"Mon pseudo",()->{
                search.setValue(filtering||mc.player==null?"":mc.player.getGameProfile().name());
                search.setFocused(!filtering);
            },mx,my);
        }
        if(all==null)all=nativeEntries("");
        if(shop){
            shopTabs(g,l,mx,my,all);
        }
        if(!shop || shopSearch){
            int fieldX=shop?(rail>0?x+w-searchWidth-75:x+16):x+16,fieldY=shop?y+13:kind==MenuRules.Kind.BALTOP?y+l.top()-47:kind==MenuRules.Kind.PRESTIGE?y+39:y+64;
            UiTheme.rounded(g,fieldX,fieldY,searchWidth,21,search.isFocused()?UiTheme.ACCENT:UiTheme.LINE);
            UiTheme.rounded(g,fieldX+1,fieldY+1,searchWidth-2,19,ClientSkin.CANVAS);
            search.setX(fieldX+8);search.setY(fieldY+7);search.setWidth(searchWidth-16);search.setHeight(12);
            search.extractWidgetRenderState(g,mx,my,dt);
        }
        if(!categories.isEmpty())categoryTabs(g,categories,all,mx,my);
        String query=MenuRules.normalize(search.getValue());
        ShopPlace returning=null;
        kiru.swing.ui.ListScroll.Position restoreScroll=null;
        var oldRankPosition=kind==MenuRules.Kind.BALTOP?listScroll.position():null;
        Slot returningPrestige=null;
        if(!lastQuery.equals(query)){
            if(kind==MenuRules.Kind.PRESTIGE){
                if(lastQuery.isEmpty())prestigeBeforeSearch=prestigeSlot;
                if(query.isEmpty()){returningPrestige=prestigeBeforeSearch;prestigeBeforeSearch=null;}
                prestigePage=-1;
            }
            if(shop){
                if(lastQuery.isEmpty())beforeSearch=new ShopPlace(listScroll.position(),shopSlot,shopSelection);
                if(query.isEmpty()){returning=beforeSearch;beforeSearch=null;}
                firstShopPage=returning==null;
                if(returning!=null)restoreScroll=returning.scroll();
            }else if(workshopMenu){
                if(lastQuery.isEmpty()){workshopBeforeSearch=listScroll.position();focusBeforeSearch=focusedUpgrade;}
                focusedUpgrade=-1;
                if(query.isEmpty()){restoreScroll=workshopBeforeSearch;focusedUpgrade=focusBeforeSearch;workshopBeforeSearch=null;}
            }else if(kind.auction()){
                if(lastQuery.isEmpty())listingsBeforeSearch=new AuctionBrowser.Place(listScroll.position(),selected);
                if(query.isEmpty()&&listingsBeforeSearch!=null){
                    restoreScroll=listingsBeforeSearch.position();selected=listingsBeforeSearch.selected();
                    detailScroll=0;holdAuctionFocus=true;listingsBeforeSearch=null;
                }
                if(auctionBrowser!=null)auctionBrowser.searchOrigin(listingsBeforeSearch);
            }
            if(kind!=MenuRules.Kind.AUTOSELL&&kind!=MenuRules.Kind.ORES){page=0;listScroll.reset();}
            if(kind==MenuRules.Kind.ORES)holdOreFocus=true;
            lastQuery=query;
        }
        var navigation=all.stream().filter(s->!categories.contains(s)).filter(this::navigation).toList();
        var entries=auctionBrowser!=null?auctionBrowser.entries(query):(query.isEmpty()?all:nativeEntries(query)).stream().filter(s->!navigation.contains(s)&&!categories.contains(s)).toList();
        if(oldRankPosition!=null){
            restoreScroll=rankings.update(entries,query,oldRankPosition);
            if(rail>0)rankOverview(g,l,query);
        }
        if(kind==MenuRules.Kind.AUTOSELL){
            autosellFilters(g,l,entries,mx,my);
            if(autosellFilter!=null)entries=entries.stream().filter(slot->autosellRule(slot.getItem()).state()==autosellFilter).toList();
            restoreScroll=autosellGrid.update(entries,autosellFilter,query,listScroll.position());
        }
        if(kind==MenuRules.Kind.SHOP && query.isEmpty() && !shopFilter.equals("Tous"))
            entries=entries.stream().filter(slot->shopGroup(slot.getItem()).equals(shopFilter)).toList();
        if(shop){
            shopProducts=entries;
            if(returning!=null){
                shopSlot=returning.slot();shopSelection=returning.selection();
            }else if(firstShopPage&&!entries.isEmpty()){
                selectProduct(entries.getFirst());firstShopPage=false;
            }
        }
        if(kind==MenuRules.Kind.ORES){
            restoreScroll=oreGrid.update(entries,null,query,listScroll.position());
            if(oreGrid.focused()==null&&!entries.isEmpty())oreGrid.choose(0);
            int next=oreGrid.focused()==null?-1:oreGrid.focused().index;
            if(selected!=next)detailScroll=0;
            selected=next;
        }else if(kind.auction()&&entries!=previousAuctionEntries){
            previousAuctionEntries=entries;
            if(entries.stream().noneMatch(slot->slot.index==selected)){
                selected=entries.isEmpty()?-1:entries.getFirst().index;
                detailScroll=0;
            }
        }else if(selected<0&&!entries.isEmpty()&&kind==MenuRules.Kind.SHOP)selected=entries.getFirst().index;
        var groups=auctionBrowser!=null?auctionBrowser.groups(query):workshopMenu
            ?workshopGroups
            :MenuRules.groups(entries,kind,s->s.index);
        if(personal&&(auctionBrowser==null||!query.isEmpty())){
            int countX=x+16+searchWidth+8;
            String count=groups.size()+(groups.size()==1?" annonce":" annonces");
            libraryLabel(g,count,countX,y+70,w-16-(countX-x),.94f,UiTheme.MUTED);
        }
        if(returningPrestige!=null)page=Math.max(0,entries.indexOf(returningPrestige));
        else if(kind==MenuRules.Kind.PRESTIGE&&page==prestigePage&&prestigeSlot!=null){
            int retained=entries.indexOf(prestigeSlot);
            if(retained>=0)page=retained;
        }
        int pages=Math.max(1,(groups.size()+l.capacity()-1)/l.capacity());page=Math.clamp(page,0,pages-1);contentPages=pages;
        if(auctionBrowser!=null)auctionBrowser.view(search.getValue(),page,search.isFocused());
        int viewport=l.rows()*(l.cardHeight()+7)-7;
        if(kind==MenuRules.Kind.PRESTIGE){
            prestigeRail(g,entries,mx,my);
            prestigeSlot=entries.isEmpty()?null:entries.get(page);
            prestigePage=page;
            prestigeSheet.select(prestigeSlot);
            if(prestigeSlot!=null)prestige(g,prestigeSlot,l,mx,my);
        }else renderGrid(g,groups,restoreScroll,viewport,mx,my);
        if(groups.isEmpty()){
            if((personal||kind==MenuRules.Kind.ORES||kind==MenuRules.Kind.PRESTIGE||kind==MenuRules.Kind.BALTOP||workshopMenu)&&!query.isEmpty()){
                libraryLabel(g,personal?"Aucune annonce trouvée":kind==MenuRules.Kind.BALTOP?"Aucun joueur sur cette page":workshopMenu?"Aucune amélioration trouvée":kind==MenuRules.Kind.PRESTIGE?"Aucun palier trouvé":"Aucun minerai trouvé",l.bodyX()+6,l.bodyY()+2,l.bodyWidth()-12,1f,UiTheme.MUTED);
                button(g,l.bodyX()+6,l.bodyY()+15,Math.min(l.bodyWidth()-12,128),20,"Effacer la recherche",()->{
                    search.setValue("");search.setFocused(kind!=MenuRules.Kind.BALTOP);
                },mx,my);
            }else if(shop&&!query.isEmpty()){
                int blockWidth=Math.min(210,l.bodyWidth()-12);
                int left=l.bodyX()+(l.bodyWidth()-blockWidth)/2,center=l.bodyY()+viewport/2;
                libraryTile(g,left,center-14,28,28,false,false);
                kiru.swing.ui.ModuleIdentity.draw(g,"zoom",left+5,center-9,18);
                libraryLabel(g,"Aucun article trouvé",left+36,center-11,blockWidth-36,1.15f,UiOptions.current.text());
                small(g,"Essayez un nom d’objet ou un prix.",left+36,center+4,blockWidth-36);
            }else{
                small(g,kind==MenuRules.Kind.AUTOSELL&&autosellFilter!=null?"Aucune règle correspondante":query.isEmpty()?(kind.auction()?"Aucune annonce disponible":"En attente des objets du serveur…"):"Aucun objet correspondant",l.bodyX()+10,l.bodyY()+18,l.bodyWidth()-20);
            }
        }
        if(kind==MenuRules.Kind.SHOP){
            Slot chosen=entries.stream().filter(slot->slot.index==shopSlot && ItemStack.matches(slot.getItem(),shopSelection)).findFirst().orElse(null);
            if(chosen==null){shopSlot=-1;shopSelection=ItemStack.EMPTY;}
            int barY=y+h-74;
            g.fill(x+1,barY-5,x+w-1,barY-4,UiTheme.LINE);
            if(chosen==null && groups.isEmpty()&&!query.isEmpty()){
                button(g,x+16,barY,w-32,32,"Effacer la recherche",()->{search.setValue("");search.setFocused(true);},mx,my);
            }else if(chosen==null)small(g,"Sélectionnez un article",x+20,barY+12,w-40);
            else{
                String action=productAction();
                int actionWidth=Math.min(w/2-16,Math.max(76,mc.font.width(RpgSurfaces.clientComponent(Component.literal(action)))+22));
                int actionX=x+w-16-actionWidth,infoWidth=actionX-x-21;
                boolean over=inside(mx,my,x+16,barY,infoWidth,32);
                libraryTile(g,x+16,barY,infoWidth,32,false,over);
                item(g,shopSelection,x+21,barY+5,1.35f);
                styled(g,shopSelection.getHoverName(),x+49,barY+4,infoWidth-38,1.05f);
                small(g,"× "+shopSelection.getCount()+"  ·  Fiche article · Espace",x+49,barY+19,infoWidth-38);
                hits.add(new Hit(x+16,barY,infoWidth,32,()->showProduct(true),null));
                button(g,actionX,barY,actionWidth,32,action,()->openProduct(chosen),mx,my,true);
            }
        }
        if(l.detail()>0)details(g,mx,my);
        RpgSurfaces.rule(g,x+16,y+h-33,w-32,menuAccent());
        var footerActions=market()&&rail>0&&(kind!=MenuRules.Kind.SHOP||h>=308)
            ?navigation.stream().filter(slot->!isServerBack(slot)).toList():navigation;
        var utility=workshopMenu?workshopCells.stream().filter(UpgradeRules::utility).findFirst().orElse(null):null;
        int utilityWidth=utility==null?0:Math.min(142,w-157);
        if(utility!=null){
            Slot star=menu.slots.get(utility.slot());
            int ux=footerActions.isEmpty()?x+w-(pages>1?124:16)-utilityWidth:x+16;
            upgradeButton(g,star,star,ux,y+h-27,utilityWidth,21,"Réappliquer les statistiques",false,mx,my);
            int room=ux-x-24;
            if(room>=67){
                String count=query.isEmpty()?groups.size()+(groups.size()==1?" amélioration":" améliorations"):groups.size()+" / "+workshopRows.size()+" améliorations";
                String keys=count+" · ↑ ↓ Choisir · Entrée pour améliorer";
                small(g,room>=mc.font.width(RpgSurfaces.clientComponent(Component.literal(keys)))?keys:count,x+16,y+h-19,room);
            }
        }
        if(footerActions.isEmpty()&&utility==null){
            String unit=kind==MenuRules.Kind.PRESTIGE?(groups.size()==1?" palier":" paliers"):kind==MenuRules.Kind.UPGRADES?" améliorations":" objets";
            if(shop&&!query.isEmpty())unit=groups.size()<=1?" résultat":" résultats";
            if(kind==MenuRules.Kind.BALTOP)unit=groups.size()<=1?" joueur":" joueurs";
            String hint=market()?"":"  ·  F6 : vue originale";
            if(shop&&!groups.isEmpty()&&w>=320){
                hint=search.isFocused()?"  ·  ↓ Parcourir les résultats":"  ·  Flèches pour choisir · Entrée pour valider";
            }
            int space=shop&&pages==1?w-32:w-150;
            small(g,personal?"Flèches · Choisir     Espace · Lire l’annonce":groups.size()+unit+hint,x+16,y+h-20,space);
        }
        else if(!footerActions.isEmpty()){
            int left=x+16+(utilityWidth>0?utilityWidth+6:0);
            int right=x+w-((market()&&pages==1)||(kind.auction()&&rail>=100)?16:124);
            int available=right-left;
            var personalRoute=kind==MenuRules.Kind.AUCTIONS?footerActions.stream()
                .filter(slot->MenuRules.title(slot.getItem().getHoverName().getString())==MenuRules.Kind.MY_AUCTIONS)
                .findFirst().orElse(null):null;
            if(personalRoute!=null&&footerActions.size()>1&&available>=148){
                var route=slotRoute(personalRoute);
                int directWidth=Math.min(105,available/2);
                button(g,left,y+h-28,directWidth,21,route.label(),()->follow(route),mx,my,true);
                button(g,left+directWidth+6,y+h-28,Math.min(110,available-directWidth-6),21,"Actions du serveur",this::openNavigation,mx,my);
            }else if(available>=55){
                var firstAction=slotRoute(footerActions.getFirst());
                boolean single=footerActions.size()==1;
                String name=single?firstAction.label():"Actions du serveur  ·  "+footerActions.size();
                button(g,left,y+h-28,Math.min(available,141),21,name,single?()->follow(firstAction):this::openNavigation,mx,my);
            }
        }
        if(market()&&pages==1)return;
        if(kind.auction() && rail>=100){
            int left=l.x()+10,top=l.y()+99;
            button(g,left,top,24,21,"‹",()->{listScroll.pageButton();page--;},mx,my);
            libraryLabel(g,(page+1)+" / "+pages,left+30,top+6,rail-68,.95f,UiTheme.TEXT);
            button(g,l.x()+rail-34,top,24,21,"›",()->{listScroll.pageButton();page++;},mx,my);
            return;
        }
        button(g,x+w-117,y+h-26,24,20,"‹",()->{listScroll.pageButton();page--;},mx,my);
        kiru.swing.i18n.FrenchUI.draw(g,mc.font,(page+1)+" / "+pages,x+w-85,y+h-20,UiTheme.MUTED,false);
        button(g,x+w-40,y+h-26,24,20,"›",()->{listScroll.pageButton();page++;},mx,my);
    }
    private void renderGrid(GuiGraphicsExtractor g,List<List<Slot>> groups,kiru.swing.ui.ListScroll.Position restoreScroll,int viewport,int mx,int my){
        var l=layout;
        if(restoreScroll==null&&previousGrid!=null&&(previousGrid.columns()!=l.columns()
            ||previousGrid.rows()!=l.rows()||previousGrid.cardHeight()!=l.cardHeight()))
            restoreScroll=listScroll.position();
        previousGrid=l;
        int offset=listScroll.prepare(page,groups.size(),l.columns(),l.cardHeight()+7,viewport);
        if(restoreScroll!=null){
            page=listScroll.restore(restoreScroll);offset=(int)Math.round(listScroll.motion.position());
        }
        int first=Math.max(0,offset/(l.cardHeight()+7))*l.columns();var visible=groups.subList(Math.min(first,groups.size()),Math.min(groups.size(),first+(l.rows()+2)*l.columns()));
        int hitsStart=hits.size(),safeMy=my>=l.bodyY()&&my<l.bodyY()+viewport?my:Integer.MIN_VALUE;
        kiru.swing.web.WebContainers.clip(l.bodyY(),l.bodyY()+viewport);
        g.enableScissor(l.bodyX(),l.bodyY(),l.bodyX()+l.bodyWidth(),l.bodyY()+viewport);
        for(int i=0;i<visible.size();i++){
            int cx=l.bodyX()+(i%l.columns())*(l.cardWidth()+8),cy=l.bodyY()+((i+first)/l.columns())*(l.cardHeight()+7)-offset;
            if(kind==MenuRules.Kind.UPGRADES)upgrade(g,shownUpgrades.get(first+i),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
            else if(kind==MenuRules.Kind.ORES)ore(g,visible.get(i).getFirst(),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
            else if(kind==MenuRules.Kind.BALTOP)leader(g,visible.get(i).getFirst(),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
            else if(kind==MenuRules.Kind.MY_AUCTIONS)personalListing(g,visible.get(i).getFirst(),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
            else if(kind==MenuRules.Kind.AUTOSELL)managementRow(g,visible.get(i).getFirst(),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
            else if(kind.auction())auction(g,visible.get(i).getFirst(),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
            else card(g,visible.get(i).getFirst(),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
        }
        kiru.swing.web.WebContainers.clip(l.y(),l.y()+l.height());
        g.disableScissor();listScroll.bar(g,l.bodyX()+l.bodyWidth()-2,l.bodyY(),viewport);
        for(int i=hits.size()-1;i>=hitsStart;i--){var hit=hits.get(i);int top=Math.max(hit.y,l.bodyY()),bottom=Math.min(hit.y+hit.h,l.bodyY()+viewport);if(bottom<=top)hits.remove(i);else hits.set(i,new Hit(hit.x,top,hit.w,bottom-top,hit.action,hit.slot));}
    }
    private List<Slot> oreCategories(){
        if(kind!=MenuRules.Kind.ORES)return List.of();
        var slots=new ArrayList<Integer>();var names=new ArrayList<String>();
        for(int i=0;i<Math.min(9,menu.getRowCount()*9);i++)if(!menu.slots.get(i).getItem().isEmpty()){
            slots.add(i);names.add(menu.slots.get(i).getItem().getHoverName().getString());
        }
        return MenuRules.oreCategorySlots(slots,names).stream().map(i->menu.slots.get(i)).toList();
    }
    private OreInfo oreInfo(ItemStack stack){
        var lore=stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY);
        return oreByLore.computeIfAbsent(lore,value->{
            String world="",rarity="";
            for(var line:value.lines()){
                String text=line.getString().replaceAll("§.", "").strip();
                int split=text.indexOf(':');
                if(split<0)continue;
                String field=MenuRules.normalize(text.substring(0,split)),data=text.substring(split+1).strip();
                if(field.equals("monde")||field.equals("world"))world=data;
                if(field.equals("rarete")||field.equals("rarity"))rarity=data;
            }
            return new OreInfo(world,rarity);
        });
    }
    private void categoryTabs(GuiGraphicsExtractor g,List<Slot> categories,List<Slot> all,int mx,int my){
        var l=layout;
        boolean rail=l.rail()>0;
        int left=l.x()+(rail?9:16),top=l.y()+(rail?72:91),gap=rail?4:6;
        int width=rail?l.rail()-18:(l.width()-32-gap*(categories.size()-1))/categories.size();
        String current=MenuRules.oreCategory(title);
        if(current.isEmpty()){
            var worlds=all.stream().filter(s->!categories.contains(s)).map(s->oreInfo(s.getItem()).world())
                .filter(name->!name.isEmpty()).distinct().limit(2).toList();
            current=worlds.size()==1?MenuRules.oreCategory(worlds.getFirst()):oreCategory;
        }
        if(rail)libraryLabel(g,"Mondes",left+3,top-15,width-6,.9f,UiTheme.MUTED);
        int activeIndex=-1;
        for(int i=0;i<categories.size();i++){
            Slot slot=categories.get(i);ItemStack stack=slot.getItem();
            int x=rail?left:left+i*(width+gap),y=rail?top+i*(25+gap):top;
            String world=MenuRules.oreCategory(stack.getHoverName().getString());
            boolean over=inside(mx,my,x,y,width,25),chosen=world.equals(current);
            libraryTile(g,x,y,width,25,chosen,over);
            if(chosen)activeIndex=i;
            int inset=rail||width>=89?29:6;
            if(inset==29)item(g,stack,x+7,y+5,.94f);
            styled(g,stack.getHoverName(),x+inset,y+9,width-inset-5,.85f);
            hits.add(new Hit(x,y,width,25,()->{
                if(MenuRules.oreCategory(slot.getItem().getHoverName().getString()).equals(world))activate(slot);
            },slot));
            if(over)g.setTooltipForNextFrame(mc.font,stack,mx,my);
        }
        if(activeIndex>=0){
            String key=rail?"ore-world-rail":"ore-world-tabs";
            float position=kiru.swing.ui.UiMotion.value(this,key,activeIndex);
            int x=rail?left+1:left+Math.round(position*(width+gap))+width/2-7;
            int y=rail?top+Math.round(position*(25+gap))+7:top+22;
            UiTheme.roundedRaw(g,x,y,rail?2:14,rail?11:2,UiOptions.current.accentColor(),1);
        }
        if(rail)shortcuts(g,l,top+categories.size()*29+9,mx,my);
    }
    private boolean navigation(Slot slot){
        if(auctionBrowser!=null&&auctionBrowser.owns(slot))return false;
        if(kind.auction())return MenuRules.auctionControl(slot.index,menu.getRowCount());
        if((kind==MenuRules.Kind.AUTOSELL||kind==MenuRules.Kind.BALTOP)&&slot.index>=(menu.getRowCount()-1)*9)return true;
        return MenuRules.navigation(slot.getItem().getHoverName().getString(),BuiltInRegistries.ITEM.getKey(slot.getItem().getItem()).toString());
    }
    private List<Slot> nativeEntries(String query){
        var result=new ArrayList<Slot>();
        String[] words=(kind==MenuRules.Kind.ORES||kind==MenuRules.Kind.PRESTIGE)&&!query.isEmpty()?AuctionRules.searchTokens(query):null;
        for(int i=0;i<menu.getRowCount()*9;i++){
            Slot slot=menu.slots.get(i);ItemStack item=slot.getItem();if(item.isEmpty())continue;
            String name=item.getHoverName().getString();

            boolean listing=kind.auction()&&MenuRules.auctionListing(i,menu.getRowCount());
            if(listing&&auctionBrowser!=null)continue;
            if(auctionBrowser!=null&&MenuRules.auctionControl(i,menu.getRowCount())&&AuctionRules.direction(name)!=0)continue;
            if(!listing&&PurchaseRules.plainPane(purchaseCell(slot)))continue;
            if(!listing&&name.replaceAll("§.", "").strip().isEmpty())continue;
            if(kind.auction()&&!listing&&!MenuRules.auctionControl(i,menu.getRowCount()))continue;
            if(query.isEmpty()){result.add(slot);continue;}
            String text=name+" "+Screen.getTooltipFromItem(mc,item).stream().map(Component::getString).collect(java.util.stream.Collectors.joining(" "));
            String normalized=words!=null?AuctionRules.searchText(text,RarityOutlines.glyphNames()):MenuRules.normalize(text);
            if(words!=null?AuctionRules.matchesSearch(normalized,words):normalized.contains(query))result.add(slot);
        }
        return result;
    }
    private PurchaseRules.Cell purchaseCell(Slot slot){
        var stack=slot.getItem();var lore=stack.get(net.minecraft.core.component.DataComponents.LORE);
        String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String name=stack.getHoverName().getString();
        if(id.endsWith("_stained_glass_pane")&&!stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME))name="";
        return new PurchaseRules.Cell(slot.index,id,name,lore==null?List.of():lore.lines().stream().map(Component::getString).filter(s->!s.isBlank()).toList());
    }
    private List<PurchaseRules.Cell> purchaseCells(){
        var cells=new ArrayList<PurchaseRules.Cell>();
        for(int i=0;i<menu.getRowCount()*9;i++)if(menu.slots.get(i).hasItem())cells.add(purchaseCell(menu.slots.get(i)));
        return cells;
    }
    private final PurchaseSheet checkout=new PurchaseSheet();
    private void transaction(GuiGraphicsExtractor g,int mx,int my,int width,int height){
        var controls=PurchaseRules.controls(purchaseCells(),menu.getRowCount()*9);
        checkout.render(this,g,menu,controls,width,height,mx,my,()->{AuctionBrowser.close();original=true;},close);
    }
    void checkoutAction(Slot slot,ItemStack expected,Slot product,ItemStack displayed,boolean keyboard){
        if(mc.player==null||mc.player.containerMenu!=menu||!ItemStack.matches(expected,slot.getItem()))return;
        if(product!=null&&!ItemStack.matches(displayed,product.getItem()))return;
        if(keyboard){mouseButton=0;modifiers=0;}
        activate(slot);
    }
    private void label(GuiGraphicsExtractor g,String text,int x,int y,int w,float scale,int color,boolean heading){
        if(market()&&!choosing)libraryLabel(g,text,x,y,w,scale,color);
        else RpgSurfaces.label(g,text,x,y,w,scale,color,heading);
    }
    private boolean isServerBack(Slot slot){
        String name=MenuRules.normalize(slot.getItem().getHoverName().getString());
        return navigation(slot)&&(name.equals("retour")||name.equals("back"));
    }
    private Route slotRoute(Slot slot){
        var stack=slot.getItem();
        String label=stack.getHoverName().getString();
        boolean destination=MenuRules.title(label)!=null||kind==MenuRules.Kind.SERVERS&&!MenuRules.navigation(label,BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        String context=destination?"Menu du serveur":AuctionRules.direction(label)!=0?"Page du serveur":isServerBack(slot)?"Menu précédent":"Action du serveur";
        return new Route(label,context,slot,stack.copy(),"",destination?Group.MENU:Group.SERVER);
    }
    private List<Route> commandDestinations(){
        var connection=mc.getConnection();
        if(connection==null||!menu.getCarried().isEmpty())return List.of();
        var tree=connection.getCommands();
        if(tree!=lastCommandTree){
            lastCommandTree=tree;
            var found=new ArrayList<Route>();
            for(var destination:DESTINATIONS){
                tree.getRoot().getChildren().stream().filter(n->n.getCommand()!=null&&MenuRules.command(n.getName())==destination)
                    .map(n->n.getName()).sorted().findFirst().ifPresent(command->
                        found.add(new Route(kiru.swing.i18n.FrenchUI.text(destination.title),"/"+command,null,ItemStack.EMPTY,command,Group.MENU)));
            }
            destinations=List.copyOf(found);
        }
        return destinations;
    }
    private void shortcuts(GuiGraphicsExtractor g,MenuRules.Layout l,int top,int mx,int my){
        if(l.rail()==0)return;
        int bottom=l.y()+l.height()-85;
        var available=commandDestinations().stream().filter(r->MenuRules.command(r.command())!=kind).toList();
        if(available.isEmpty()||top+37>bottom)return;
        int left=l.x()+9,width=l.rail()-18;
        libraryLabel(g,"Aller à",left+3,top,width-6,.86f,UiOptions.current.muted());
        top+=14;
        for(var route:available){
            if(top+20>bottom)break;
            button(g,left,top,width,20,route.label(),()->follow(route),mx,my);
            top+=23;
        }
    }
    public void openNavigation(){
        if(kind==null||kind.transaction()||choosing||closing)return;
        var available=new ArrayList<Route>();
        for(var slot:nativeEntries("")){
            if(navigation(slot)||kind==MenuRules.Kind.SERVERS){
                available.add(slotRoute(slot));
            }
        }
        for(var route:commandDestinations())if(MenuRules.command(route.command())!=kind)available.add(route);
        if(page>0)available.add(new Route("Résultats précédents","Page ↑",null,ItemStack.EMPTY,"@prev",Group.CLIENT));
        if(page+1<contentPages)available.add(new Route("Résultats suivants","Page ↓",null,ItemStack.EMPTY,"@next",Group.CLIENT));
        available.add(new Route("Rechercher dans ce menu","Ctrl + F",null,ItemStack.EMPTY,"@search",Group.CLIENT));
        available.add(new Route("Vue originale","F6",null,ItemStack.EMPTY,"@original",Group.CLIENT));
        if(!navigating){
            kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());
            restoreSearchFocus=search.isFocused();search.setFocused(false);search.active=search.visible=false;
        }
        navigator.open(available,navigating);navigationRevision=ServerMenus.contentRevision(menu.containerId);
        navigating=true;hits.clear();
    }
    private Component menuSearchHint(){
        var hint=kiru.swing.i18n.FrenchUI.component("Search items…");
        if(kind==MenuRules.Kind.SHOP&&shopSearch)hint=Component.literal("Rechercher un article…");
        if(kind==MenuRules.Kind.UPGRADES)hint=Component.literal("Rechercher une amélioration…");
        if(kind==MenuRules.Kind.PRESTIGE)hint=Component.literal("Rechercher un palier ou une condition…");
        if(kind==MenuRules.Kind.ORES)hint=Component.literal("Minerai, monde ou rareté…");
        if(kind==MenuRules.Kind.BALTOP)hint=Component.literal("Rechercher sur cette page…");
        if(kind==MenuRules.Kind.MY_AUCTIONS)hint=Component.literal("Rechercher dans mes annonces…");
        return market()?RpgSurfaces.clientComponent(hint.withColor(UiOptions.current.muted()&0xffffff)):hint;
    }
    public void closeNavigation(){
        if(navigating)kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());
        navigating=false;navigator.close();hits.clear();
        search.active=search.visible=kind!=MenuRules.Kind.SHOP||shopSearch;
        search.setFocused(restoreSearchFocus&&search.visible);
    }
    private void follow(Route route){
        if(route.command().equals("@prev")||route.command().equals("@next")){
            closeNavigation();listScroll.pageButton();page=Math.clamp(page+(route.command().equals("@next")?1:-1),0,contentPages-1);return;
        }
        if(route.command().equals("@search")){
            closeNavigation();
            if(kind==MenuRules.Kind.SHOP){setShopSearch(true);return;}
            search.active=search.visible=true;search.setFocused(true);return;
        }
        if(route.command().equals("@original")){
            closeNavigation();AuctionBrowser.close();original=true;return;
        }
        if(mc.player==null||mc.player.containerMenu!=menu)return;
        if(route.slot()!=null){
            if(!ItemStack.matches(route.expected(),route.slot().getItem())){openNavigation();return;}
            if(navigating)closeNavigation();activate(route.slot());return;
        }
        var connection=mc.getConnection();
        if(connection==null||!menu.getCarried().isEmpty()||!ServerMenus.eligible())return;
        var node=connection.getCommands().getRoot().getChild(route.command());
        if(node==null||node.getCommand()==null){openNavigation();return;}
        if(navigating)closeNavigation();AuctionBrowser.close();auctionBrowser=null;
        connection.sendCommand(route.command());
    }
    void routeHit(int x,int y,int w,int h,Runnable action,Slot slot){hits.add(new Hit(x,y,w,h,action,slot));}
    private boolean market(){return kind!=null&&(kind.library()||kind.transaction());}
    void libraryLabel(GuiGraphicsExtractor g,String text,int x,int y,int w,float scale,int color){
        RpgSurfaces.clientLabel(g,Component.literal(kiru.swing.i18n.FrenchUI.text(text)),x,y,w,scale,color);
    }
    void libraryTile(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean active,boolean over){
        if(!kiru.swing.web.WebContainers.tile(x,y,w,h,active,over))RpgSurfaces.card(g,x,y,w,h,over,active,menuAccent());
    }
    void directoryFrame(GuiGraphicsExtractor g,int x,int y,int w,int h){
        serverSurface(g,x,y,w,h,0,"",false,0,0,"directory");
    }
    void marketFrame(GuiGraphicsExtractor g,int x,int y,int w,int h){
        serverSurface(g,x,y,w,h,0,"",false,0,0);
    }
    private boolean serverSurface(GuiGraphicsExtractor g,int x,int y,int w,int h,int rail,String title,boolean tabs,int mx,int my){
        return serverSurface(g,x,y,w,h,rail,title,tabs,mx,my,kind==null?"directory":kind.name());
    }
    private boolean serverSurface(GuiGraphicsExtractor g,int x,int y,int w,int h,int rail,String title,boolean tabs,int mx,int my,String type){
        kiru.swing.ui.MenuTransitions.bounds(x,y,w,h);
        g.fill(0,0,g.guiWidth(),g.guiHeight(),UiTheme.alpha(0xff020712,(float)UiOptions.current.dim));
        boolean web=kiru.swing.web.WebContainers.server(g,type,title,x,y,w,h,rail,menuAccent(),tabs,mx,my);
        if(!web)RpgSurfaces.window(g,x,y,w,h,menuAccent(),1);
        return web;
    }
    private void personalHeader(GuiGraphicsExtractor g,MenuRules.Layout l,int mx,int my){
        int x=l.x(),y=l.y(),w=l.width();
        marketFrame(g,x,y,w,l.height());
        libraryTile(g,x+16,y+11,26,26,true,false);
        kiru.swing.ui.ModuleIdentity.draw(g,"objectives",x+21,y+16,16);
        boolean wide=w>=420;
        int actions=x+w-(wide?201:111);
        libraryLabel(g,kind.title,x+49,y+16,actions-x-54,1.48f,UiTheme.TEXT);
        if(wide)button(g,actions,y+13,84,21,"Vue originale",()->{AuctionBrowser.close();original=true;search.setFocused(false);},mx,my);
        button(g,x+w-111,y+13,65,21,"Navigation",this::openNavigation,mx,my);
        button(g,x+w-36,y+13,22,21,"×",close,mx,my);
        if(auctionBrowser==null){
            small(g,"Cliquez sur l’icône d’un objet pour lire son annonce.",x+16,y+44,w-32);
        }else{
            var message=RpgSurfaces.clientComponent(Component.literal(auctionBrowser.status()));
            var lines=mc.font.split(message,w-32);
            for(int i=0;i<Math.min(lines.size(),2);i++)
                g.text(mc.font,lines.get(i),x+16,y+40+i*(mc.font.lineHeight+1),UiTheme.MUTED,false);
        }
    }

    private void marketHeader(GuiGraphicsExtractor g,MenuRules.Layout l,int mx,int my){
        int x=l.x(),y=l.y(),w=l.width(),h=l.height(),rail=l.rail(),cx=x+rail;
        var ui=UiOptions.current;
        boolean web=serverSurface(g,x,y,w,h,rail,kind==MenuRules.Kind.SHOP&&rail==0&&shopSearch?"":kiru.swing.i18n.FrenchUI.text(kind.title),true,mx,my);
        int bar=kiru.swing.web.WebContainers.barHeight(y,w);
        boolean tabs=web&&bar>0&&w>=392;
        if(tabs){
            int ty=y-(bar+17)/2;
            hits.add(new Hit(x+w/2-114,ty,72,17,()->follow(new Route("","",null,ItemStack.EMPTY,"@search",Group.CLIENT)),null));
            hits.add(new Hit(x+w/2-36,ty,72,17,this::openNavigation,null));
            hits.add(new Hit(x+w/2+42,ty,72,17,()->{AuctionBrowser.close();original=true;search.setFocused(false);},null));
            hits.add(new Hit(x+w-27,ty,17,17,close,null));
        }
        if(rail>0){
            int accent=menuAccent();
            if(!web)g.fill(x+2,y+2,cx,y+h-2,UiTheme.alpha(ui.tint(ClientSkin.PANEL),(float)ui.opacity));
            if(!web)RpgSurfaces.landscape(g,x+2,y+2,rail-3,h-4,.52f*(float)ui.opacity);
            if(!web)g.fill(cx-1,y+2,cx,y+h-2,ui.line());
            if(!web)kiru.swing.ui.ModuleIdentity.draw(g,menuIdentity(),x+13,y+15,24);
            if(!web)libraryLabel(g,ClientBrand.name().toUpperCase(java.util.Locale.ROOT),x+45,y+13,rail-51,1.28f,ui.text());
            if(!web)libraryLabel(g,"SERVEUR",x+45,y+29,rail-51,.82f,accent);
            if(!web)RpgSurfaces.rule(g,x+10,y+48,rail-20,accent);
            if(kind!=MenuRules.Kind.SHOP&&kind!=MenuRules.Kind.AUTOSELL&&kind!=MenuRules.Kind.ORES&&kind!=MenuRules.Kind.PRESTIGE&&kind!=MenuRules.Kind.BALTOP){
                libraryTile(g,x+8,y+59,rail-16,26,true,false);
                kiru.swing.ui.ModuleIdentity.draw(g,menuIdentity(),x+14,y+64,15);
                libraryLabel(g,kind.title,x+33,y+66,rail-44,.96f,ui.text());
            }
            if(kind!=MenuRules.Kind.SHOP&&kind!=MenuRules.Kind.AUTOSELL&&kind!=MenuRules.Kind.ORES&&kind!=MenuRules.Kind.PRESTIGE)shortcuts(g,l,y+(kind.auction()||kind==MenuRules.Kind.BALTOP?128:92),mx,my);
            var back=nativeEntries("").stream().filter(this::isServerBack).findFirst();
            if(tabs){
                var destination=back.isPresent()?back:nativeEntries("").stream().filter(this::navigation)
                    .filter(slot->MenuRules.title(slot.getItem().getHoverName().getString())!=null).findFirst();
                if(destination.isPresent()){
                    var route=slotRoute(destination.get());
                    button(g,x+9,y+16,rail-18,24,back.isPresent()?"‹ Retour serveur":route.label(),()->follow(route),mx,my);
                }else{
                    button(g,x+9,y+16,rail-18,24,"Tous les menus",this::openNavigation,mx,my);
                }
            }else if(back.isPresent() && (kind!=MenuRules.Kind.SHOP || h>=308)){
                var route=slotRoute(back.get());
                button(g,x+9,y+h-79,rail-18,20,"‹ Retour serveur",()->follow(route),mx,my);
            }
            if(!tabs)button(g,x+9,y+h-55,rail-18,20,"Navigation  ·  F7",this::openNavigation,mx,my);
            if(!tabs)button(g,x+9,y+h-31,rail-18,20,"Vue originale",()->{AuctionBrowser.close();original=true;search.setFocused(false);},mx,my);
        }else{
            if(!tabs)button(g,x+w-111,y+12,65,20,"Navigation",this::openNavigation,mx,my);
        }
        if(!tabs&&rail==0&&kind==MenuRules.Kind.SHOP&&w>=420&&!shopSearch)
            button(g,x+w-225,y+12,75,20,"Vue originale",()->{original=true;search.setFocused(false);},mx,my);
        int titleWidth=w-rail-(rail>0?70:135);
        if(kind==MenuRules.Kind.SHOP){
            titleWidth=rail>0?w-rail-92-(shopSearch?Math.min(150,(w-rail)/3):0):w-162;
        }
        if(!web&&(kind!=MenuRules.Kind.SHOP||rail>0||!shopSearch))
            libraryLabel(g,kind.title,cx+16,y+12,titleWidth,1.65f,ui.text());
        if(kind==MenuRules.Kind.UPGRADES&&mc.player!=null&&!mc.player.getMainHandItem().isEmpty()){
            var held=mc.player.getMainHandItem();var name=held.getHoverName();
            if(!held.has(DataComponents.CUSTOM_NAME))name=kiru.swing.i18n.FrenchItemNames.localize(name);
            RpgSurfaces.clientLabel(g,name,cx+16,y+33,titleWidth,.94f,ui.muted());
        }else if(kind.auction()&&auctionBrowser!=null){
            var message=RpgSurfaces.clientComponent(Component.literal(auctionBrowser.status()));
            var lines=mc.font.split(message,w-rail-32);
            for(int i=0;i<Math.min(lines.size(),2);i++)
                g.text(mc.font,lines.get(i),cx+16,y+33+i*(mc.font.lineHeight+1),ui.muted(),false);
        }else if(kind==MenuRules.Kind.ORES){
            libraryLabel(g,"Flèches · Choisir un minerai     Espace · Lire sa fiche",cx+16,y+33,w-rail-32,.94f,ui.muted());
        }else if(kind==MenuRules.Kind.AUTOSELL){
            var focus=autosellGrid.focused();
            String subtitle="Flèches · Choisir une règle     Espace · Lire sa fiche";
            if(focus!=null&&!focus.getItem().isEmpty()){
                var rule=autosellRule(focus.getItem());
                subtitle=ruleAction(rule)+" (Entrée) · Lire la fiche (Espace)";
            }
            libraryLabel(g,subtitle,cx+16,y+33,w-rail-32,.94f,ui.muted());
        }else if(kind==MenuRules.Kind.BALTOP){
            var source=MenuRules.sourcePage(title);
            if(rail>0)libraryLabel(g,source.isEmpty()?kind.subtitle:"Page du serveur · "+source,cx+16,y+33,titleWidth,.94f,ui.muted());
        }else if(kind!=MenuRules.Kind.PRESTIGE)libraryLabel(g,kind==MenuRules.Kind.SHOP?kiru.swing.hud.ServerCounters.wallet():kind.subtitle,cx+16,y+33,titleWidth,.94f,ui.muted());
        if(kind==MenuRules.Kind.SHOP){
            int sx=tabs?x+w-35:rail>0?x+w-61:x+w-138;
            boolean over=inside(mx,my,sx-3,y+10,22,25);
            libraryTile(g,sx-3,y+10,22,25,shopSearch,over);
            if(shopSearch)UiTheme.icon(g,"nav_close",sx,y+15,16,ui.text());
            else kiru.swing.ui.ModuleIdentity.draw(g,"zoom",sx,y+15,16);
            if(over)g.setTooltipForNextFrame(Component.literal(shopSearch?"Fermer la recherche":"Rechercher dans la boutique · Ctrl + F"),mx,my);
            hits.add(new Hit(sx-3,y+10,22,25,()->setShopSearch(!shopSearch),null));
        }
        if(!tabs)button(g,x+w-36,y+10,22,22,"×",close,mx,my);
    }
    private void setShopSearch(boolean open){
        shopSearch=open;search.visible=open;search.active=open;search.setFocused(open);
        if(open)search.setHint(menuSearchHint());
        else search.setValue("");
    }
    private boolean shopKey(int key){
        if(layout==null||shopProducts.isEmpty()||!MenuRules.normalize(search.getValue()).equals(lastQuery))return false;
        if(search.isFocused()){
            if(key!=InputConstants.KEY_DOWN)return false;
            search.setFocused(false);
            selectProduct(shopProducts.getFirst());
            page=listScroll.revealItem(0);
            return true;
        }
        int index=-1;
        for(int i=0;i<shopProducts.size();i++)if(shopProducts.get(i).index==shopSlot){index=i;break;}
        if(key==InputConstants.KEY_RETURN||key==InputConstants.KEY_NUMPADENTER||key==InputConstants.KEY_SPACE){
            if(heldShopAction!=-1)return true;
            heldShopAction=key;
            if(index>=0){
                if(key==InputConstants.KEY_SPACE)showProduct(true);
                else{mouseButton=0;modifiers=0;openProduct(shopProducts.get(index));}
            }
            return true;
        }
        int next=switch(key){
            case InputConstants.KEY_LEFT -> index-1;
            case InputConstants.KEY_RIGHT -> index+1;
            case InputConstants.KEY_UP -> index-layout.columns();
            case InputConstants.KEY_DOWN -> index<0?0:index+layout.columns();
            case InputConstants.KEY_HOME -> 0;
            case InputConstants.KEY_END -> shopProducts.size()-1;
            default -> Integer.MIN_VALUE;
        };
        if(next==Integer.MIN_VALUE)return false;
        next=Math.clamp(next,0,shopProducts.size()-1);
        selectProduct(shopProducts.get(next));
        page=listScroll.revealItem(next);
        return true;
    }
    private void selectProduct(Slot slot){
        shopSlot=slot.index;shopSelection=slot.getItem().copy();
    }
    private String productAction(){
        String price=listingPrice(shopSelection);
        return price.equals("Prix non indiqué")?"Ouvrir":"Acheter · "+price.replaceFirst("(?i)^prix *: *","");
    }
    private void showProduct(boolean open){
        if(open&&(shopSlot<0||shopSelection.isEmpty()))return;
        readingProduct=open;detailScroll=0;search.setFocused(false);hits.clear();
        kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());
    }
    private void inspectCatalogueItem(Slot slot){
        if(slot==null||!slot.hasItem())return;
        if(kind==MenuRules.Kind.ORES){oreGrid.focus(slot);selected=slot.index;holdOreFocus=true;}
        else autosellGrid.focus(slot);
        inspectedSlot=slot;inspectedStack=slot.getItem().copy();detailScroll=0;
        search.setFocused(false);hits.clear();kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());
    }
    private void closeItemSheet(){
        if(inspectedSlot!=null&&kind==MenuRules.Kind.ORES)holdOreFocus=true;
        inspectedSlot=null;inspectedStack=ItemStack.EMPTY;showProduct(false);
    }
    private boolean productKey(int key){
        switch(key){
            case InputConstants.KEY_ESCAPE -> closeItemSheet();
            case InputConstants.KEY_SPACE -> {
                if(inspectedSlot!=null&&heldShopAction==-1){heldShopAction=key;closeItemSheet();}
            }
            case InputConstants.KEY_UP -> detailScroll=Math.max(0,detailScroll-1);
            case InputConstants.KEY_DOWN -> {if(detailScroll<Integer.MAX_VALUE)detailScroll++;}
            case InputConstants.KEY_HOME -> detailScroll=0;
            case InputConstants.KEY_END -> detailScroll=Integer.MAX_VALUE;
            case InputConstants.KEY_RETURN,InputConstants.KEY_NUMPADENTER -> {
                if(heldShopAction==-1){heldShopAction=key;useReadProduct();}
            }
        }
        return true;
    }
    private void useReadProduct(){
        if(inspectedSlot!=null){
            if(mc.player!=null&&mc.player.containerMenu==menu&&ItemStack.matches(inspectedStack,inspectedSlot.getItem())){
                mouseButton=0;modifiers=0;activate(inspectedSlot);
            }
            return;
        }
        if(!readingProduct)return;
        mouseButton=0;modifiers=0;openProduct(menu.getSlot(shopSlot));
    }
    private void itemSheet(GuiGraphicsExtractor g,int width,int height,int mx,int my){
        int w=Math.min(375,width-16),h=Math.min(228,height-16),x=(width-w)/2,y=(height-h)/2;
        int left=x+14,inner=w-28;
        boolean ore=kind==MenuRules.Kind.ORES,rule=kind==MenuRules.Kind.AUTOSELL;
        var stack=inspectedSlot==null?shopSelection:inspectedStack;
        marketFrame(g,x,y,w,h);
        libraryLabel(g,ore?"Guide des minerais  /  Fiche":rule?"Vente automatique  /  Règle":"Boutique  /  Fiche article",left,y+17,inner-83,1.03f,UiOptions.current.muted());
        button(g,x+w-86,y+9,72,23,ore?"‹ Guide":rule?"‹ Règles":"‹ Boutique",this::closeItemSheet,mx,my);
        libraryTile(g,left,y+40,inner,51,false,false);
        item(g,stack,left+9,y+49,2f);
        int nameWidth=inner-58;
        var title=RpgSurfaces.clientComponent(stack.getHoverName());
        var wrapped=mc.font.split(title,nameWidth);
        int nameY=y+(wrapped.size()==1?50:44);
        for(int i=0;i<Math.min(2,wrapped.size());i++)
            g.text(mc.font,wrapped.get(i),left+49,nameY+i*11,UiOptions.current.text(),false);
        String context="Quantité · "+stack.getCount();
        if(ore){
            var info=oreInfo(stack);
            context=java.util.stream.Stream.of(info.world(),info.rarity()).filter(s->!s.isBlank()).collect(java.util.stream.Collectors.joining(" · "));
        }else if(rule){
            var sale=autosellRule(stack);
            context=switch(sale.state()){case ENABLED->"Vente activée";case DISABLED->"Vente désactivée";case UNKNOWN->"État non indiqué";};
            if(!sale.price().isEmpty())context+=" · "+sale.price();
        }
        small(g,context,left+49,y+75,nameWidth);
        var tooltip=Screen.getTooltipFromItem(mc,stack);
        int bodyY=y+117,bottom=y+h-37;
        small(g,"Informations du serveur",left,y+99,inner);
        boolean more=false;
        if(tooltip.size()==1&&wrapped.size()<=2)small(g,"Aucune description supplémentaire.",left,bodyY,inner);
        else more=drawLore(g,tooltip,RpgSurfaces.accent(stack),x,w,bodyY,bottom,wrapped.size()>2?0:1);
        RpgSurfaces.rule(g,left,bottom+1,inner,UiOptions.current.accentColor());
        int footer=y+h-29;
        boolean available=ItemStack.matches(stack,(inspectedSlot!=null?inspectedSlot:menu.getSlot(shopSlot)).getItem());
        if(available)button(g,x+w/2,footer,w/2-14,21,ore?"Ouvrir sur le serveur":rule?ruleAction(autosellRule(stack)):productAction(),this::useReadProduct,mx,my,true);
        else small(g,ore?"Minerai actualisé":rule?"Règle actualisée":"Article actualisé",x+w/2,footer+6,w/2-14);
        small(g,more?"↑ ↓ Défiler  ·  Échap retour":"Échap · Retour",left,footer+6,inner/2-4);
    }
    private void openProduct(Slot slot){
        if(mc.player!=null&&mc.player.containerMenu==menu&&slot.index==shopSlot&&ItemStack.matches(shopSelection,slot.getItem()))activate(slot);
    }
    private void shopTabs(GuiGraphicsExtractor g,MenuRules.Layout l,int mx,int my,List<Slot> all){
        var icons=new java.util.LinkedHashMap<String,ItemStack>();
        var totals=new java.util.LinkedHashMap<String,Integer>();
        icons.put("Tous",ItemStack.EMPTY);
        int total=0;
        for(var slot:all){
            if(navigation(slot))continue;
            String group=shopGroup(slot.getItem());
            icons.putIfAbsent(group,slot.getItem());
            totals.merge(group,1,Integer::sum);
            total++;
        }
        totals.put("Tous",total);
        if(!icons.containsKey(shopFilter))shopFilter="Tous";
        boolean rail=l.rail()>0;
        int count=Math.max(1,icons.size()),gap=5,width=rail?l.rail()-20:(l.width()-32-gap*(count-1))/count;
        int x=l.x()+(rail?10:16),y=l.y()+56;
        if(rail){
            small(g,"Rayons",x,y+5,width);
            y+=22;

        }
        int step=rail?Math.min(32,(l.height()-85-78)/count):32;
        int tabHeight=step-4;
        String current=search.getValue().isBlank()?shopFilter:"Tous";
        for(var tab:icons.entrySet()){
            String name=tab.getKey();
            libraryTile(g,x,y,width,tabHeight,name.equals(current),inside(mx,my,x,y,width,tabHeight));
            int icon=width>=75?17:0,mid=y+tabHeight/2;
            if(icon>0){
                if(tab.getValue().isEmpty())UiTheme.icon(g,"nav_grid",x+8,mid-8,16,UiTheme.TEXT);
                else item(g,tab.getValue(),x+8,mid-8,1);
            }
            int counter=rail?26:0;
            label(g,name,x+7+icon,mid-5,width-13-icon-counter,1f,UiTheme.TEXT,true);
            if(rail)libraryLabel(g,Integer.toString(totals.get(name)),x+width-counter,mid-4,counter-3,.9f,UiOptions.current.muted());
            hits.add(new Hit(x,y,width,tabHeight,()->{shopFilter=name;beforeSearch=null;search.setValue("");page=0;listScroll.reset();firstShopPage=true;},null));
            if(rail)y+=step;else x+=width+gap;
        }
        if(rail)shortcuts(g,l,y+4,mx,my);
    }
    private void card(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my){
        boolean hover=inside(mx,my,x,y,w,h);ItemStack stack=slot.getItem();
        if(kind==MenuRules.Kind.SHOP){
            boolean picked=slot.index==shopSlot && ItemStack.matches(shopSelection,stack);
            String price=listingPrice(stack).replaceFirst("(?i)^prix *: *","");
            boolean gallery=h>=77;
            String cost=price.equals("Prix non indiqué")?"Prix —":price;
            if(gallery&&kiru.swing.web.WebContainers.catalogue(x,y,w,h,picked,hover,stack.getHoverName().getString(),
                    "Détails",cost,price.equals("Prix non indiqué")?"neutral":"positive")){
                int size=Math.min(34,h-55);
                item(g,stack,x+(w-size)/2,y+(h-50-size)/2,size/16f);
                var expected=stack.copy();
                hits.add(new Hit(x,y,w,h-34,()->{
                    if(!ItemStack.isSameItemSameComponents(expected,slot.getItem()))return;
                    if(mouseButton!=0||kiru.swing.compat.NativeInput.shift(modifiers)){
                        if(ItemStack.matches(expected,slot.getItem()))activate(slot);
                    }
                    else selectProduct(slot);
                },slot));
                hits.add(new Hit(x,y+h-34,w,16,()->{
                    if(ItemStack.isSameItemSameComponents(expected,slot.getItem())){selectProduct(slot);showProduct(true);}
                },null));
                hits.add(new Hit(x,y+h-18,w,18,()->{
                    if(ItemStack.isSameItemSameComponents(expected,slot.getItem()))selectProduct(slot);
                },null));
                hover(g,slot,hover,mx,my);return;
            }
            libraryTile(g,x,y,w,h,picked,hover);
            int size=gallery?Math.min(38,h-51):Math.min(18,h-10);
            int iconX=gallery?x+(w-size)/2:x+6;
            int iconY=gallery?y+(h-40-size)/2:y+(h-size)/2;
            if(gallery){
                int key=menuAccent();
                g.fillGradient(x+2,y+2,x+w-2,y+h-39,UiTheme.alpha(key,picked?.18f:.07f),UiTheme.alpha(key,0));
                g.fill(x+1,y+h-19,x+w-1,y+h-18,UiOptions.current.line());
            }
            g.pose().pushMatrix();
            try{
                g.pose().translate(iconX,iconY);
                g.pose().scale(size/16f,size/16f);
                g.item(stack,0,0);
                g.itemDecorations(mc.font,stack,0,0);
            }finally{g.pose().popMatrix();}
            if(gallery){
                var title=cardTitle(stack.getHoverName(),w-12,1f);
                int ty=y+h-29-title.size()*mc.font.lineHeight/2;
                for(var line:title){
                    g.text(mc.font,net.minecraft.locale.Language.getInstance().getVisualOrder(line),x+(w-mc.font.width(line))/2,ty,UiOptions.current.text(),false);
                    ty+=mc.font.lineHeight;
                }
                int offset=Math.max(6,(w-mc.font.width(RpgSurfaces.clientComponent(Component.literal(cost))))/2);
                libraryLabel(g,cost,x+offset,y+h-14,w-offset-5,1f,price.equals("Prix non indiqué")?UiOptions.current.muted():UiOptions.current.accentColor());
            }else{
                int textX=x+size+11,textWidth=w-size-16;
                int priceY=y+h-12;
                drawCardTitle(g,stack.getHoverName(),textX,y+2,textWidth,priceY-y-4,.88f);
                small(g,cost,textX,priceY,textWidth);
            }
            hits.add(new Hit(x,y,w,h,()->{
                if(mouseButton!=0||kiru.swing.compat.NativeInput.shift(modifiers)){activate(slot);return;}
                selectProduct(slot);
            },slot));
            hover(g,slot,hover,mx,my);return;
        }
        RpgSurfaces.card(g,x,y,w,h,hover,selected==slot.index,RpgSurfaces.accent(stack));
        if(kind==MenuRules.Kind.SHOP)item(g,stack,x+(w-38)/2,y+8,2.4f);
        else item(g,stack,x+16,y+12,1.8f);
        if(kind==MenuRules.Kind.SERVERS){
            styled(g,stack.getHoverName(),x+56,y+15,w-66,1f);small(g,summary(stack),x+12,y+51,w-24);
        }else{
            if(kind==MenuRules.Kind.SHOP)styled(g,stack.getHoverName(),x+12,y+55,w-24,.9f);
            else styled(g,stack.getHoverName(),x+56,y+15,w-66,.9f);
            g.fill(x+12,y+h-24,x+w-12,y+h-23,UiTheme.LINE);
            small(g,summary(stack),x+12,y+h-16,w-24);
        }
        hits.add(new Hit(x,y,w,h,()->activate(slot),slot));hover(g,slot,hover,mx,my);
    }
    /** The face inspects the live item. Only the labelled bottom strip takes the server action. */
    private void catalogueTile(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my,boolean ruleTile){
        var stack=slot.getItem();
        var expected=stack.copy();
        var grid=ruleTile?autosellGrid:oreGrid;
        boolean over=inside(mx,my,x,y,w,h),action=inside(mx,my,x,y+h-18,w,18);
        if(over&&(ruleTile||!holdOreFocus))grid.focus(slot);
        var rule=ruleTile?autosellRule(stack):null;
        String detail=ruleTile?rule.price():oreInfo(stack).rarity();
        if(detail.isBlank())detail="Fiche";
        String command=ruleTile?ruleAction(rule):"Ouvrir";
        int fill=!ruleTile||rule.opensSettings()||rule.state()==AutosellRules.State.UNKNOWN?0xff416bb2:
            rule.state()==AutosellRules.State.ENABLED?0xffa3404d:0xff228854;
        String tone=fill==0xff416bb2?"neutral":fill==0xff228854?"positive":"negative";
        if(kiru.swing.web.WebContainers.catalogue(x,y,w,h,grid.focused()==slot,over,
                stack.getHoverName().getString(),detail,command,tone)){
            int icon=Math.min(34,h-55);
            item(g,stack,x+(w-icon)/2,y+(h-50-icon)/2,icon/16f);
        }else{
            libraryTile(g,x,y,w,h,grid.focused()==slot,over);
            int size=Math.min(36,h-53);
            item(g,stack,x+(w-size)/2,y+(h-49-size)/2,size/16f);
            var title=cardTitle(stack.getHoverName(),w-12,1f);
            int ty=y+h-37-title.size()*mc.font.lineHeight/2;
            for(var line:title){
                g.text(mc.font,net.minecraft.locale.Language.getInstance().getVisualOrder(line),x+(w-mc.font.width(line))/2,ty,UiOptions.current.text(),false);
                ty+=mc.font.lineHeight;
            }
            g.fill(x+1,y+h-29,x+w-1,y+h-18,0x24ffffff);
            g.fill(x+1,y+h-18,x+w-1,y+h-2,UiTheme.alpha(fill,action?1:.85f));
            centeredCaption(g,detail,x,y+h-28,w,.82f,UiTheme.TEXT);
            centeredCaption(g,command.toUpperCase(java.util.Locale.ROOT),x,y+h-14,w,.9f,0xffffffff);
        }
        hits.add(new Hit(x,y+h-18,w,18,()->{
            if(ItemStack.matches(expected,slot.getItem())){grid.focus(slot);activate(slot);}
        },slot));
        hits.add(new Hit(x,y,w,h-18,()->{
            if(ItemStack.matches(expected,slot.getItem()))inspectCatalogueItem(slot);
        },null));
        if(over&&!action)g.setTooltipForNextFrame(Component.literal("Lire la fiche · Espace"),mx,my);
    }
    void centeredCaption(GuiGraphicsExtractor g,String text,int x,int y,int w,float scale,int color){
        int width=mc.font.width(RpgSurfaces.clientComponent(Component.literal(text)));
        int inset=Math.max(5,(w-Math.round(width*scale))/2);
        RpgSurfaces.clientLabel(g,Component.literal(text),x+inset,y,w-inset-3,scale,color);
    }
    private void ore(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my){
        if(h>=78){catalogueTile(g,slot,x,y,w,h,mx,my,false);return;}
        boolean over=inside(mx,my,x,y,w,h);ItemStack stack=slot.getItem();int rarity=RarityOutlines.color(stack);
        libraryTile(g,x,y,w,h,selected==slot.index,over);
        int inset=6,iconSize=h>=36?16:12,iconY=y+2;
        int iconHitHeight=Math.max(iconSize+4,h/2+1);
        boolean lens=inside(mx,my,x+2,y,iconSize+8,iconHitHeight);
        if(lens){
            libraryTile(g,x+3,y+1,iconSize+6,iconSize+3,true,true);
            kiru.swing.ui.ModuleIdentity.draw(g,"zoom",x+inset,iconY,iconSize);
            g.setTooltipForNextFrame(Component.literal("Lire la fiche · Espace"),mx,my);
        }else item(g,stack,x+inset,iconY,iconSize/16f);
        String grade=oreInfo(stack).rarity();
        if(!grade.isEmpty()){
            int gx=x+inset+iconSize+4,gy=iconY+iconSize/2-4;
            if(rarity!=0){
                UiTheme.roundedRaw(g,gx,gy+2,4,4,0xff000000|rarity,2);
                gx+=7;
            }
            libraryLabel(g,grade,gx,gy,x+w-inset-gx,.8f,UiOptions.current.muted());
        }
        float scale=h>=36?.88f:.8f;
        int titleTop=iconY+iconSize+1;
        drawCardTitle(g,stack.getHoverName(),x+inset,titleTop,w-2*inset,y+h-2-titleTop,scale);
        var displayed=stack.copy();
        hits.add(new Hit(x,y,w,h,()->{if(ItemStack.matches(displayed,slot.getItem()))activate(slot);},slot));
        hover(g,slot,over&&!holdOreFocus&&!lens,mx,my);
        if(over&&!holdOreFocus)oreGrid.focus(slot);
        hits.add(new Hit(x+2,y,iconSize+8,iconHitHeight,()->{
            if(!ItemStack.matches(displayed,slot.getItem()))return;
            if(mouseButton!=0||kiru.swing.compat.NativeInput.shift(modifiers))activate(slot);
            else inspectCatalogueItem(slot);
        },null));
    }
    private void drawCardTitle(GuiGraphicsExtractor g,Component name,int x,int y,int width,int height,float scale){
        var title=cardTitle(name,width,scale);
        int top=y+Math.max(0,(height-Math.round(title.size()*mc.font.lineHeight*scale))/2);
        g.pose().pushMatrix();g.pose().translate(x,top);g.pose().scale(scale,scale);
        for(int i=0;i<title.size();i++)
            g.text(mc.font,net.minecraft.locale.Language.getInstance().getVisualOrder(title.get(i)),0,i*mc.font.lineHeight,UiOptions.current.text(),false);
        g.pose().popMatrix();
    }
    private List<FormattedText> cardTitle(Component name,int available,float scale){
        int width=Math.max(1,(int)(available/scale));
        var styled=RpgSurfaces.clientComponent(name);
        var lines=mc.font.getSplitter().splitLines(styled,width,Style.EMPTY);
        if(lines.size()<=2)return lines;
        var end=RpgSurfaces.clientComponent(Component.literal("…"));
        var second=mc.font.substrByWidth(lines.get(1),Math.max(0,width-mc.font.width(end)));
        return List.of(lines.getFirst(),FormattedText.composite(second,end));
    }
    private AutosellRules.Rule autosellRule(ItemStack stack){
        var lore=stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY);
        return autosellByLore.computeIfAbsent(lore,value->AutosellRules.read(value.lines().stream().map(Component::getString).toList()));
    }
    private void autosellFilters(GuiGraphicsExtractor g,MenuRules.Layout l,List<Slot> rules,int mx,int my){
        int enabled=0,disabled=0;
        for(var slot:rules){
            switch(autosellRule(slot.getItem()).state()){
                case ENABLED -> enabled++;
                case DISABLED -> disabled++;
                default -> {}
            }
        }
        boolean rail=l.rail()>0;
        int left=rail?l.x()+10:l.bodyX(),top=l.y()+(rail?74:90);
        int unknown=rules.size()-enabled-disabled;
        int filters=unknown>0||autosellFilter==AutosellRules.State.UNKNOWN?4:3;
        String[] names={"Toutes","Activées","Désactivées","Sans état"};
        int[] counts={rules.size(),enabled,disabled,unknown};
        AutosellRules.State[] states={null,AutosellRules.State.ENABLED,AutosellRules.State.DISABLED,AutosellRules.State.UNKNOWN};
        int[] textWidths=new int[filters];
        int space=l.bodyWidth()-4*(filters-1);
        if(rail)small(g,"Règles de vente",left+3,top-16,l.rail()-26);
        else for(int i=0;i<filters;i++){
            var label=Component.literal(names[i]+"  "+counts[i]);
            textWidths[i]=(int)Math.ceil(mc.font.width(RpgSurfaces.clientComponent(label))*.84f);
            space-=textWidths[i];
        }
        for(int i=0;i<filters;i++){
            int pad=space/(filters-i),width=rail?l.rail()-20:textWidths[i]+pad;
            autosellFilterButton(g,left,top+(rail?25*i:0),width,names[i],counts[i],states[i],rail,mx,my);
            if(!rail){left+=width+4;space-=pad;}
        }
        if(rail)shortcuts(g,l,top+filters*25+4,mx,my);
    }
    private void autosellFilterButton(GuiGraphicsExtractor g,int x,int y,int width,String label,int count,AutosellRules.State filter,boolean rail,int mx,int my){
        libraryTile(g,x,y,width,21,filter==autosellFilter,inside(mx,my,x,y,width,21));
        if(!rail){
            String text=label+"  "+count;
            int textWidth=(int)Math.ceil(mc.font.width(RpgSurfaces.clientComponent(Component.literal(text)))*.84f);
            int inset=Math.max(1,(width-textWidth)/2);
            libraryLabel(g,text,x+inset,y+6,width-inset,.84f,UiTheme.TEXT);
        }
        else{
            libraryLabel(g,label,x+8,y+6,width-34,.94f,UiTheme.TEXT);
            libraryLabel(g,Integer.toString(count),x+width-22,y+6,19,.9f,UiTheme.MUTED);
        }
        hits.add(new Hit(x,y,width,21,()->autosellFilter=filter,null));
    }
    private boolean autosellKey(int key){
        if(key==heldShopAction)return true;
        if(key==InputConstants.KEY_SPACE&&!search.isFocused()&&MenuRules.normalize(search.getValue()).equals(lastQuery)){
            heldShopAction=key;inspectCatalogueItem(autosellGrid.focused());return true;
        }
        return catalogueKey(autosellGrid,key);
    }
    private boolean oreKey(int key){
        if(key==heldShopAction)return true;
        if(key==InputConstants.KEY_ESCAPE&&search.isFocused()&&!search.getValue().isEmpty()){
            search.setValue("");return true;
        }
        if(!MenuRules.normalize(search.getValue()).equals(lastQuery))return false;
        if(key==InputConstants.KEY_SPACE&&!search.isFocused()){
            heldShopAction=key;inspectCatalogueItem(oreGrid.focused());return true;
        }
        if(!catalogueKey(oreGrid,key))return false;
        holdOreFocus=true;
        if(oreGrid.focused()!=null&&selected!=oreGrid.focused().index){selected=oreGrid.focused().index;detailScroll=0;}
        return true;
    }
    private boolean catalogueKey(CatalogueGrid<?> grid,int key){
        if(key==heldRuleKey)return true;
        boolean fromSearch=search.isFocused();
        if(layout==null||fromSearch&&key!=InputConstants.KEY_DOWN)return false;
        int size=grid.size(),index=grid.focusedIndex();
        if(size==0)return false;
        int first=Math.min(size-1,listScroll.position().firstItem());
        int next=switch(key){
            case InputConstants.KEY_HOME -> 0;
            case InputConstants.KEY_END -> size-1;
            case InputConstants.KEY_LEFT -> index<0?first:index-1;
            case InputConstants.KEY_RIGHT -> index<0?first:index+1;
            case InputConstants.KEY_UP -> index<0?first:index-layout.columns();
            case InputConstants.KEY_DOWN -> fromSearch||index<0?first:index+layout.columns();
            case InputConstants.KEY_RETURN,InputConstants.KEY_NUMPADENTER -> {
                heldRuleKey=key;
                if(index>=0){
                    mouseButton=0;modifiers=0;
                    if(mc.player!=null&&mc.player.containerMenu==menu)
                        for(var hit:hits)if(hit.slot==grid.focused()){hit.action.run();break;}
                }
                yield index<0?first:index;
            }
            default -> Integer.MIN_VALUE;
        };
        if(next==Integer.MIN_VALUE)return false;
        next=Math.clamp(next,0,size-1);
        search.setFocused(false);grid.choose(next);page=listScroll.revealItem(next);
        return true;
    }
    private static String ruleAction(AutosellRules.Rule rule){
        if(rule.opensSettings()||rule.state()==AutosellRules.State.UNKNOWN)return "Configurer";
        return rule.state()==AutosellRules.State.ENABLED?"Désactiver la vente":"Activer la vente";
    }
    private void managementRow(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my){
        if(h>=78){catalogueTile(g,slot,x,y,w,h,mx,my,true);return;}
        boolean over=inside(mx,my,x,y,w,h);
        ItemStack stack=slot.getItem();
        libraryTile(g,x,y,w,h,slot==autosellGrid.focused(),over);
        int icon=Math.min(23,h-8),iy=y+(h-icon)/2;
        UiTheme.roundedRaw(g,x+5,iy,icon,icon,UiOptions.current.tint(ClientSkin.RAISED),5);
        boolean inspecting=inside(mx,my,x+5,iy,icon,icon);
        if(inspecting)kiru.swing.ui.ModuleIdentity.draw(g,"zoom",x+8,iy+3,icon-6);
        else item(g,stack,x+8,iy+3,(icon-6)/16f);
        var rule=autosellRule(stack);
        int tx=x+icon+10,infoY=y+h-12,controlX=x+w-24;
        drawCardTitle(g,stack.getHoverName(),tx,y+2,x+w-tx-5,infoY-y-4,.88f);
        String state=switch(rule.state()){case ENABLED->"Activée";case DISABLED->"Désactivée";case UNKNOWN->"Configurer";};
        int infoWidth=controlX-tx-3;
        String info=rule.price().isEmpty()?state:rule.price()+" · "+state;
        if(!rule.price().isEmpty()&&mc.font.width(RpgSurfaces.clientComponent(Component.literal(info)))*.9f>infoWidth)
            info=rule.price();
        small(g,info,tx,infoY,infoWidth);
        if(rule.state()==AutosellRules.State.UNKNOWN||rule.opensSettings()){
            libraryLabel(g,"›",controlX+7,infoY-1,12,1f,UiTheme.MUTED);
        }else{
            var ui=UiOptions.current;
            boolean enabled=rule.state()==AutosellRules.State.ENABLED;
            UiTheme.roundedRaw(g,controlX,infoY,18,9,enabled?ui.accentColor():ui.line(),4);
            UiTheme.roundedRaw(g,controlX+(enabled?10:1),infoY+1,7,7,ui.text(),3);
        }
        var expected=stack.copy();
        hits.add(new Hit(x,y,w,h,()->{if(ItemStack.matches(expected,slot.getItem())){autosellGrid.focus(slot);activate(slot);}},slot));
        hits.add(new Hit(x+5,iy,icon,icon,()->{
            if(!ItemStack.matches(expected,slot.getItem()))return;
            if(mouseButton!=0||kiru.swing.compat.NativeInput.shift(modifiers)){autosellGrid.focus(slot);activate(slot);}
            else inspectCatalogueItem(slot);
        },null));
        if(inspecting)g.setTooltipForNextFrame(Component.literal("Lire la règle · Espace"),mx,my);
        else hover(g,slot,over,mx,my);
    }
    private void personalListing(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my){
        ItemStack stack=slot.getItem();boolean over=inside(mx,my,x,y,w,h);
        var terms=auctionTerms(stack);
        libraryTile(g,x,y,w,h,selected==slot.index,over);
        String price=terms.price().isEmpty()?"Prix —":terms.price();
        int mid=y+h/2;
        boolean showTime=h>=34&&!terms.remaining().isEmpty();
        item(g,stack,x+6,mid-10,1f);
        libraryLabel(g,"×"+stack.getCount(),x+4,mid+7,27,.76f,UiTheme.MUTED);
        int textX=x+32,textWidth=w-38;
        // The icon also opens the read-only sheet. Keep the text column free for long item names.
        boolean inspect=inside(mx,my,x,y,30,h);
        if(inspect){
            libraryTile(g,x+3,mid-13,24,22,true,true);
            kiru.swing.ui.ModuleIdentity.draw(g,"zoom",x+8,mid-10,15);
        }
        styled(g,stack.getHoverName(),textX,mid-(showTime?16:10),textWidth,.94f);
        libraryLabel(g,price,textX,mid+(showTime?-3:3),textWidth,.93f,UiTheme.TEXT);
        if(showTime){
            kiru.swing.ui.ModuleIdentity.draw(g,"session",textX,mid+7,9);
            small(g,terms.remaining(),textX+12,mid+7,textWidth-12);
        }
        var expected=stack.copy();
        hits.add(new Hit(x+30,y,w-30,h,()->{if(AuctionListingIdentity.matches(expected,slot.getItem()))activate(slot);},slot));
        hover(g,slot,over&&!inspect,mx,my);
        hits.add(new Hit(x,y,30,h,()->inspectListing(slot),slot));
        if(inspect)g.setTooltipForNextFrame(Component.literal("Lire l’annonce · Espace"),mx,my);
    }
    private static int auctionPriceWidth(int w){return Math.max(70,w/4);}
    private static int auctionQuantityX(int w){return w-auctionPriceWidth(w)-44;}
    private AuctionRules.Terms auctionTerms(ItemStack stack){
        var lore=stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY);
        return termsByLore.computeIfAbsent(lore,value->AuctionRules.terms(value.lines().stream().map(Component::getString).toList()));
    }
    private void auctionColumns(GuiGraphicsExtractor g,MenuRules.Layout l){
        int x=l.bodyX(),y=l.bodyY()-16,w=l.cardWidth()-26;
        g.fill(x,y-3,x+l.cardWidth(),y+12,UiOptions.current.tint(ClientSkin.RAISED));
        small(g,"Article / vendeur",x+8,y,auctionQuantityX(w)-12);
        small(g,"Qté",x+auctionQuantityX(w),y,40);
        small(g,"Prix annoncé",x+w-auctionPriceWidth(w),y,auctionPriceWidth(w)-4);
    }
    private void auction(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my){
        boolean over=inside(mx,my,x,y,w,h);ItemStack stack=slot.getItem();
        libraryTile(g,x,y,w,h,selected==slot.index,over);
        int content=w-26,qty=auctionQuantityX(content),price=auctionPriceWidth(content);
        item(g,stack,x+7,y+(h-20)/2,1.25f);
        var terms=auctionTerms(stack);
        int center=y+h/2;
        styled(g,stack.getHoverName(),x+33,terms.seller().isEmpty()?center-5:center-11,qty-37,1f);
        if(!terms.seller().isEmpty())styled(g,Component.literal(terms.seller()).withColor(UiTheme.MUTED),x+33,center+2,qty-37,.9f);
        label(g,Integer.toString(stack.getCount()),x+qty,y+(h-9)/2,39,1f,UiTheme.MUTED,false);
        label(g,terms.price().isEmpty()?"—":terms.price(),x+content-price,y+(h-9)/2,price-5,1.03f,UiTheme.TEXT,true);
        hits.add(new Hit(x,y,content,h,()->activate(slot),slot));hover(g,slot,over&&mx<x+content,mx,my);
        int bx=x+content,by=center-10;
        boolean inspect=inside(mx,my,bx,y,26,h);
        libraryTile(g,bx,by,21,20,inspect,inspect);
        kiru.swing.ui.ModuleIdentity.draw(g,"zoom",bx+4,by+3,13);
        if(inspect)g.setTooltipForNextFrame(Component.literal("Lire la fiche · Espace"),mx,my);
        hits.add(new Hit(bx,y,26,h,()->inspectListing(slot),slot));
    }
    private boolean auctionKey(int key){
        var entries=previousAuctionEntries;
        if(entries==null||entries.isEmpty()||!MenuRules.normalize(search.getValue()).equals(lastQuery))return false;
        if(search.isFocused()&&key!=InputConstants.KEY_DOWN)return false;
        int index=0;
        while(index<entries.size()&&entries.get(index).index!=selected)index++;
        if(key==InputConstants.KEY_SPACE||key==InputConstants.KEY_RETURN||key==InputConstants.KEY_NUMPADENTER){
            if(index<entries.size())inspectListing(entries.get(index));
            return true;
        }
        int stride=kind==MenuRules.Kind.MY_AUCTIONS&&layout!=null?layout.columns():1;
        int next=switch(key){
            case InputConstants.KEY_LEFT -> kind==MenuRules.Kind.MY_AUCTIONS?index-1:Integer.MIN_VALUE;
            case InputConstants.KEY_RIGHT -> kind==MenuRules.Kind.MY_AUCTIONS?index+1:Integer.MIN_VALUE;
            case InputConstants.KEY_UP -> index-stride;
            case InputConstants.KEY_DOWN -> search.isFocused()?0:index+stride;
            case InputConstants.KEY_HOME -> 0;
            case InputConstants.KEY_END -> entries.size()-1;
            default -> Integer.MIN_VALUE;
        };
        if(next==Integer.MIN_VALUE)return false;
        next=Math.clamp(next,0,entries.size()-1);
        search.setFocused(false);holdAuctionFocus=true;
        selected=entries.get(next).index;detailScroll=0;page=listScroll.revealItem(next);
        return true;
    }
    private void inspectListing(Slot slot){
        if(slot.getItem().isEmpty())return;
        inspectedListing=new AuctionInspection(slot.getItem(),auctionTerms(slot.getItem()));selected=slot.index;detailScroll=0;
        if(auctionBrowser!=null){auctionBrowser.inspected=inspectedListing;auctionBrowser.interact();}
        search.setFocused(false);hits.clear();
        kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());
    }
    private void leaveListing(){
        inspectedListing=null;detailScroll=0;holdAuctionFocus=true;hits.clear();
        if(auctionBrowser!=null)auctionBrowser.inspected=null;
        kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());
    }
    private void listingSheet(GuiGraphicsExtractor g,int width,int height,int mx,int my){
        int w=Math.min(428,width-16),h=Math.min(inspectedListing.expanded?264:177,height-16),x=(width-w)/2,y=(height-h)/2;
        marketFrame(g,x,y,w,h);
        var stack=inspectedListing.stack;var terms=inspectedListing.terms;var ui=UiOptions.current;
        int left=x+14,inner=w-28;
        boolean personal=kind==MenuRules.Kind.MY_AUCTIONS;
        kiru.swing.ui.ModuleIdentity.draw(g,personal?"objectives":"session",left,y+15,14);
        libraryLabel(g,personal?"Mon annonce":"Hôtel des ventes",left+20,y+18,inner-119,1.04f,ui.text());
        button(g,x+w-100,y+11,86,23,personal?"‹ Mes objets":"‹ Annonces",this::leaveListing,mx,my);
        libraryTile(g,left,y+43,inner,45,false,false);
        item(g,stack,left+9,y+51,1.65f);
        styled(g,stack.getHoverName(),left+42,y+52,inner-52,1.25f);
        String seller=terms.seller().isEmpty()?(personal?"Votre annonce":"Vendeur inconnu"):"Vendeur · "+terms.seller();
        libraryLabel(g,seller,left+42,y+69,inner-52,.92f,ui.muted());
        int priceWidth=inner*42/100,quantityWidth=inner*20/100;
        listingFact(g,"Prix annoncé",terms.price(),left,y+99,priceWidth);
        listingFact(g,"Quantité",Integer.toString(stack.getCount()),left+priceWidth,y+99,quantityWidth);
        listingFact(g,"Expire dans",terms.remaining(),left+priceWidth+quantityWidth,y+99,inner-priceWidth-quantityWidth);
        boolean more=false;
        if(inspectedListing.expanded){
            RpgSurfaces.rule(g,left,y+131,inner,RpgSurfaces.accent(stack));
            more=drawLore(g,inspectedListing.tooltip,RpgSurfaces.accent(stack),x,w,y+140,y+h-40);
        }
        int footer=y+h-31;
        g.fill(left,footer-5,left+inner,footer-4,ui.line());
        if(inspectedListing.tooltip.size()>1){
            String toggle=inspectedListing.expanded?"Masquer le texte":"Texte du serveur";
            button(g,left,footer,Math.min(105,inner-140),22,toggle,this::toggleListingText,mx,my);
        }
        if(more&&inner>=360)small(g,"↑ ↓ Défiler",left+111,footer+7,inner-248);
        var source=selectedSlot();
        if(source!=null&&AuctionListingIdentity.matches(stack,source.getItem()))
            button(g,x+w-142,footer,128,22,"Ouvrir sur le serveur",this::openInspected,mx,my,true);
        else small(g,"Annonce actualisée",x+w-142,footer+7,128);
    }
    private void toggleListingText(){
        if(inspectedListing==null||inspectedListing.tooltip.size()<=1)return;
        inspectedListing.expanded=!inspectedListing.expanded;detailScroll=0;hits.clear();
    }
    private void openInspected(){
        var source=selectedSlot();
        if(inspectedListing==null||mc.player==null||mc.player.containerMenu!=menu||source==null||!AuctionListingIdentity.matches(inspectedListing.stack,source.getItem()))return;
        leaveListing();
        mouseButton=0;modifiers=0;activate(source);
    }
    private void listingFact(GuiGraphicsExtractor g,String label,String value,int x,int y,int width){
        small(g,label,x,y,width-5);
        libraryLabel(g,value.isEmpty()?"—":value,x,y+13,width-5,1.02f,UiOptions.current.text());
    }
    private void refreshWorkshop(){
        var cells=purchaseCells();
        if(!cells.equals(workshopCells)){
            workshopCells=cells;workshopRows=UpgradeRules.rows(cells,"");workshopQuery=null;
        }
        String query=MenuRules.normalize(search.getValue());
        if(query.equals(workshopQuery))return;
        workshopQuery=query;
        shownUpgrades=UpgradeRules.filter(workshopRows,query);
        workshopGroups=shownUpgrades.stream().map(row->List.of(menu.getSlot(row.icon().slot()),menu.getSlot(row.action().slot()))).toList();
    }
    private boolean workshopKey(int key){
        if(shownUpgrades.isEmpty()||!MenuRules.normalize(search.getValue()).equals(lastQuery))return false;
        if(search.isFocused()&&key!=InputConstants.KEY_DOWN)return false;
        int index=0;
        while(index<shownUpgrades.size()&&shownUpgrades.get(index).icon().slot()!=focusedUpgrade)index++;
        if(key==InputConstants.KEY_RETURN||key==InputConstants.KEY_NUMPADENTER){
            if(heldUpgradeKey!=-1)return true;
            heldUpgradeKey=key;
            if(index<shownUpgrades.size()){
                Slot action=menu.getSlot(shownUpgrades.get(index).action().slot());
                for(var hit:hits)if(hit.slot==action){mouseButton=0;modifiers=0;hit.action.run();break;}
            }
            return true;
        }
        int next=switch(key){
            case InputConstants.KEY_UP -> index==shownUpgrades.size()?0:index-1;
            case InputConstants.KEY_DOWN -> search.isFocused()||index==shownUpgrades.size()?0:index+1;
            case InputConstants.KEY_HOME -> 0;
            case InputConstants.KEY_END -> shownUpgrades.size()-1;
            default -> Integer.MIN_VALUE;
        };
        if(next==Integer.MIN_VALUE)return false;
        next=Math.clamp(next,0,shownUpgrades.size()-1);
        search.setFocused(false);focusedUpgrade=shownUpgrades.get(next).icon().slot();
        page=listScroll.revealItem(next);
        return true;
    }
    public void releaseKey(int key){
        if(key==heldPrestigeKey)heldPrestigeKey=-1;
        if(key==heldRuleKey)heldRuleKey=-1;
        if(key==heldNavigationKey)heldNavigationKey=-1;
        if(key==InputConstants.KEY_SPACE)listingSpaceHeld=false;
        if(key==heldRankKey)heldRankKey=-1;
        checkout.release(key);
        if(key==heldUpgradeKey)heldUpgradeKey=-1;
        if(key==heldShopAction)heldShopAction=-1;
    }
    private void upgrade(GuiGraphicsExtractor g,UpgradeRules.Row row,int x,int y,int w,int h,int mx,int my){
        Slot main=menu.getSlot(row.icon().slot()),action=menu.getSlot(row.action().slot());
        boolean over=inside(mx,my,x,y,w,h),wide=w>=345;
        var ui=UiOptions.current;
        libraryTile(g,x,y,w,h,focusedUpgrade==main.index,over);
        int buttonWidth=wide?85:71,bx=x+w-buttonWidth-7;
        int costWidth=wide?Math.min(110,w/4):0,costX=bx-costWidth-8;
        int tx=x+43,tw=(wide?costX:bx)-tx-6;
        int center=y+h/2;
        libraryTile(g,x+7,center-15,30,30,false,false);
        upgradeIcon(g,main,x+11,center-11,22);
        var rank=row.rank();
        boolean hasPrice=!row.maxed()&&!row.cost().isEmpty();
        var name=main.getItem().getHoverName();
        String rankText=rank==null||rank.inTitle()?"":"Niveau "+rank.current()+" / "+rank.maximum();
        int titleY=center-(rank!=null||!row.condition().isEmpty()?17:5);
        styled(g,name,tx,titleY,tw,1.04f);
        if(!rankText.isEmpty())small(g,rankText,tx,titleY+12,tw);
        if(!row.condition().isEmpty())small(g,row.condition(),tx,titleY+(rankText.isEmpty()?12:23),tw);
        if(rank!=null&&wide){
            int bar=Math.min(tw,120),by=y+h-7;
            UiTheme.roundedRaw(g,tx,by,bar,3,ui.line(),1);
            int filled=(int)Math.round(bar*(rank.current()/(double)rank.maximum()));
            if(filled>0)UiTheme.roundedRaw(g,tx,by,filled,3,ui.accentColor(),1);
        }
        if(wide&&!row.maxed()){
            small(g,"Coût",costX,center-10,costWidth);
            libraryLabel(g,hasPrice?row.cost():"—",costX,center+2,costWidth,1.02f,ui.text());
        }else if(!wide&&hasPrice)small(g,row.cost(),bx,center-17,buttonWidth);
        int buttonY=center-(!wide&&hasPrice?3:12);
        if(over&&!inside(mx,my,bx,buttonY,buttonWidth,24)){
            boolean overPrice=mx>=(wide?costX:bx);
            hover(g,overPrice?action:main,true,mx,my);
        }
        upgradeButton(g,action,main,bx,buttonY,buttonWidth,24,row.maxed()?"Niveau max":"Améliorer",row.maxed(),mx,my);
    }
    private void upgradeIcon(GuiGraphicsExtractor g,Slot slot,int x,int y,int size){
        String icon=UpgradeRules.icon(slot.getItem().getHoverName().getString());
        if(!icon.isEmpty())kiru.swing.hud.ServerIcons.draw(g,icon,x,y,size);else item(g,slot.getItem(),x,y,size/16f);
    }
    private void upgradeButton(GuiGraphicsExtractor g,Slot action,Slot upgrade,int x,int y,int w,int h,String label,boolean disabled,int mx,int my){
        boolean over=inside(mx,my,x,y,w,h);
        if(!disabled)libraryTile(g,x,y,w,h,action!=upgrade,over);
        var text=RpgSurfaces.clientComponent(Component.literal(label));
        float scale=Math.min(1f,(w-8f)/Math.max(1,mc.font.width(text)));
        int inset=(w-Math.round(mc.font.width(text)*scale))/2;
        libraryLabel(g,label,x+inset,y+(h-Math.round(9*scale))/2,w-2*inset+1,scale,disabled?UiTheme.MUTED:UiTheme.TEXT);

        if(!disabled){
            var expected=action.getItem().copy();var expectedUpgrade=upgrade.getItem().copy();
            hits.add(new Hit(x,y,w,h,()->{
                if(mc.player!=null&&mc.player.containerMenu==menu&&ItemStack.matches(action.getItem(),expected)
                        &&ItemStack.matches(upgrade.getItem(),expectedUpgrade))activate(action);
            },action));
        }
        if(over){hover(g,action,true,mx,my);g.setTooltipForNextFrame(mc.font,action.getItem(),mx,my);}
    }
    private Slot selectedSlot(){
        return selected>=0&&selected<menu.getRowCount()*9?menu.slots.get(selected):auctionBrowser==null?null:auctionBrowser.slot(selected);
    }
    private void details(GuiGraphicsExtractor g,int mx,int my){
        var l=layout;int x=l.x()+l.width()-l.detail()-16,y=kind.auction()?l.bodyY()-20:l.bodyY(),w=l.detail(),h=l.y()+l.height()-39-y;
        Slot detailSlot=selectedSlot();
        if(detailSlot==null||detailSlot.getItem().isEmpty()){
            if(market())libraryTile(g,x,y,w,h,false,false);else RpgSurfaces.frame(g,x,y,w,h,menuAccent(),1);
            if(kind.auction()){
                small(g,"Détails de l’annonce",x+14,y+15,w-28);
                libraryLabel(g,"Aucune annonce à afficher",x+14,y+37,w-28,.94f,UiTheme.MUTED);
            }else if(kind==MenuRules.Kind.ORES){
                small(g,"Fiche du minerai",x+14,y+15,w-28);
                small(g,"Aucun minerai sélectionné",x+14,y+38,w-28);
            }else{
                small(g,"ITEM DETAILS",x+14,y+15,w-28);small(g,"Hover an item to inspect it",x+14,y+40,w-28);
            }
            return;
        }
        ItemStack stack=detailSlot.getItem();
        if(market())libraryTile(g,x,y,w,h,false,false);else RpgSurfaces.frame(g,x,y,w,h,menuAccent(),1);
        int loreY;
        if(kind.auction()||kind==MenuRules.Kind.ORES){
            small(g,kind.auction()?"Détails de l’annonce":"Fiche du minerai",x+12,y+12,w-24);
            libraryTile(g,x+12,y+29,31,31,false,false);
            item(g,stack,x+16,y+33,1.45f);
            var name=RpgSurfaces.clientComponent(stack.getHoverName());
            var titleLines=mc.font.split(name,w-60);
            int titleY=y+(kind==MenuRules.Kind.ORES?(titleLines.size()==2?35:39):29);
            if(titleLines.size()>2)styled(g,name,x+49,titleY,w-60,1);
            else for(var line:titleLines){g.text(mc.font,line,x+49,titleY,UiTheme.TEXT,false);titleY+=mc.font.lineHeight;}
            if(kind.auction())small(g,"× "+stack.getCount(),x+49,y+51,w-60);
            if(inside(mx,my,x+12,y+28,w-24,34))g.setTooltipForNextFrame(mc.font,stack,mx,my);
            RpgSurfaces.rule(g,x+12,y+69,w-24,RpgSurfaces.accent(stack));
            loreY=y+81;
        }else{
            int showcase=Math.clamp(h-140,42,104);
            RpgSurfaces.showcase(g,stack,x+12,y+10,w-24,showcase,RpgSurfaces.accent(stack));
            if(kind==MenuRules.Kind.UPGRADES)upgradeIcon(g,menu.slots.get(selected),x+w/2-26,y+30,52);
            styled(g,stack.getHoverName(),x+16,y+showcase+22,w-32,1.05f);
            RpgSurfaces.rule(g,x+16,y+showcase+44,w-32,RpgSurfaces.accent(stack));
            loreY=y+showcase+60;
        }
        boolean more=drawLore(g,Screen.getTooltipFromItem(mc,stack),RpgSurfaces.accent(stack),x,w,loreY,y+h-22);
        small(g,more?"Scroll for more details":auctionBrowser!=null&&auctionBrowser.owns(detailSlot)?"Annonce mémorisée":"Server item · live details",x+14,y+h-15,w-28);
    }
    private boolean drawLore(GuiGraphicsExtractor g,List<Component> tooltip,int accent,int x,int w,int loreY,int bottom){
        return drawLore(g,tooltip,accent,x,w,loreY,bottom,1);
    }
    private boolean drawLore(GuiGraphicsExtractor g,List<Component> tooltip,int accent,int x,int w,int loreY,int bottom,int firstLine){
        record Line(net.minecraft.util.FormattedCharSequence text,float scale,kiru.swing.ui.LoreSections.Kind kind){}
        var lines=new ArrayList<Line>();
        for(int i=firstLine;i<tooltip.size();i++){
            var line=tooltip.get(i);
            if(line.getString().codePoints().anyMatch(c->Character.getType(c)==Character.PRIVATE_USE)){
                lines.add(new Line(RpgSurfaces.dossier(line.getVisualOrderText()),Math.min(1,(w-28f)/Math.max(1,mc.font.width(line))),kiru.swing.ui.LoreSections.classify(line.getString())));
            }else for(var wrapped:mc.font.split(RpgSurfaces.dossierComponent(line),w-28))lines.add(new Line(RpgSurfaces.dossier(wrapped),1,kiru.swing.ui.LoreSections.classify(line.getString())));
        }
        int capacity=Math.max(1,(bottom-loreY)/12);detailScroll=Math.clamp(detailScroll,0,Math.max(0,lines.size()-capacity));
        int offset=Math.clamp((int)kiru.swing.ui.UiMotion.value(this,(inspectedListing==null?"lore:":"listing:")+selected,detailScroll*12),0,Math.max(0,lines.size()-capacity)*12);
        g.enableScissor(x+14,loreY,x+w-14,loreY+capacity*12);
        for(int i=Math.max(0,offset/12);i<Math.min(lines.size(),offset/12+capacity+2);i++){
            var line=lines.get(i);int rowY=loreY+i*12-offset;
            if(line.kind()==kiru.swing.ui.LoreSections.Kind.STAT)g.fill(x+10,rowY-1,x+w-10,rowY+10,UiOptions.current.tint(ClientSkin.RAISED));
            if(line.kind()==kiru.swing.ui.LoreSections.Kind.REQUIREMENT||line.kind()==kiru.swing.ui.LoreSections.Kind.HEADING)g.fill(x+9,rowY,x+10,rowY+9,accent);
            g.pose().pushMatrix();g.pose().translate(x+14,rowY);g.pose().scale(line.scale(),line.scale());
            kiru.swing.i18n.FrenchUI.draw(g,mc.font,line.text(),0,0,UiTheme.MUTED,false);g.pose().popMatrix();
        }
        g.disableScissor();
        return lines.size()>capacity;
    }
    private void hover(GuiGraphicsExtractor g,Slot slot,boolean over,int mx,int my){
        if(!over||(kind!=null&&kind.auction()&&holdAuctionFocus))return;
        kiru.swing.ui.ShulkerPreview.offer(slot.getItem(),mx,my);
        for(var hit:hits)if(hit.slot==slot&&hit.contains(mx,my)){kiru.swing.ui.TooltipPainter.anchor(hit.x,hit.y,hit.w,hit.h);break;}
        if(selected!=slot.index){selected=slot.index;detailScroll=0;}
        if(layout.detail()==0)g.setTooltipForNextFrame(mc.font,slot.getItem(),mx,my);
    }
    private String listingPrice(ItemStack stack){
        String price=auctionTerms(stack).price();
        if(!price.isEmpty())return price;
        var tooltip=Screen.getTooltipFromItem(mc,stack);
        for(int i=1;i<tooltip.size();i++){
            String text=tooltip.get(i).getString().strip(),key=MenuRules.normalize(text);
            if(key.contains("prix")||key.contains("price")||key.contains("$")||key.contains("€"))return text;
        }
        return "Prix non indiqué";
    }
    private String summary(ItemStack stack){
        var lore=Screen.getTooltipFromItem(mc,stack);
        for(int i=1;i<lore.size();i++){
            String s=lore.get(i).getString().strip();
            if(s.isEmpty())continue;String n=MenuRules.normalize(s);
            if(n.contains("prix")||n.contains("price")||n.contains("cout")||n.contains("cost")||n.contains("niveau")||n.contains("level")||n.contains("argent")||n.contains("balance")||n.contains("solde")||kind==MenuRules.Kind.AUTOSELL&&(n.contains("active")||n.contains("enabled")||n.contains("disabled")))return s;
        }
        return kind==MenuRules.Kind.SERVERS?"View destination":kind==MenuRules.Kind.ORES?"View ore details":"View details";
    }
    private int balanceColumn(int w){return w-Math.clamp(w/3,92,156);}
    private void rankOverview(GuiGraphicsExtractor g,MenuRules.Layout l,String query){
        int x=l.x()+9,y=l.y()+59,w=l.rail()-18;
        var ui=UiOptions.current;
        libraryLabel(g,query.isEmpty()?"Votre classement":"Sur cette page",x+3,y,w-6,.92f,ui.muted());
        libraryTile(g,x,y+14,w,43,false,false);
        if(!query.isEmpty()){
            libraryLabel(g,rankings.rows().size()+(rankings.rows().size()==1?" résultat":" résultats"),x+8,y+22,w-16,1.05f,ui.text());
            RpgSurfaces.clientLabel(g,Component.literal(search.getValue()),x+8,y+39,w-16,.9f,ui.muted());return;
        }
        String me=mc.player.getGameProfile().name();
        var mine=rankings.rows().stream().filter(row->row.entry().name().equalsIgnoreCase(me)).findFirst();
        RpgSurfaces.clientLabel(g,Component.literal(me),x+8,y+22,w-16,1.05f,ui.text());
        String standing=mine.map(row->(row.entry().rank().isEmpty()?"":"#"+row.entry().rank()+"  ·  ")+(row.entry().balance().isEmpty()?"Solde inconnu":row.entry().balance())).orElse("Absent de cette page");
        RpgSurfaces.clientLabel(g,Component.literal(standing),x+8,y+39,w-16,.9f,ui.muted());
    }
    private void rankColumns(GuiGraphicsExtractor g,MenuRules.Layout l){
        int x=l.bodyX(),y=l.bodyY()-16,w=l.cardWidth();
        g.fill(x,y-3,x+w,y+12,UiOptions.current.tint(ClientSkin.RAISED));
        small(g,"Rang",x+7,y,34);small(g,"Joueur",x+44,y,balanceColumn(w)-49);
        small(g,"Solde annoncé",x+balanceColumn(w),y,w-balanceColumn(w)-6);
    }
    private void leader(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my){
        var row=rankings.atSlot(slot.index);if(row==null)return;
        var entry=row.entry();int focus=rankings.focused();
        boolean over=inside(mx,my,x,y,w,h),chosen=focus>=0&&rankings.rows().get(focus)==row;
        libraryTile(g,x,y,w,h,chosen,over);
        int labelY=y+(h-9)/2,bx=balanceColumn(w);
        libraryLabel(g,entry.rank().isEmpty()?"—":"#"+entry.rank(),x+7,labelY,35,.93f,
            entry.rank().equals("1")?RpgSurfaces.GOLD:UiOptions.current.muted());
        item(g,row.displayed(),x+44,y+(h-18)/2,1.1f);
        rankValue(g,entry.name(),x+68,y,bx-73,h);
        rankValue(g,entry.balance().isEmpty()?"—":entry.balance(),x+bx,y,w-bx-6,h);
        hits.add(new Hit(x,y,w,h,()->useRank(row,false),slot));
        if(over)g.setTooltipForNextFrame(mc.font,slot.getItem(),mx,my);
    }
    private void rankValue(GuiGraphicsExtractor g,String value,int x,int y,int width,int height){
        var text=RpgSurfaces.clientComponent(Component.literal(value));
        if(mc.font.width(text)<=width){g.text(mc.font,text,x,y+(height-9)/2,UiOptions.current.text(),false);return;}
        var lines=mc.font.split(text,width);
        if(lines.size()==2){
            int top=y+(height-20)/2;
            g.text(mc.font,lines.getFirst(),x,top,UiOptions.current.text(),false);
            g.text(mc.font,lines.getLast(),x,top+11,UiOptions.current.text(),false);
        }else RpgSurfaces.clientLabel(g,text,x,y+(height-9)/2,width,1,UiOptions.current.text());
    }
    private void useRank(BalanceTable.Row row,boolean keyboard){
        if(mc.player==null||mc.player.containerMenu!=menu||!ItemStack.matches(row.displayed(),row.slot().getItem()))return;
        if(keyboard){mouseButton=0;modifiers=0;}
        activate(row.slot());
    }
    private boolean rankKey(int key){
        if(rankings.rows().isEmpty()||!MenuRules.normalize(search.getValue()).equals(lastQuery))return false;
        boolean fromSearch=search.isFocused();
        if(fromSearch&&key!=InputConstants.KEY_DOWN)return false;
        int position=rankings.focused();
        if(key==InputConstants.KEY_RETURN||key==InputConstants.KEY_NUMPADENTER){
            if(position>=0&&heldRankKey==-1){heldRankKey=key;useRank(rankings.rows().get(position),true);}
            return true;
        }
        int next=switch(key){
            case InputConstants.KEY_UP -> position-1;
            case InputConstants.KEY_DOWN -> fromSearch?0:position+1;
            case InputConstants.KEY_HOME -> 0;
            case InputConstants.KEY_END -> rankings.rows().size()-1;
            default -> Integer.MIN_VALUE;
        };
        if(next==Integer.MIN_VALUE)return false;
        next=Math.clamp(next,0,rankings.rows().size()-1);
        search.setFocused(false);rankings.focus(next);page=listScroll.revealItem(next);
        return true;
    }
    private void prestigeRail(GuiGraphicsExtractor g,List<Slot> ranks,int mx,int my){
        var l=layout;
        if(l.rail()==0)return;
        int x=l.x()+9,y=l.y()+73,w=l.rail()-18;
        libraryLabel(g,"Paliers",x+4,y-15,w-8,.9f,UiTheme.MUTED);
        int count=Math.min(ranks.size(),(l.height()-158)/31);
        int first=Math.clamp(page-count/2,0,ranks.size()-count);
        for(int i=0;i<count;i++){
            int index=first+i,top=y+i*31;
            var slot=ranks.get(index);
            libraryTile(g,x,top,w,27,index==page,inside(mx,my,x,top,w,27));
            item(g,slot.getItem(),x+6,top+6,1);
            var price=prestigeSheet.pricePreview(slot);
            styled(g,slot.getItem().getHoverName(),x+28,top+(price==null?9:4),w-34,.94f);
            if(price!=null)RpgSurfaces.clientLabel(g,price,x+28,top+16,w-34,.78f,UiTheme.MUTED);
            if(inside(mx,my,x,top,w,27))g.setTooltipForNextFrame(slot.getItem().getHoverName(),mx,my);
            hits.add(new Hit(x,top,w,27,()->{
                if(index!=page)kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());
                page=index;
            },null));
        }
        shortcuts(g,l,y+count*31+6,mx,my);
    }
    private boolean prestigeKey(int key){
        if(key==heldPrestigeKey)return true;
        if(search.isFocused()){
            if(key==InputConstants.KEY_ESCAPE){
                if(search.getValue().isEmpty())search.setFocused(false);else search.setValue("");
            }else if(key==InputConstants.KEY_DOWN||key==InputConstants.KEY_RETURN||key==InputConstants.KEY_NUMPADENTER){
                search.setFocused(false);heldPrestigeKey=key;
            }else return false;
            return true;
        }
        switch(key){
            case InputConstants.KEY_LEFT,InputConstants.KEY_RIGHT -> page=Math.clamp(page+(key==InputConstants.KEY_LEFT?-1:1),0,Math.max(0,contentPages-1));
            case InputConstants.KEY_TAB -> {return prestigeSheet.cycle();}
            case InputConstants.KEY_UP -> prestigeSheet.wheel(1);
            case InputConstants.KEY_DOWN -> prestigeSheet.wheel(-1);
            case InputConstants.KEY_HOME,InputConstants.KEY_END -> prestigeSheet.edge(key==InputConstants.KEY_END);
            case InputConstants.KEY_RETURN,InputConstants.KEY_NUMPADENTER -> {heldPrestigeKey=key;mouseButton=0;modifiers=0;usePrestige();}
            default -> {return false;}
        }
        return true;
    }
    private void usePrestige(){
        if(prestigeSlot!=null&&page==prestigePage&&lastQuery.equals(MenuRules.normalize(search.getValue()))
                &&ItemStack.matches(prestigeStack,prestigeSlot.getItem()))activate(prestigeSlot);
    }
    private void prestige(GuiGraphicsExtractor g,Slot slot,MenuRules.Layout l,int mx,int my){
        ItemStack stack=slot.getItem();
        if(!ItemStack.matches(prestigeStack,stack)){
            prestigeStack=stack.copy();
            prestigeStatus=PrestigeSheet.status(stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines());
        }
        int x=l.bodyX(),y=l.bodyY(),w=l.bodyWidth(),h=l.cardHeight();
        libraryTile(g,x,y,w,h,false,false);
        libraryTile(g,x+9,y+8,29,29,true,false);
        item(g,stack,x+14,y+13,1.2f);
        int actionWidth=Math.min(105,w/3),ax=x+w-actionWidth-9;
        int titleWidth=ax-x-54;
        boolean showStatus=prestigeStatus!=null&&mc.font.width(RpgSurfaces.clientComponent(prestigeStatus.text()))*.85f<=titleWidth-9;
        styled(g,stack.getHoverName(),x+46,y+(showStatus?9:17),titleWidth,1.15f);
        if(showStatus){
            UiTheme.roundedRaw(g,x+46,y+28,4,4,prestigeStatus.ready()?0xff72ce9f:0xffe6aa6d,2);
            styled(g,prestigeStatus.text(),x+54,y+25,titleWidth-8,.85f);
        }
        if(inside(mx,my,x+9,y+8,ax-x-12,29))g.setTooltipForNextFrame(mc.font,stack,mx,my);
        libraryTile(g,ax,y+10,actionWidth,24,prestigeStatus==null||prestigeStatus.ready(),inside(mx,my,ax,y+10,actionWidth,24));
        String action=MenuRules.normalize(stack.getHoverName().getString()).contains("prestige")?"Passer le prestige":"Action du serveur";
        var caption=RpgSurfaces.clientComponent(Component.literal(action));
        float scale=Math.min(.94f,(actionWidth-8f)/Math.max(1,mc.font.width(caption)));
        int inset=(actionWidth-Math.round(mc.font.width(caption)*scale))/2;
        libraryLabel(g,action,ax+inset,y+18,actionWidth-inset,scale,UiTheme.TEXT);
        hits.add(new Hit(ax,y+10,actionWidth,24,this::usePrestige,slot));
        g.fill(x+9,y+43,x+w-9,y+44,UiOptions.current.line());
        var tooltip=Screen.getTooltipFromItem(mc,stack);
        prestigeSheet.draw(g,mc.font,tooltip.subList(Math.min(1,tooltip.size()),tooltip.size()),
            showStatus?prestigeStatus.text().getString():"",x+12,y+52,w-24,h-60,l.y()+66,
            (section,tx,ty,tw,active)->button(g,tx,ty,tw,18,section.label,()->prestigeSheet.section(section),mx,my,active));
    }
    private String menuIdentity(){
        if(kind==null)return "servermenus";
        return switch(kind){
            case SERVERS -> "coordinates";
            case SHOP -> "inventory";
            case ORES -> "textures";
            case UPGRADES -> "studio";
            case AUCTIONS -> "session";
            case MY_AUCTIONS -> "objectives";
            case SELL -> "hud_balance";
            case BALTOP -> "counters";
            case AUTOSELL -> "wheel";
            case ENDER_CHEST -> "inventoryStyle";
            case PRESTIGE -> "hud_prestige";
            case CRAFTING -> "crafting";
            case PURCHASE_CONFIRM -> "hud_gems";
            case QUANTITY -> "bps";
        };
    }
    private int menuAccent(){return UiTheme.mix(UiOptions.current.accentColor(),kiru.swing.ui.ModuleIdentity.color(menuIdentity()),.55f);}

    private String section(){return switch(kind){
        case SERVERS,ORES -> "EXPLORATION";
        case UPGRADES,PRESTIGE -> "PROGRESSION";
        case SHOP,AUCTIONS,MY_AUCTIONS,SELL,AUTOSELL,BALTOP,PURCHASE_CONFIRM,QUANTITY -> "COMMERCE";
        default -> "INVENTAIRE";
    };}
    private void button(GuiGraphicsExtractor g,int x,int y,int w,int h,String label,Runnable action,int mx,int my){button(g,x,y,w,h,label,action,mx,my,false);}
    void button(GuiGraphicsExtractor g,int x,int y,int w,int h,String label,Runnable action,int mx,int my,boolean primary){
        float hover=kiru.swing.ui.UiMotion.value(this,"button:"+x+":"+y,inside(mx,my,x,y,w,h)?1:0);
        boolean purchase=primary && kind==MenuRules.Kind.SHOP && label.startsWith("Acheter");
        if(market()&&!choosing)libraryTile(g,x,y,w,h,primary,hover>.1f);
        else RpgSurfaces.card(g,x,y,w,h,hover>.1f,primary,menuAccent());
        String navigationLabel=label;
        label=kiru.swing.i18n.FrenchUI.text(label);
        int textWidth=mc.font.width(market()?RpgSurfaces.clientComponent(Component.literal(label)):RpgSurfaces.caption(label));float scale=Math.min(purchase?1.4f:.9f,(w-12f)/Math.max(1,textWidth));
        label(g,label,x+(int)((w-textWidth*scale)/2),y+(h-Math.round(9*scale))/2,w-8,scale,purchase||primary&&kind!=null&&kind.transaction()?0xffffffff:primary?RpgSurfaces.GOLD:UiTheme.TEXT,false);
        hits.add(new Hit(x,y,w,h,()->{kiru.swing.ui.MenuTransitions.navigationButton(navigationLabel);action.run();},null));
    }
    void item(GuiGraphicsExtractor g,ItemStack stack,int x,int y,float scale){g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);g.item(stack,0,0);g.pose().popMatrix();}
    void styled(GuiGraphicsExtractor g,Component text,int x,int y,int w,float max){
        if(w<=0)return;
        float scale=Math.max(.8f,max);var styled=market()?RpgSurfaces.clientComponent(text):RpgSurfaces.dossierComponent(text);
        net.minecraft.network.chat.FormattedText shown=styled;
        if(mc.font.width(styled)*scale>w){
            int limit=Math.max(1,(int)(w/scale)-mc.font.width("..."));
            shown=net.minecraft.network.chat.FormattedText.composite(mc.font.substrByWidth(styled,limit),Component.literal("..."));
        }
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);
        g.text(mc.font,net.minecraft.locale.Language.getInstance().getVisualOrder(shown),0,0,UiTheme.TEXT,false);g.pose().popMatrix();
    }
    private void small(GuiGraphicsExtractor g,String text,int x,int y,int w){if(market()&&!choosing){libraryLabel(g,text,x,y,w,.9f,UiOptions.current.muted());return;}kiru.swing.ui.RpgSurfaces.menuTitle(g,mc.font,kiru.swing.i18n.FrenchUI.trim(mc.font,text,Math.max(1,(int)(w/.75))),x,y,.75f,UiTheme.MUTED);}
    private static boolean inside(double mx,double my,int x,int y,int w,int h){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
}
