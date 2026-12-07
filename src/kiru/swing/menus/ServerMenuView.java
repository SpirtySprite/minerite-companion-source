package kiru.swing.menus;

import kiru.swing.ui.UiOptions;
import kiru.swing.ui.ClientBrand;
import kiru.swing.ui.ClientSkin;
import java.util.ArrayList;
import java.util.List;
import kiru.swing.hud.UiTheme;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.modules.RarityOutlines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;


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
    private boolean original,choosing;
    private kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();
    private int page,selected=-1,detailScroll,mouseButton,modifiers;
    private String lastQuery="";
    private String oreCategory="";
    private boolean closing;
    private AuctionBrowser auctionBrowser;
    public void tick(){if(!kiru.swing.modules.RemoteModules.allowed("servermenus"))return;if(auctionBrowser!=null&&!closing){auctionBrowser.view(search.getValue(),page,search.isFocused());auctionBrowser.details(selected,detailScroll);auctionBrowser.tick(title);}}
    private final Runnable close;
    public void closing(){closing=true;search.setFocused(false);search.visible=false;search.active=false;}
    public ServerMenuView(ChestMenu menu,Component title,Click click,Runnable close){
        this.menu=menu;this.title=title.getString();this.click=click;
        this.close=()->{closing();close.run();};
        oreCategory=ServerMenus.oreSelection();
        search=new EditBox(mc.font,0,0,100,20,kiru.swing.i18n.FrenchUI.component("Search menu"));
        search.setMaxLength(80);search.setHint(kiru.swing.i18n.FrenchUI.component("Search items…"));
        search.addFormatter((value,index)->RpgSurfaces.dossierComponent(Component.literal(value)).getVisualOrderText());
        search.setBordered(false);search.setTextColor(UiTheme.TEXT);search.setTextShadow(false);
        search.visible=false;search.active=false;
    }
    public boolean active(){
        if(closing)return true;
        if(original||!ServerMenus.eligible()){
            search.visible=false;search.active=false;search.setFocused(false);return false;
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
        }
        boolean active=choosing||(kind!=null&&ServerMenus.settings().enabled(kind))||ServerMenus.loading(menu.containerId);
        search.visible=active&&!choosing&&kind!=null&&!kind.transaction();search.active=search.visible;
        if(!active)search.setFocused(false);
        return active;
    }
    public boolean choosing(){return choosing;}
    public boolean key(int key){
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_F8&&ServerMenus.eligible()&&menu.getCarried().isEmpty()){
            kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());original=false;choosing=!choosing;search.setFocused(false);return true;
        }
        if(!active())return false;
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_F6){AuctionBrowser.close();original=true;search.setFocused(false);return true;}
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE&&search.isFocused()){search.setFocused(false);return true;}
        if(!search.isFocused()&&(key==com.mojang.blaze3d.platform.InputConstants.KEY_PAGEUP||key==com.mojang.blaze3d.platform.InputConstants.KEY_PAGEDOWN)){kiru.swing.ui.MenuTransitions.contentChanged(mc.gui.screen());page+=key==com.mojang.blaze3d.platform.InputConstants.KEY_PAGEUP?-1:1;return true;}
        return false;
    }
    public boolean click(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){
        if(!active())return false;
        if(closing||kind==null&&!choosing)return true;
        mouseButton=kiru.swing.compat.NativeInput.containerButton(event.button());modifiers=event.modifiers();
        if(auctionBrowser!=null)auctionBrowser.interact();
        if(!choosing&&kind!=null&&!kind.transaction()&&layout!=null&&inside(event.x(),event.y(),layout.x()+16,layout.y()+64,Math.min(layout.bodyWidth(),250),21)){
            search.setFocused(true);search.mouseClicked(event,doubleClick);return true;
        }
        search.setFocused(false);
        if(mouseButton==0||mouseButton==1){
            for(int i=hits.size()-1;i>=0;i--)if(hits.get(i).contains(event.x(),event.y())){hits.get(i).action.run();break;}
        }
        return true;
    }
    public boolean scroll(double x,double y,double amount){
        if(!active())return false;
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
            selected=slot.index;detailScroll=0;
            var target=MenuRules.title(slot.getItem().getHoverName().getString());
            if(target!=null)ServerMenus.navigation(target);
            if(kind==MenuRules.Kind.ORES&&oreCategories().contains(slot)){
                oreCategory=MenuRules.oreCategory(slot.getItem().getHoverName().getString());
                ServerMenus.oreCategoryClick(oreCategory);search.setValue("");page=0;selected=-1;
            }
            click.click(slot,slot.index,mouseButton,kiru.swing.compat.NativeInput.shift(modifiers)?ContainerInput.QUICK_MOVE:ContainerInput.PICKUP);
        }
    }
    public void render(GuiGraphicsExtractor g,int mx,int my,float dt,int width,int height){
        if(closing)return;
        if(kind==null&&!choosing){g.fill(0,0,width,height,0x99000000);return;}
        var categories=oreCategories();
        layout=MenuRules.fit(width,height,kind==null?MenuRules.Kind.SERVERS:kind,!choosing&&!categories.isEmpty());hits.clear();
        var l=layout;int x=l.x(),y=l.y(),w=l.width(),h=l.height();
        RpgSurfaces.screen(g,x,y,w,h,menuAccent());
        RpgSurfaces.medallion(g,x+16,y+12,34,menuAccent());
        UiTheme.icon(g,kind==MenuRules.Kind.UPGRADES?"pickaxe":kind==MenuRules.Kind.ORES?"ore":kind==MenuRules.Kind.PRESTIGE?"nav_star":"nav_grid",x+23,y+19,20,menuAccent());
        kiru.swing.ui.RpgSurfaces.label(g,ClientBrand.name()+"  /  "+(choosing?"PRÉSENTATION":section()),x+62,y+13,w-215,.8f,UiTheme.MUTED,false);
        kiru.swing.ui.RpgSurfaces.label(g,choosing?"Choisir une présentation":kind.title,x+62,y+30,w-215,1.35f,UiTheme.TEXT,true);
        button(g,x+w-137,y+17,77,23,"Original",()->{AuctionBrowser.close();original=true;search.setFocused(false);},mx,my);
        button(g,x+w-52,y+17,36,23,"×",close,mx,my);
        RpgSurfaces.rule(g,x+16,y+57,w-32,menuAccent());
        if(!choosing&&kind.auction()&&w>550){
            small(g,auctionBrowser==null?"":auctionBrowser.status(),x+280,y+71,w-296);
        }
        if(!choosing&&!kind.auction()&&!kind.transaction()&&w>550)small(g,kind.subtitle,x+285,y+71,w-301);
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
        if(kind.transaction()){transaction(g,mx,my);return;}
        int searchWidth=Math.min(l.bodyWidth(),250);
        UiTheme.rounded(g,x+16,y+64,searchWidth,21,search.isFocused()?UiTheme.ACCENT:UiTheme.LINE);
        UiTheme.rounded(g,x+17,y+65,searchWidth-2,19,ClientSkin.CANVAS);
        search.setX(x+24);search.setY(y+71);search.setWidth(searchWidth-16);search.setHeight(12);
        search.extractWidgetRenderState(g,mx,my,dt);
        if(!categories.isEmpty())categoryTabs(g,categories,mx,my);
        String query=MenuRules.normalize(search.getValue());if(!lastQuery.equals(query)){page=0;lastQuery=query;listScroll.reset();}
        var all=nativeEntries("");
        int navStride=kind.auction()?22:27;
        var navigation=all.stream().filter(s->!categories.contains(s)).filter(this::navigation).limit(Math.max(1,(w-157)/navStride)).toList();
        var entries=auctionBrowser!=null?auctionBrowser.entries(query):nativeEntries(query).stream().filter(s->!navigation.contains(s)&&!categories.contains(s)).toList();
        if(selected<0&&!entries.isEmpty()&&(kind==MenuRules.Kind.SHOP||kind==MenuRules.Kind.ORES))selected=entries.getFirst().index;
        var groups=auctionBrowser!=null?auctionBrowser.groups(query):kind==MenuRules.Kind.UPGRADES
            ?UpgradeRules.rows(purchaseCells(),query).stream().map(r->List.of(menu.slots.get(r.icon().slot()),menu.slots.get(r.action().slot()))).toList()
            :MenuRules.groups(entries,kind,s->s.index);
        int pages=Math.max(1,(groups.size()+l.capacity()-1)/l.capacity());page=Math.clamp(page,0,pages-1);
        if(auctionBrowser!=null)auctionBrowser.view(search.getValue(),page,search.isFocused());
        int viewport=l.rows()*(l.cardHeight()+7)-7,offset=listScroll.prepare(page,groups.size(),l.columns(),l.cardHeight()+7,viewport);
        int first=Math.max(0,offset/(l.cardHeight()+7))*l.columns();var visible=groups.subList(Math.min(first,groups.size()),Math.min(groups.size(),first+(l.rows()+2)*l.columns()));
        int hitsStart=hits.size(),safeMy=my>=l.bodyY()&&my<l.bodyY()+viewport?my:Integer.MIN_VALUE;
        g.enableScissor(l.bodyX(),l.bodyY(),l.bodyX()+l.bodyWidth(),l.bodyY()+viewport);
        for(int i=0;i<visible.size();i++){
            int cx=l.bodyX()+(i%l.columns())*(l.cardWidth()+8),cy=l.bodyY()+((i+first)/l.columns())*(l.cardHeight()+7)-offset;
            if(kind==MenuRules.Kind.UPGRADES)upgrade(g,visible.get(i),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
            else if(kind==MenuRules.Kind.ORES)ore(g,visible.get(i).getFirst(),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
            else if(kind==MenuRules.Kind.PRESTIGE)prestige(g,visible.get(i).getFirst(),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
            else if(kind==MenuRules.Kind.BALTOP)leader(g,visible.get(i).getFirst(),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
            else if(kind.auction())auction(g,visible.get(i).getFirst(),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
            else card(g,visible.get(i).getFirst(),cx,cy,l.cardWidth(),l.cardHeight(),mx,safeMy);
        }
        g.disableScissor();listScroll.bar(g,l.bodyX()+l.bodyWidth()-2,l.bodyY(),viewport);
        for(int i=hits.size()-1;i>=hitsStart;i--){var hit=hits.get(i);int top=Math.max(hit.y,l.bodyY()),bottom=Math.min(hit.y+hit.h,l.bodyY()+viewport);if(bottom<=top)hits.remove(i);else hits.set(i,new Hit(hit.x,top,hit.w,bottom-top,hit.action,hit.slot));}
        if(groups.isEmpty())small(g,query.isEmpty()?(kind.auction()?"Aucune annonce disponible":"Waiting for server items…"):"Aucun objet correspondant",l.bodyX()+10,l.bodyY()+18,l.bodyWidth()-20);
        if(l.detail()>0)details(g,mx,my);
        RpgSurfaces.rule(g,x+16,y+h-33,w-32,menuAccent());
        var utility=kind==MenuRules.Kind.UPGRADES?purchaseCells().stream().filter(UpgradeRules::utility).findFirst().orElse(null):null;
        int utilityWidth=utility==null?0:Math.min(250,w-157);
        if(utility!=null){
            Slot star=menu.slots.get(utility.slot());
            upgradeButton(g,star,star.getItem(),x+16,y+h-27,utilityWidth,21,"Réappliquer les statistiques",false,mx,my);
        }
        if(navigation.isEmpty()&&utility==null)small(g,entries.size()+" items  ·  F6 original",x+16,y+h-20,w-150);
        else for(int i=0;i<navigation.size();i++){
            Slot slot=navigation.get(i);int nx=x+16+(utilityWidth>0?utilityWidth+8:0)+i*navStride,ny=y+h-27;
            if(nx+24>x+w-125)break;
            int navWidth=navStride-3;
            UiTheme.rounded(g,nx,ny,navWidth,21,inside(mx,my,nx,ny,navWidth,21)?ClientSkin.RAISED:ClientSkin.PANEL);
            item(g,slot.getItem(),nx+3,ny+2,1);
            hits.add(new Hit(nx,ny,navWidth,21,()->activate(slot),slot));hover(g,slot,inside(mx,my,nx,ny,navWidth,21),mx,my);
            if(kind.auction()&&inside(mx,my,nx,ny,navWidth,21))g.setTooltipForNextFrame(mc.font,slot.getItem(),mx,my);
        }
        button(g,x+w-117,y+h-26,24,20,"‹",()->{listScroll.pageButton();page--;},mx,my);
        kiru.swing.i18n.FrenchUI.draw(g,mc.font,(page+1)+" / "+pages,x+w-85,y+h-20,UiTheme.MUTED,false);
        button(g,x+w-40,y+h-26,24,20,"›",()->{listScroll.pageButton();page++;},mx,my);
    }
    private List<Slot> oreCategories(){
        if(kind!=MenuRules.Kind.ORES)return List.of();
        var slots=new ArrayList<Integer>();var names=new ArrayList<String>();
        for(int i=0;i<Math.min(9,menu.getRowCount()*9);i++)if(!menu.slots.get(i).getItem().isEmpty()){
            slots.add(i);names.add(menu.slots.get(i).getItem().getHoverName().getString());
        }
        return MenuRules.oreCategorySlots(slots,names).stream().map(i->menu.slots.get(i)).toList();
    }
    private void categoryTabs(GuiGraphicsExtractor g,List<Slot> categories,int mx,int my){
        var l=layout;int gap=6,tabWidth=(l.width()-32-gap*(categories.size()-1))/categories.size();
        String fromTitle=MenuRules.oreCategory(title),current=fromTitle.isEmpty()?oreCategory:fromTitle;
        g.enableScissor(l.x()+16,l.y()+91,l.x()+l.width()-16,l.y()+116);
        for(int i=0;i<categories.size();i++)UiTheme.rounded(g,l.x()+16+i*(tabWidth+gap),l.y()+91,tabWidth,25,ClientSkin.PANEL);
        for(int i=0;i<categories.size();i++)if(MenuRules.oreCategory(categories.get(i).getItem().getHoverName().getString()).equals(current))kiru.swing.ui.SelectionPill.draw(g,ServerMenus.class,"ore-category",l.x()+16+i*(tabWidth+gap),l.y()+91,tabWidth,25);
        g.disableScissor();
        for(int i=0;i<categories.size();i++){
            Slot slot=categories.get(i);ItemStack stack=slot.getItem();int x=l.x()+16+i*(tabWidth+gap),y=l.y()+91;
            boolean over=inside(mx,my,x,y,tabWidth,25),chosen=MenuRules.oreCategory(stack.getHoverName().getString()).equals(current);
            if(over)UiTheme.rounded(g,x,y,tabWidth,25,UiTheme.alpha(UiTheme.ACCENT,.12f));
            if(tabWidth>=90){item(g,stack,x+7,y+4,1);styled(g,stack.getHoverName(),x+29,y+9,tabWidth-37,.85f);}
            else styled(g,stack.getHoverName(),x+6,y+9,tabWidth-12,.8f);
            hits.add(new Hit(x,y,tabWidth,25,()->activate(slot),slot));
            if(over)g.setTooltipForNextFrame(mc.font,stack,mx,my);
        }
    }
    private boolean navigation(Slot slot){
        if(auctionBrowser!=null&&auctionBrowser.owns(slot))return false;
        if(kind.auction())return MenuRules.auctionControl(slot.index,menu.getRowCount());
        if((kind==MenuRules.Kind.AUTOSELL||kind==MenuRules.Kind.BALTOP)&&slot.index>=(menu.getRowCount()-1)*9)return true;
        return MenuRules.navigation(slot.getItem().getHoverName().getString(),BuiltInRegistries.ITEM.getKey(slot.getItem().getItem()).toString());
    }
    private List<Slot> nativeEntries(String query){
        var result=new ArrayList<Slot>();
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
            String text=MenuRules.normalize(name+" "+Screen.getTooltipFromItem(mc,item).stream().map(Component::getString).reduce("",(a,b)->a+" "+b));
            if(text.contains(query))result.add(slot);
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
    private void transaction(GuiGraphicsExtractor g,int mx,int my){
        var l=layout;var controls=PurchaseRules.controls(purchaseCells(),menu.getRowCount()*9);
        var product=controls.product();if(product==null&&controls.confirm()!=null&&!controls.confirm().item().contains("stained_glass"))product=controls.confirm();
        int x=l.bodyX(),y=l.y()+72,w=l.bodyWidth(),h=l.height()-116;
        RpgSurfaces.frame(g,x,y,w,h,menuAccent(),1);
        if(product!=null){
            Slot slot=menu.slots.get(product.slot());selected=slot.index;
            item(g,slot.getItem(),x+12,y+12,2);styled(g,slot.getItem().getHoverName(),x+54,y+13,w-68,.95f);
            small(g,summary(slot.getItem()),x+54,y+30,w-68);
            if(inside(mx,my,x,y,w,48))g.setTooltipForNextFrame(mc.font,slot.getItem(),mx,my);
        }else small(g,"Waiting for purchase details…",x+12,y+17,w-24);
        if(controls.quantity()){
            String amount=PurchaseRules.quantityText(product);
            if(h>=135)small(g,amount.isEmpty()?(product==null?"Choose an amount":"Item stack: ×"+menu.slots.get(product.slot()).getItem().getCount()):"Quantity: "+amount,x+12,y+58,w-24);
            int gap=5,count=controls.amounts().size(),bw=Math.max(24,(w-24-(count-1)*gap)/Math.max(1,count)),ay=y+(h>=135?77:53);
            for(int i=0;i<count;i++){
                var cell=controls.amounts().get(i);transactionButton(g,cell,x+12+i*(bw+gap),ay,bw,cell.name(),mx,my);
            }
        }
        int by=y+h-30,bw=(w-29)/2;
        var confirm=controls.confirm()!=null?controls.confirm():controls.quantity()?product:null;
        var cancel=controls.cancel()!=null?controls.cancel():controls.extras().stream().filter(c->c.item().equals("minecraft:arrow")||c.item().equals("minecraft:barrier")).findFirst().orElse(null);
        if(cancel!=null)transactionButton(g,cancel,x+12,by,bw,controls.cancel()!=null?"Cancel":"Back",mx,my);
        if(confirm!=null)transactionButton(g,confirm,x+17+bw,by,bw,controls.quantity()?"Buy":"Confirm purchase",mx,my);
        else small(g,"Use the server controls below",x+12,by+8,w-24);
        int fx=l.x()+16,fy=l.y()+l.height()-28;
        var extras=controls.extras().stream().filter(c->c!=cancel).toList();
        for(int i=0;i<extras.size();i++){
            var cell=extras.get(i);int ax=fx+i*25;
            if(ax+22>l.x()+l.width()-16)break;
            Slot slot=menu.slots.get(cell.slot());UiTheme.rounded(g,ax,fy,22,21,inside(mx,my,ax,fy,22,21)?ClientSkin.RAISED:ClientSkin.PANEL);
            item(g,slot.getItem(),ax+3,fy+2,1);hits.add(new Hit(ax,fy,22,21,()->activate(slot),slot));
            if(inside(mx,my,ax,fy,22,21))g.setTooltipForNextFrame(mc.font,slot.getItem(),mx,my);
        }
        if(l.detail()>0)details(g,mx,my);
    }
    private void transactionButton(GuiGraphicsExtractor g,PurchaseRules.Cell cell,int x,int y,int w,String label,int mx,int my){
        Slot slot=menu.slots.get(cell.slot());button(g,x,y,w,21,label,()->{if(purchaseCell(slot).equals(cell))activate(slot);},mx,my,label.equals("Buy")||label.equals("Confirm purchase"));
        if(inside(mx,my,x,y,w,21))g.setTooltipForNextFrame(mc.font,slot.getItem(),mx,my);
    }
    private void card(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my){
        boolean hover=inside(mx,my,x,y,w,h);ItemStack stack=slot.getItem();
        if(kind==MenuRules.Kind.SHOP){
            if(hover||selected==slot.index)UiTheme.roundedRaw(g,x,y,w,h,hover?UiOptions.current.tint(ClientSkin.RAISED):UiOptions.current.tint(ClientSkin.PANEL));
            g.fill(x+8,y+h-1,x+w-8,y+h,UiTheme.LINE);
            item(g,stack,x+12,y+12,2.1f);
            styled(g,stack.getHoverName(),x+61,y+14,w-78,1.1f);
            small(g,summary(stack),x+61,y+36,w-78);
            hits.add(new Hit(x,y,w,h,()->activate(slot),slot));hover(g,slot,hover,mx,my);return;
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
    private void ore(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my){
        boolean over=inside(mx,my,x,y,w,h);ItemStack stack=slot.getItem();int rarity=RarityOutlines.color(stack);
        RpgSurfaces.card(g,x,y,w,h,over,selected==slot.index,RpgSurfaces.accent(stack));
        if(rarity!=0)UiTheme.roundedRaw(g,x+10,y+h-7,w-20,2,0xFF000000|rarity);
        float iconScale=Math.min(2,(h-36)/16f);
        item(g,stack,x+(w-(int)(16*iconScale))/2,y+8,iconScale);
        styled(g,stack.getHoverName(),x+8,y+h-23,w-16,.8f);
        hits.add(new Hit(x,y,w,h,()->activate(slot),slot));hover(g,slot,over,mx,my);
    }
    private void auction(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my){
        boolean over=inside(mx,my,x,y,w,h);ItemStack stack=slot.getItem();
        RpgSurfaces.card(g,x,y,w,h,over,selected==slot.index,RpgSurfaces.accent(stack));
        int rarity=RarityOutlines.color(stack);
        if(kiru.swing.ui.UiOptions.current.cardStyle!=kiru.swing.ui.SurfaceStyle.TEXT)RpgSurfaces.medallion(g,x+9,y+9,30,RpgSurfaces.accent(stack));item(g,stack,x+12,y+12,1.5f);
        if(stack.getCount()>1)kiru.swing.ui.RpgSurfaces.menuTitle(g,mc.font,"×"+stack.getCount(),x+44,y+(h>=90?18:29),.8f,UiTheme.MUTED);
        if(rarity!=0)UiTheme.roundedRaw(g,x+8,y+h-7,w-16,2,0xFF000000|rarity);
        if(h>=90)styled(g,stack.getHoverName(),x+9,y+45,w-18,.85f);
        else styled(g,stack.getHoverName(),x+45,y+12,w-54,.85f);
        String price=summary(stack);
        small(g,price.equals("View details")?"Inspect listing":price,x+9,y+h-18,w-18);
        hits.add(new Hit(x,y,w,h,()->activate(slot),slot));hover(g,slot,over,mx,my);
    }
    private void upgrade(GuiGraphicsExtractor g,List<Slot> group,int x,int y,int w,int h,int mx,int my){
        Slot main=group.getFirst(),action=group.getLast();
        var state=purchaseCell(action);boolean over=inside(mx,my,x,y,w,h);
        RpgSurfaces.card(g,x,y,w,h,over,false,menuAccent());
        if(kiru.swing.ui.UiOptions.current.cardStyle!=kiru.swing.ui.SurfaceStyle.TEXT)RpgSurfaces.medallion(g,x+10,y+10,32,menuAccent());
        upgradeIcon(g,main,x+14,y+14,24);
        styled(g,main.getItem().getHoverName(),x+52,y+12,w-66,1f);

        hover(g,main,over,mx,my);
        int bw=Math.min(270,w-66),by=y+h-29;
        upgradeButton(g,action,main.getItem(),x+52,by,bw,22,UpgradeRules.label(state),UpgradeRules.maxed(state),mx,my);
    }
    private void upgradeIcon(GuiGraphicsExtractor g,Slot slot,int x,int y,int size){
        String icon=UpgradeRules.icon(slot.getItem().getHoverName().getString());
        if(icon.isEmpty()&&kind==MenuRules.Kind.UPGRADES){
            var row=UpgradeRules.rows(purchaseCells(),"").stream().filter(r->r.action().slot()==slot.index).findFirst().orElse(null);
            if(row!=null)icon=UpgradeRules.icon(row.icon().name());
        }
        if(!icon.isEmpty())kiru.swing.hud.ServerIcons.draw(g,icon,x,y,size);else item(g,slot.getItem(),x,y,size/16f);
    }
    private void upgradeButton(GuiGraphicsExtractor g,Slot action,ItemStack icon,int x,int y,int w,int h,String label,boolean disabled,int mx,int my){
        boolean over=inside(mx,my,x,y,w,h);
        UiTheme.rounded(g,x,y,w,h,disabled?ClientSkin.CANVAS:over?ClientSkin.RAISED:ClientSkin.PANEL);
        String upgradeSprite=kind==MenuRules.Kind.UPGRADES?UpgradeRules.icon(icon.getHoverName().getString()):"";
        if(!upgradeSprite.isEmpty())kiru.swing.hud.ServerIcons.draw(g,upgradeSprite,x+5,y+(h-16)/2,16);else item(g,icon,x+5,y+(h-16)/2,1);
        float scale=Math.min(.8f,(w-32f)/Math.max(1,mc.font.width(label)));
        kiru.swing.ui.RpgSurfaces.menuTitle(g,mc.font,label,x+27,y+(h-(int)(9*scale))/2,scale,disabled?UiTheme.MUTED:UiTheme.TEXT);

        var expected=purchaseCell(action);
        if(!disabled)hits.add(new Hit(x,y,w,h,()->{if(purchaseCell(action).equals(expected))activate(action);},action));
        if(over){hover(g,action,true,mx,my);g.setTooltipForNextFrame(mc.font,action.getItem(),mx,my);}
    }
    private void details(GuiGraphicsExtractor g,int mx,int my){
        var l=layout;int x=l.x()+l.width()-l.detail()-16,y=l.bodyY(),w=l.detail(),h=l.height()-130-l.categoryHeight();
        Slot detailSlot=selected>=0&&selected<menu.getRowCount()*9?menu.slots.get(selected):auctionBrowser==null?null:auctionBrowser.slot(selected);
        if(detailSlot==null||detailSlot.getItem().isEmpty()){
            RpgSurfaces.frame(g,x,y,w,h,menuAccent(),1);
            small(g,"ITEM DETAILS",x+14,y+15,w-28);small(g,"Hover an item to inspect it",x+14,y+40,w-28);return;
        }
        ItemStack stack=detailSlot.getItem();
        RpgSurfaces.frame(g,x,y,w,h,menuAccent(),1);
        RpgSurfaces.showcase(g,stack,x+12,y+10,w-24,104,RpgSurfaces.accent(stack));
        if(kind==MenuRules.Kind.UPGRADES)upgradeIcon(g,menu.slots.get(selected),x+w/2-26,y+30,52);
        styled(g,stack.getHoverName(),x+16,y+126,w-32,1.05f);
        RpgSurfaces.rule(g,x+16,y+148,w-32,RpgSurfaces.accent(stack));
        record Line(net.minecraft.util.FormattedCharSequence text,float scale,kiru.swing.ui.LoreSections.Kind kind){}
        var lines=new ArrayList<Line>();
        var tooltip=Screen.getTooltipFromItem(mc,stack);
        for(int i=1;i<tooltip.size();i++){
            var line=tooltip.get(i);
            if(line.getString().codePoints().anyMatch(c->Character.getType(c)==Character.PRIVATE_USE)){
                lines.add(new Line(RpgSurfaces.dossier(line.getVisualOrderText()),Math.min(1,(w-28f)/Math.max(1,mc.font.width(line))),kiru.swing.ui.LoreSections.classify(line.getString())));
            }else for(var wrapped:mc.font.split(RpgSurfaces.dossierComponent(line),w-28))lines.add(new Line(RpgSurfaces.dossier(wrapped),1,kiru.swing.ui.LoreSections.classify(line.getString())));
        }
        int capacity=Math.max(1,(h-186)/12);detailScroll=Math.clamp(detailScroll,0,Math.max(0,lines.size()-capacity));
        int offset=(int)kiru.swing.ui.UiMotion.value(this,"lore:"+selected,detailScroll*12);
        g.enableScissor(x+14,y+164,x+w-14,y+164+capacity*12);
        for(int i=Math.max(0,offset/12);i<Math.min(lines.size(),offset/12+capacity+2);i++){
            var line=lines.get(i);int rowY=y+164+i*12-offset;
            if(line.kind()==kiru.swing.ui.LoreSections.Kind.STAT)g.fill(x+10,rowY-1,x+w-10,rowY+10,UiOptions.current.tint(ClientSkin.RAISED));
            if(line.kind()==kiru.swing.ui.LoreSections.Kind.REQUIREMENT||line.kind()==kiru.swing.ui.LoreSections.Kind.HEADING)g.fill(x+9,rowY,x+10,rowY+9,RpgSurfaces.accent(stack));
            g.pose().pushMatrix();g.pose().translate(x+14,rowY);g.pose().scale(line.scale(),line.scale());
            kiru.swing.i18n.FrenchUI.draw(g,mc.font,line.text(),0,0,UiTheme.MUTED,false);g.pose().popMatrix();
        }
        g.disableScissor();
        small(g,lines.size()>capacity?"Scroll for more details":auctionBrowser!=null&&auctionBrowser.owns(detailSlot)?"Annonce m\u00e9moris\u00e9e":"Server item · live details",x+14,y+h-15,w-28);
    }
    private void hover(GuiGraphicsExtractor g,Slot slot,boolean over,int mx,int my){
        if(!over)return;
        kiru.swing.ui.ShulkerPreview.offer(slot.getItem(),mx,my);
        for(var hit:hits)if(hit.slot==slot&&hit.contains(mx,my)){kiru.swing.ui.TooltipPainter.anchor(hit.x,hit.y,hit.w,hit.h);break;}
        if(selected!=slot.index){selected=slot.index;detailScroll=0;}
        if(layout.detail()==0)g.setTooltipForNextFrame(mc.font,slot.getItem(),mx,my);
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
    private void leader(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my){
        boolean over=inside(mx,my,x,y,w,h);var stack=slot.getItem();
        RpgSurfaces.card(g,x,y,w,h,over,false,menuAccent());item(g,stack,x+12,y+13,1.5f);
        styled(g,stack.getHoverName(),x+49,y+15,w-65,1);small(g,summary(stack),x+49,y+34,w-65);
        hits.add(new Hit(x,y,w,h,()->activate(slot),slot));hover(g,slot,over,mx,my);
    }
    private void prestige(GuiGraphicsExtractor g,Slot slot,int x,int y,int w,int h,int mx,int my){
        var stack=slot.getItem();RpgSurfaces.card(g,x,y,w,h,inside(mx,my,x,y,w,h),false,RpgSurfaces.GOLD);
        int size=Math.clamp(h-58,24,64),textX=x+size+38;
        RpgSurfaces.medallion(g,x+17,y+14,size+12,RpgSurfaces.GOLD);item(g,stack,x+23,y+20,size/16f);
        styled(g,stack.getHoverName(),textX,y+21,w-(textX-x)-18,1.2f);
        if(h>135){int cy=y+45;var lore=Screen.getTooltipFromItem(mc,stack);for(int i=1;i<lore.size()&&cy<y+h-44;i++){
            if(lore.get(i).getString().isBlank())continue;
            styled(g,lore.get(i),textX,cy,w-(textX-x)-18,.85f);cy+=14;
        }}
        button(g,x+w-142,y+h-31,125,22,"Prestige",()->activate(slot),mx,my);
        if(inside(mx,my,x,y,w,h))g.setTooltipForNextFrame(mc.font,stack,mx,my);
    }
    private int menuAccent(){return kind==null?UiTheme.ACCENT:switch(kind){case ORES -> RpgSurfaces.STEEL;case UPGRADES,PRESTIGE -> RpgSurfaces.GOLD;case ENDER_CHEST -> RpgSurfaces.ENDER;default -> UiTheme.ACCENT;};}
    private String section(){return switch(kind){
        case SERVERS,ORES -> "EXPLORATION";
        case UPGRADES,PRESTIGE -> "PROGRESSION";
        case SHOP,AUCTIONS,MY_AUCTIONS,SELL,AUTOSELL,BALTOP,PURCHASE_CONFIRM,QUANTITY -> "COMMERCE";
        default -> "INVENTAIRE";
    };}
    private void button(GuiGraphicsExtractor g,int x,int y,int w,int h,String label,Runnable action,int mx,int my){button(g,x,y,w,h,label,action,mx,my,false);}
    private void button(GuiGraphicsExtractor g,int x,int y,int w,int h,String label,Runnable action,int mx,int my,boolean primary){
        float hover=kiru.swing.ui.UiMotion.value(this,"button:"+x+":"+y,inside(mx,my,x,y,w,h)?1:0);
        RpgSurfaces.card(g,x,y,w,h,hover>.1f,primary,menuAccent());
        String navigationLabel=label;
        label=kiru.swing.i18n.FrenchUI.text(label);
        int textWidth=mc.font.width(RpgSurfaces.caption(label));float scale=Math.min(.9f,(w-12f)/Math.max(1,textWidth));
        RpgSurfaces.label(g,label,x+(int)((w-textWidth*scale)/2),y+(h-9)/2,w-8,scale,primary?RpgSurfaces.GOLD:UiTheme.TEXT,false);
        hits.add(new Hit(x,y,w,h,()->{kiru.swing.ui.MenuTransitions.navigationButton(navigationLabel);action.run();},null));
    }
    private void item(GuiGraphicsExtractor g,ItemStack stack,int x,int y,float scale){g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);g.item(stack,0,0);g.pose().popMatrix();}
    private void styled(GuiGraphicsExtractor g,Component text,int x,int y,int w,float max){
        if(w<=0)return;
        float scale=Math.max(.8f,max);var styled=RpgSurfaces.dossierComponent(text);
        net.minecraft.network.chat.FormattedText shown=styled;
        if(mc.font.width(styled)*scale>w){
            int limit=Math.max(1,(int)(w/scale)-mc.font.width("..."));
            shown=net.minecraft.network.chat.FormattedText.composite(mc.font.substrByWidth(styled,limit),Component.literal("..."));
        }
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);
        g.text(mc.font,net.minecraft.locale.Language.getInstance().getVisualOrder(shown),0,0,UiTheme.TEXT,false);g.pose().popMatrix();
    }
    private void small(GuiGraphicsExtractor g,String text,int x,int y,int w){kiru.swing.ui.RpgSurfaces.menuTitle(g,mc.font,kiru.swing.i18n.FrenchUI.trim(mc.font,text,Math.max(1,(int)(w/.75))),x,y,.75f,UiTheme.MUTED);}
    private static boolean inside(double mx,double my,int x,int y,int w,int h){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
}
