package kiru.swing.menus;

import java.util.*;
import kiru.swing.modules.RarityOutlines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;


public final class AuctionBrowser {
    private record Listing(int page,int source,Slot snapshot,String text) {}
    private String filteredQuery;
    private List<Slot> filtered=List.of(),allSlots=List.of();
    private List<List<Slot>> allGroups=List.of(),filteredGroups=List.of();
    private static AuctionBrowser active;
    private final String context;
    private final AuctionPages<Listing> pages=new AuctionPages<>();
    private final Map<Integer,Listing> listings=new HashMap<>();
    private ChestMenu menu;
    private long revision=-1,lastSeen;
    private ServerMenuView.Click click;
    private Listing pending;
    private String query="",notice="";
    private int localPage,selected=-1,detailScroll;
    private boolean focused;
    private final kiru.swing.ui.ListScroll scroll=new kiru.swing.ui.ListScroll();
    record Place(kiru.swing.ui.ListScroll.Position position,int selected){}
    private Place searchOrigin;
    Place searchOrigin(){return searchOrigin;}
    void searchOrigin(Place place){searchOrigin=place;}
    AuctionInspection inspected;
    private AuctionBrowser(String context){this.context=context;}
    public static AuctionBrowser attach(ChestMenu menu,String title,MenuRules.Kind kind,ServerMenuView.Click click){
        var mc=Minecraft.getInstance();
        String context=ServerMenus.key(kind.name(),menu.getRowCount())+"|"+mc.player.getUUID()+"|"+System.identityHashCode(mc.getConnection());
        long now=System.nanoTime();
        if(active==null||!active.context.equals(context)||now-active.lastSeen>5_000_000_000L)active=new AuctionBrowser(context);
        var browser=active;
        if(browser.menu!=menu){browser.menu=menu;browser.revision=-1;}
        browser.click=click;browser.lastSeen=now;
        return browser;
    }
    public static void close(){active=null;}
    public static boolean backgroundTransition(Screen old,Screen next){
        if(active==null||old==null||next==null||!pagesPending())return false;
        var before=MenuRules.title(old.getTitle().getString());var after=MenuRules.title(next.getTitle().getString());
        return before!=null&&before.auction()&&before==after;
    }
    private static boolean pagesPending(){return active.pages.waiting()||active.refreshDeadline!=0;}

    public kiru.swing.ui.ListScroll scroll(){return scroll;}
    public String query(){return query;}
    public int localPage(){return localPage;}
    public int selected(){return selected;}
    public int detailScroll(){return detailScroll;}
    public void details(int selected,int detailScroll){this.selected=selected;this.detailScroll=detailScroll;}
    public boolean focused(){return focused;}
    public void view(String query,int localPage,boolean focused){this.query=query;this.localPage=localPage;this.focused=focused;}
    public Slot slot(int id){var listing=listings.get(id);return listing==null?null:listing.snapshot;}
    public boolean owns(Slot slot){return slot.index>=1000;}
    int settledListingCount(){return pages.loaded()>0&&pages.loaded()>=pages.total()?allSlots.size():-1;}
    public String status(){
        if(!notice.isEmpty())return notice;
        if(pages.loaded()==0)return "Chargement des annonces…";
        int count=allSlots.size();
        String label=count+(count==1?" annonce chargée":" annonces chargées");
        if(pages.loaded()>=pages.total())return label;
        return label+" · "+pages.loaded()+" / "+pages.total()+" pages serveur"+(pages.stopped()?" · liste partielle":"");
    }
    public void interact(){pages.interact(System.nanoTime());}
    public void select(Slot slot){
        Listing listing=listings.get(slot.index);
        if(listing==null||!AuctionListingIdentity.matches(slot.getItem(),listing.snapshot.getItem())){notice="Annonce actualis\u00e9e. S\u00e9lectionnez-la de nouveau.";return;}
        pending=listing;notice="V\u00e9rification de l'annonce\u2026";pages.resume();

        if(pages.current()==listing.page&&!pages.waiting()){
            var refresh=control(0);
            if(refresh!=null){revision=ServerMenus.contentRevision(menu.containerId);pages.interact(System.nanoTime());click.click(refresh,refresh.index,0,ContainerInput.PICKUP);refreshDeadline=System.nanoTime()+4_000_000_000L;return;}

            validate();
        }
    }
    private long refreshDeadline;
    public void tick(String title){
        if(!kiru.swing.modules.RemoteModules.allowed("servermenus"))return;
        long now=System.nanoTime();lastSeen=now;
        if(menu==null||Minecraft.getInstance().player==null||Minecraft.getInstance().player.containerMenu!=menu)return;
        if(kiru.swing.ui.ShulkerPreview.active(Minecraft.getInstance().gui.screen())){pages.interact(now);return;}
        long latest=ServerMenus.contentRevision(menu.containerId);
        String pageText=MenuRules.sourcePage(title);
        if(pageText.isEmpty())return;
        String[] numbers=pageText.split(" / ");int page,total;
        try{page=Integer.parseInt(numbers[0]);total=Integer.parseInt(numbers[1]);}catch(RuntimeException ignored){return;}
        if(latest!=revision&&latest>0&&!ServerMenus.loading(menu.containerId)&&ServerMenus.settled(menu.containerId,now)){
            revision=latest;
            var snapshot=new SimpleContainer(menu.getRowCount()*9);var entries=new ArrayList<Listing>();
            for(int i=9;i<(menu.getRowCount()-1)*9;i++){
                ItemStack stack=menu.slots.get(i).getItem();if(stack.isEmpty())continue;
                snapshot.setItem(i,stack.copy());Slot slot=new Slot(snapshot,i,0,0);slot.index=1000+(page-1)*54+i;
                String text=stack.getHoverName().getString()+" "+String.join(" ",Screen.getTooltipFromItem(Minecraft.getInstance(),stack).stream().map(c->c.getString()).toList());
                entries.add(new Listing(page,i,slot,AuctionRules.searchText(text,RarityOutlines.glyphNames())));
            }
            if(pages.accept(page,total,entries,now)){
                filteredQuery=null;listings.clear();var loaded=pages.entries();for(var entry:loaded)listings.put(entry.snapshot.index,entry);
                allSlots=loaded.stream().map(Listing::snapshot).toList();allGroups=allSlots.stream().map(List::of).toList();
                if(pending!=null&&pages.current()==pending.page&&!pages.waiting()){refreshDeadline=0;validate();return;}
            }
        }
        if(refreshDeadline!=0){if(now>refreshDeadline){pending=null;refreshDeadline=0;notice="Actualisation indisponible. Rouvrez l'annonce.";}return;}
        int direction=pages.direction(pending==null?0:pending.page,now);
        if(pages.stopped()&&pending!=null){pending=null;notice="Cette page n'est plus disponible.";}
        if(direction==0)return;
        var control=control(direction);
        if(control==null){pages.unavailable();pending=null;notice="";return;}
        pages.requested(direction,now);click.click(control,control.index,0,ContainerInput.PICKUP);
    }
    private Slot control(int direction){
        for(int i=(menu.getRowCount()-1)*9;i<menu.getRowCount()*9;i++){
            Slot slot=menu.slots.get(i);if(!slot.hasItem())continue;
            var lore=slot.getItem().get(DataComponents.LORE);
            String text=slot.getItem().getHoverName().getString()+" "+(lore==null?"":String.join(" ",lore.lines().stream().map(c->c.getString()).toList()));
            if(AuctionRules.direction(text)==direction&&(direction!=0||AuctionRules.refresh(text)))return slot;
        }
        return null;
    }
    private void validate(){
        Listing wanted=pending;pending=null;
        if(wanted==null)return;
        int start=9,end=(menu.getRowCount()-1)*9;
        var live=new ArrayList<ItemStack>();for(int i=start;i<end;i++)live.add(menu.slots.get(i).getItem());
        int found=AuctionListingIdentity.locate(wanted.snapshot.getItem(),live,wanted.source-start);
        if(found>=0){
            notice="";pages.interact(System.nanoTime());Slot slot=menu.slots.get(start+found);

            click.click(slot,slot.index,0,ContainerInput.PICKUP);
        }else{
            notice=found==AuctionListingIdentity.AMBIGUOUS?"Plusieurs annonces identiques. Sélectionnez l’annonce actualisée.":"Annonce introuvable après actualisation. Sélectionnez une annonce actualisée.";

            var old=wanted.snapshot.getItem();var atSource=menu.slots.get(wanted.source).getItem();
            var differences=new ArrayList<String>();
            if(!atSource.isEmpty())for(var type:net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE)if(!java.util.Objects.equals(old.get(type),atSource.get(type)))differences.add(net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type).toString());
            com.mojang.logging.LogUtils.getLogger().info("Listing validation: page={}, source={}, result={}, changed_components={}",wanted.page,wanted.source,found,differences);
        }
    }
    public List<List<Slot>> groups(String query){entries(query);return query.isBlank()?allGroups:filteredGroups;}
    public List<Slot> entries(String query){
        if(query.isBlank())return allSlots;
        if(!query.equals(filteredQuery)){
            filteredQuery=query;
            var tokens=AuctionRules.searchTokens(query);
            filtered=pages.entries().stream().filter(entry->AuctionRules.matchesSearch(entry.text,tokens)).map(Listing::snapshot).toList();
            filteredGroups=filtered.stream().map(List::of).toList();
        }
        return filtered;
    }
}
