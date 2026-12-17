package kiru.swing.craft;

import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.multiplayer.ClientLevel;
import kiru.swing.hud.DropTitleRenderer;
import kiru.swing.stats.SessionBook;


public final class CraftingTracker {
    private static final com.google.gson.Gson GSON=new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE=FabricLoader.getInstance().getGameDir().resolve("kiru/crafting.json");
    private static final ExecutorService WRITER=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"Kiru crafting saves");t.setDaemon(true);return t;});
    private static CraftData data=new CraftData();private static CraftData.Profile profile=new CraftData.Profile();
    private static String context="",openSource="";private static int menuId=-1,ticks;private static boolean dirty,prompt;
    private static final StorageIntent intent=new StorageIntent();
    private static final WorldStorageIndex worldStorage=new WorldStorageIndex();
    private static Object observedLevel,observedPlayer;
    private static final ItemStack[] lastInventory=new ItemStack[37];
    private static boolean inventoryKnown;
    private static long nextSave,usedAt;private static BlockPos usedPos;private static String usedDimension="";private static ItemStack usedHeld=ItemStack.EMPTY;
    public static Map<String,Long> inventory=Map.of(),stored=Map.of(),owned=Map.of();
    public static int unknownShulkers;public static volatile String error="";
    public static void initialize(){try{if(Files.exists(FILE)){var loaded=GSON.fromJson(Files.readString(FILE),CraftData.class);if(loaded!=null){loaded.sanitize();data=loaded;}}}catch(Exception e){error="Storage history could not be loaded";try{Files.copy(FILE,FILE.resolveSibling("crafting-unreadable-"+System.currentTimeMillis()+".json"));}catch(Exception ignored){}}}
    public static CraftData.Profile profile(){return profile;}
    private static String identity(){var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null)return "";var server=mc.getCurrentServer();return mc.player.getUUID()+"|"+(server==null?"singleplayer:"+(mc.getSingleplayerServer()==null?mc.level.dimension().toString():mc.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize().toString()):server.ip);}
    private static void syncContext(){
        var client=Minecraft.getInstance();
        if(observedLevel==client.level&&observedPlayer==client.player)return;
        observedLevel=client.level;
        observedPlayer=client.player;
        inventoryKnown=false;
        Arrays.fill(lastInventory,null);
        String key=identity();if(!key.equals(context)){context=key;profile=key.isEmpty()?new CraftData.Profile():data.profiles.computeIfAbsent(key,k->new CraftData.Profile());menuId=-1;openSource="";intent.clear();usedAt=0;usedPos=null;usedHeld=ItemStack.EMPTY;prompt=false;unknownShulkers=0;inventory=Map.of();stored=Map.of();owned=Map.of();}
        if(profile.extra==null)profile.extra=new LinkedHashMap<>();if(profile.storage==null)profile.storage=new LinkedHashMap<>();if(profile.items==null)profile.items=new LinkedHashMap<>();
        indexStorage();
        if(!CraftRecipes.ITEMS.containsKey(profile.pinned))profile.pinned="";profile.target=Math.clamp(profile.target,1,1_000_000);
    }
    public static void tick(){
        if(!kiru.swing.modules.RemoteModules.allowed("crafting")){intent.clear();usedAt=0;openSource="";menuId=-1;return;}
        var mc=Minecraft.getInstance();syncContext();
        if(dirty&&System.nanoTime()>nextSave){flush();nextSave=System.nanoTime()+5_000_000_000L;}
        if(mc.player==null||mc.level==null)return;
        if(mc.player.containerMenu.containerId!=menuId){menuId=mc.player.containerMenu.containerId;openSource="";}
        if(++ticks%5==0)refresh(false);
        if(prompt&&mc.gui.screen()==null){prompt=false;mc.gui.hud.resetTitleTimes();mc.gui.hud.setTitle(kiru.swing.i18n.FrenchUI.component("Run /ec once"));mc.gui.hud.setSubtitle(kiru.swing.i18n.FrenchUI.component("Open shulkers too"));}
    }
    public static void pin(String id,long target){profile.pinned=id;profile.target=Math.clamp(target,1,1_000_000);dirty=true;prompt=true;refresh();}
    public static void unpin(){profile.pinned="";prompt=false;dirty=true;}
    private static void indexStorage(){
        var level=Minecraft.getInstance().level;
        worldStorage.rebuild(profile.storage.keySet(),level==null?null:level.dimension().toString());
    }
    public static void changed(){indexStorage();dirty=true;refresh();}
    public static void command(String command){syncContext();var mc=Minecraft.getInstance();var held=mc.player==null?ItemStack.EMPTY:mc.player.getMainHandItem();long now=System.nanoTime();intent.command(command,shulker(held),now);boolean linked=intent.matches(StorageIntent.Kind.HELD_SHULKER,now);usedHeld=linked?held.copy():ItemStack.EMPTY;usedAt=linked?now:0;usedPos=null;}
    public static void heldUse(ItemStack stack){if(!shulker(stack))return;syncContext();usedHeld=stack.copy();usedAt=System.nanoTime();usedPos=null;intent.request(StorageIntent.Kind.HELD_SHULKER,usedAt);}
    public static void use(BlockPos pos,ItemStack held){syncContext();intent.clear();var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null)return;usedAt=System.nanoTime();usedPos=pos.immutable();usedDimension=mc.level.dimension().toString();usedHeld=held.copy();if(shulker(usedHeld)&&mc.level.getBlockState(pos).getMenuProvider(mc.level,pos)==null)intent.request(StorageIntent.Kind.HELD_SHULKER,usedAt);if(mc.level.getBlockState(pos).getBlock() instanceof EnderChestBlock)intent.request(StorageIntent.Kind.ENDER,usedAt);}
    public static void contents(int id,boolean full){
        if(!kiru.swing.modules.RemoteModules.allowed("crafting"))return;
        syncContext();
        var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null||!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)||mc.player.containerMenu==mc.player.inventoryMenu||screen.getMenu().containerId!=id)return;
        if(menuId!=id){menuId=id;openSource="";}if(!full&&openSource.isEmpty())return;
        if(openSource.isEmpty()){
            String title=kiru.swing.modules.RarityRules.normalize(screen.getTitle().getString());var source=new CraftData.Storage();
            if(intent.matches(StorageIntent.Kind.ENDER,System.nanoTime())||List.of("ender_chest","enderchest","coffre_de_l_ender","coffre_de_ender").contains(title)){openSource="ender";source.kind="ender";source.name="Ender Chest";intent.clear();}
            else if(intent.matches(StorageIntent.Kind.HELD_SHULKER,System.nanoTime())||screen instanceof ShulkerBoxScreen||screen.getMenu() instanceof net.minecraft.world.inventory.ShulkerBoxMenu||title.contains("shulker")){
                intent.clear();boolean recent=System.nanoTime()-usedAt<10_000_000_000L;
                if(recent&&usedPos!=null&&usedDimension.equals(mc.level.dimension().toString())&&mc.level.getBlockState(usedPos).getBlock() instanceof ShulkerBoxBlock){source.kind="world";source.position=usedPos.asLong();source.dimension=usedDimension;source.name="Shulker "+usedPos.getX()+", "+usedPos.getY()+", "+usedPos.getZ();openSource="world:"+usedDimension+":"+source.position;}
                else if(recent&&shulker(usedHeld)){source.kind="carried";source.heldIdentity=boxIdentity(usedHeld);source.name=usedHeld.getHoverName().getString();openSource="carried:"+source.heldIdentity;}
                else{source.kind="unlinked";source.included=false;source.name="Unlinked shulker / "+screen.getTitle().getString();openSource="unlinked:"+UUID.randomUUID();}
            }else return;
            profile.storage.putIfAbsent(openSource,source);while(profile.storage.size()>128)profile.storage.remove(profile.storage.keySet().iterator().next());
            indexStorage();
        }
        var source=profile.storage.get(openSource);if(source==null)return;
        var counts=new LinkedHashMap<String,Long>();var boxes=new LinkedHashMap<String,Long>();
        for(var slot:screen.getMenu().slots)if(slot.container!=mc.player.getInventory()&&!slot.isFake())scan(slot.getItem(),counts,boxes,0);
        source.counts=counts;source.direct=new LinkedHashMap<>(counts);source.unknownBoxes=boxes;source.updated=System.currentTimeMillis();dirty=true;refresh();
    }
    public static void blockUpdate(ClientLevel level,BlockPos pos,BlockState replacement){
        var mc=Minecraft.getInstance();
        if(level!=mc.level||replacement.getBlock() instanceof ShulkerBoxBlock)return;
        if(observedLevel!=level||observedPlayer!=mc.player)syncContext();
        var key=worldStorage.remove(pos.asLong());
        if(key!=null&&profile.storage.remove(key)!=null){dirty=true;inventoryKnown=false;}
    }
    private static boolean shulker(ItemStack stack){return !stack.isEmpty()&&stack.getItem() instanceof BlockItem block&&block.getBlock() instanceof ShulkerBoxBlock;}
    private static String boxIdentity(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem())+"|"+stack.getHoverName().getString()+"|"+Objects.toString(stack.get(DataComponents.CUSTOM_DATA),"")+"|"+Objects.toString(stack.get(DataComponents.ITEM_MODEL),"");}
    private static void scan(ItemStack stack,Map<String,Long> counts,Map<String,Long> boxes,int depth){scan(stack,counts,boxes,depth,1);}
    private static void scan(ItemStack stack,Map<String,Long> counts,Map<String,Long> boxes,int depth,long multiplier){
        if(stack.isEmpty()||depth>3)return;String material=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();var modelId=stack.get(DataComponents.ITEM_MODEL);String model=modelId==null?"":modelId.toString(),id=CraftRecipes.identify(material,model);
        if(stack.has(DataComponents.CUSTOM_NAME)&&(id.isEmpty()||CraftRecipes.ITEMS.get(id).model().isEmpty())
                &&(model.isEmpty()||model.equals(material)||model.startsWith("nexo:")||model.startsWith("minerite:"))){
            var named=CraftRecipes.namedResource(stack.getHoverName().getString(),kiru.swing.modules.RarityOutlines.glyphNames());
            if(!named.isEmpty())id=named;
        }
        if(!id.isEmpty()){counts.merge(id,multiplier*stack.getCount(),Long::sum);var previous=profile.items.get(id);String title=DropTitleRenderer.encode(stack.getHoverName());if(previous==null||!Objects.equals(previous.titleJson,title)){var item=new SessionBook.Drop(material,model,stack.getHoverName().getString());item.titleJson=title;profile.items.put(id,item);dirty=true;}}
        if(shulker(stack)){var contents=stack.get(DataComponents.CONTAINER);if(contents!=null)contents.nonEmptyItemCopyStream().forEach(child->scan(child,counts,boxes,depth+1,multiplier*stack.getCount()));else boxes.merge(boxIdentity(stack),multiplier*stack.getCount(),Long::sum);}
    }
    // Explicit storage edits force recomputation even if no bag slot changed.
    public static void refresh(){refresh(true);}
    private static void refresh(boolean force){
        var mc=Minecraft.getInstance();if(mc.player==null)return;
        boolean changed=!inventoryKnown;
        for(int i=0;i<lastInventory.length;i++){
            var stack=i==36?mc.player.getOffhandItem():mc.player.getInventory().getItem(i);
            if(lastInventory[i]==null||!ItemStack.matches(stack,lastInventory[i])){
                lastInventory[i]=stack.copy();
                changed=true;
            }
        }
        if(!force&&!changed)return;
        inventoryKnown=true;
        var live=new LinkedHashMap<String,Long>();var boxes=new LinkedHashMap<String,Long>();
        for(var stack:lastInventory)scan(stack,live,boxes,0);
        var totals=StorageTotals.combine(profile,live,boxes);inventory=Map.copyOf(live);stored=totals.storage();owned=totals.owned();unknownShulkers=totals.unknown();
    }
    public static Component title(String id){var seen=profile.items.get(id);return seen==null?kiru.swing.i18n.FrenchUI.component(CraftRecipes.ITEMS.get(id).name()):DropTitleRenderer.title(seen);}
    public static ItemStack icon(String id){var seen=profile.items.get(id);var recipe=CraftRecipes.ITEMS.get(id);String material=seen==null?recipe.material():seen.item,model=seen==null?recipe.model():seen.model;var stack=new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(material)));if(!model.isBlank()){var idModel=Identifier.parse(model);if(Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(idModel.getNamespace(),"items/"+idModel.getPath()+".json")).isPresent())stack.set(DataComponents.ITEM_MODEL,idModel);}return stack;}
    private static void flush(){if(WRITER.isShutdown())return;String json=GSON.toJson(data);dirty=false;WRITER.submit(()->{try{Files.createDirectories(FILE.getParent());var temp=FILE.resolveSibling("crafting.tmp");Files.writeString(temp,json);Files.move(temp,FILE,StandardCopyOption.REPLACE_EXISTING);error="";}catch(Exception e){error="Crafting data could not be saved";}});}
    public static void shutdown(){if(WRITER.isShutdown())return;flush();WRITER.shutdown();try{WRITER.awaitTermination(3,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}}
}
