package kiru.swing.menus;

import java.util.LinkedHashMap;
import java.util.Map;
import kiru.swing.modules.ModuleSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ServerMenus {
    public static final class Settings {
        public boolean enabled=true,servers=true,shop=true,ores=true,upgrades=true,auctions=true,myAuctions=true;
        public boolean sell=true,baltop=true,autosell=true,enderChest=true,prestige=true,crafting=true;
        public boolean purchases=true;
        public Map<String,String> bindings=new LinkedHashMap<>();
        public boolean enabled(MenuRules.Kind kind){return switch(kind){case SERVERS->servers;case SHOP->shop;case ORES->ores;case UPGRADES->upgrades;case AUCTIONS->auctions;case MY_AUCTIONS->myAuctions;case SELL->sell;case BALTOP->baltop;case AUTOSELL->autosell;case ENDER_CHEST->enderChest;case PRESTIGE->prestige;case CRAFTING->crafting;case PURCHASE_CONFIRM,QUANTITY->purchases;};}
    }
    private static MenuRules.Kind pending;
    private static long until;
    private static int claimed=-1;
    private static String oreSelection="";
    private static int opening=-1;
    private static boolean received;
    private static long openedAt;
    private static final Map<Integer,Long> contentRevisions=new LinkedHashMap<>();
    private static final Map<Integer,Long> contentChanges=new LinkedHashMap<>();
    private static long revisionSequence;
    public static long contentRevision(int id){return contentRevisions.getOrDefault(id,0L);}
    public static void opened(int id){opening=id;received=false;openedAt=System.nanoTime();contentRevisions.remove(id);contentChanges.remove(id);}
    public static void contents(int id){if(id==opening)received=true;slotContents(id);}
    public static void slotContents(int id){if(id<0)return;contentRevisions.put(id,++revisionSequence);contentChanges.put(id,System.nanoTime());if(contentRevisions.size()>128){int oldest=contentRevisions.keySet().iterator().next();contentRevisions.remove(oldest);contentChanges.remove(oldest);}}
    public static boolean settled(int id,long now){return now-contentChanges.getOrDefault(id,0L)>=100_000_000L;}
    public static void claim(int id){claimed=id;}
    public static boolean loading(int id){return id==opening&&!received&&System.nanoTime()-openedAt<1_000_000_000L;}
    public static MenuRules.Kind initialKind(String title){
        var kind=MenuRules.title(title);
        if(MenuRules.storageOrConfirmation(title)&&kind!=MenuRules.Kind.ENDER_CHEST&&(kind==null||!kind.transaction()))return null;
        if(kind==null&&System.nanoTime()<until&&(claimed==-1||claimed==opening))kind=pending;
        return kind!=null&&settings().enabled(kind)?kind:null;
    }
    public static void navigation(MenuRules.Kind kind){pending=kind;until=System.nanoTime()+5_000_000_000L;claimed=-1;}
    public static Settings settings(){
        if(ModuleSettings.data.serverMenus==null)ModuleSettings.data.serverMenus=new Settings();
        if(ModuleSettings.data.serverMenus.bindings==null)ModuleSettings.data.serverMenus.bindings=new LinkedHashMap<>();
        return ModuleSettings.data.serverMenus;
    }
    public static boolean eligible(){
        var server=Minecraft.getInstance().getCurrentServer();
        return kiru.swing.modules.RemoteModules.allowed("servermenus")&&settings().enabled&&server!=null&&server.ip.toLowerCase(java.util.Locale.ROOT).contains("minerite");
    }
    public static String key(String title,int rows){
        var server=Minecraft.getInstance().getCurrentServer();
        return (server==null?"":server.ip.toLowerCase(java.util.Locale.ROOT))+"|"+rows+"|"+title;
    }
    private static String bindingKey(String title,ChestMenu menu){

        String key=key(title,menu.getRowCount());
        if(MenuRules.normalize(title).replaceAll("[\\p{Co}\\s]", "").isEmpty()){
            var shape=new StringBuilder();
            for(int i=0;i<menu.getRowCount()*9;i++)if(!menu.slots.get(i).getItem().isEmpty())shape.append(i).append(',');
            key+="|"+shape;
        }
        return key;
    }
    public static void command(String command){
        oreSelection="";
        pending=MenuRules.command(command);until=System.nanoTime()+5_000_000_000L;claimed=-1;
    }
    public static void oreCategoryClick(String category){
        oreSelection=category;pending=MenuRules.Kind.ORES;until=System.nanoTime()+5_000_000_000L;claimed=-1;
    }
    public static String oreSelection(){return pending==MenuRules.Kind.ORES&&System.nanoTime()<until?oreSelection:"";}
    public static MenuRules.Kind identify(String title,ChestMenu menu){
        if(!eligible())return null;
        MenuRules.Kind result=MenuRules.title(title);
        if(MenuRules.storageOrConfirmation(title)&&result!=MenuRules.Kind.ENDER_CHEST&&(result==null||!result.transaction()))return null;
        String binding=settings().bindings.get(bindingKey(title,menu));
        if(binding!=null)try{result=MenuRules.Kind.valueOf(binding);}catch(IllegalArgumentException ignored){}
        if(result==null&&menu.getRowCount()>=3){
            var slots=new java.util.ArrayList<Integer>();var names=new java.util.ArrayList<String>();
            for(int i=0;i<menu.getRowCount()*9;i++)if(!menu.slots.get(i).getItem().isEmpty()){
                slots.add(i);names.add(menu.slots.get(i).getItem().getHoverName().getString());
            }
            boolean barrier=menu.getRowCount()==6&&BuiltInRegistries.ITEM.getKey(menu.slots.get(49).getItem().getItem()).toString().equals("minecraft:barrier");
            result=MenuRules.contents(slots,names,barrier);
        }
        if(result==null&&pending!=null&&System.nanoTime()<until&&(claimed==-1||claimed==menu.containerId)){
            result=pending;claimed=menu.containerId;
        }
        return result!=null&&settings().enabled(result)?result:null;
    }
    public static void bind(String title,ChestMenu menu,MenuRules.Kind kind){
        settings().bindings.put(bindingKey(title,menu),kind.name());ModuleSettings.save();
    }
}
