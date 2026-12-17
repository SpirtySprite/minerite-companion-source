package fr.minerite.uilab;

import fr.minerite.companion.api.CompanionApi;
import java.nio.file.Path;
import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import kiru.swing.menus.*;
import kiru.swing.modules.AutoMining;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.ui.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;

public final class RpgMenuSmoke {
    private static boolean started,done;
    private static int age,lastObservedAge=-1,ticksWithoutProgress,initialLapisBlocks;
    private static ItemStack pickaxe;
    private static kiru.swing.hud.PanelLayout.Bounds compactBounds;
    private static String fullPageHeight;
    private static long pageWaitStarted;
    private static long lastPageSeen;
    private static long shopQueryDeadline;
    private static kiru.swing.hud.HudEditHistory.Snapshot beforePlacement;
    private static String sessionDom(String script)throws Exception{
        var field=kiru.swing.web.WebHud.class.getDeclaredField("view");
        field.setAccessible(true);
        var view=(kiru.swing.web.UltralightView)field.get(null);
        if(view==null)throw new AssertionError("Web HUD unavailable");
        return view.evaluate(script);
    }
    private static kiru.swing.hud.PanelLayout.Bounds sessionBounds(){
        var box=kiru.swing.hud.HudLayout.bounds.get(kiru.swing.hud.HudLayout.Widget.SESSION);
        if(box==null){
            var mc=net.minecraft.client.Minecraft.getInstance();
            throw new AssertionError("Session panel was not drawn: screen="+mc.gui.screen()+", HUD hidden="+mc.gui.hud.isHidden()
                +", visible="+kiru.swing.hud.HudLayout.settings.session.visible+", active widgets="+kiru.swing.hud.HudLayout.bounds.keySet());
        }
        return box;
    }
    private static void capture(CompanionApi api,String name){
        net.minecraft.client.Screenshot.takeScreenshot(api.client().gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(Path.of(System.getProperty("companion.uilab.root"),"build","rpg-"+name+"-"+api.minecraftVersion()+".png"));}catch(Exception failure){throw new RuntimeException(failure);}finally{image.close();}});
    }
    private static ItemStack item(Item item,String name,int color,String...lore){
        var stack=new ItemStack(item);stack.set(DataComponents.CUSTOM_NAME,Component.literal(name).withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(color).withItalic(false)));
        stack.set(DataComponents.LORE,new ItemLore(java.util.Arrays.stream(lore).map(s->(Component)Component.literal(s).withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0xB5C3D5).withItalic(false))).toList()));return stack;
    }
    public static void initialize(CompanionApi api){
        boolean disposable=Boolean.getBoolean("companion.uilab.disposable");
        if(disposable)ModuleSettings.data.setupVersion=1;
        boolean containers=disposable&&Boolean.getBoolean("companion.web.containerSmoke");
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(done||mc.gui.overlay()!=null)return;
            try{
                if(!started){
                    if(Boolean.getBoolean("companion.uilab.disposable"))ModuleSettings.data.setupVersion=1;
                    if(!(mc.gui.screen() instanceof TitleScreen)){mc.gui.setScreen(new TitleScreen());return;}
                    started=true;TestWorld.open(api);
                }
                TestWorld.tick(api);
                if(age!=lastObservedAge){lastObservedAge=age;ticksWithoutProgress=0;}
                if(++ticksWithoutProgress>600)throw new AssertionError("RPG smoke stalled at step "+age);
                if(mc.level==null||mc.player==null)return;
                if(Boolean.getBoolean("companion.uilab.rowSmoke")&&age==0&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.LevelLoadingScreen)return;
                age++;
                if(Boolean.getBoolean("companion.uilab.disposable"))mc.gui.toastManager().clear();
                if(Boolean.getBoolean("companion.uilab.rowSmoke")&&age==1){
                    if(!Boolean.getBoolean("companion.uilab.disposable"))throw new IllegalStateException("Row test needs a disposable profile");
                    originalAuto=ModuleSettings.data.autoMining;originalShortcut=ModuleSettings.data.autoMiningEnabled;drillTick=0;
                }
                if(drillTick>=0){verifyAdaptiveMining(mc);return;}
                if(age==10){
                    mc.options.pauseOnLostFocus=false;
                    if(Boolean.getBoolean("companion.uilab.disposable")){
                        var server=mc.getSingleplayerServer();
                        server.execute(()->{
                            var source=server.createCommandSourceStack();
                            var commands=server.getCommands();
                            for(String command:List.of("gamerule send_command_feedback false","time set noon","weather clear",
                                "fill -5 144 -3 5 150 26 minecraft:stone","fill -3 145 -2 3 149 26 air",
                                "fill -3 150 22 3 150 26 air","fill -3 145 26 3 149 26 air",
                                "fill 0 145 -1 0 145 26 rail[shape=north_south]","fill 4 146 5 4 147 6 diamond_ore",
                                "tp @a 0.5 145 0.5 0 0","item replace entity @a weapon.mainhand with diamond_pickaxe"))
                                commands.performPrefixedCommand(source,command);
                            for(int z=2;z<=22;z+=5){
                                commands.performPrefixedCommand(source,"fill -3 145 "+z+" -3 148 "+z+" oak_log");
                                commands.performPrefixedCommand(source,"fill 3 145 "+z+" 3 148 "+z+" oak_log");
                                commands.performPrefixedCommand(source,"fill -3 149 "+z+" 3 149 "+z+" oak_log[axis=x]");
                                commands.performPrefixedCommand(source,"setblock -2 147 "+z+" wall_torch[facing=east]");
                            }
                        });
                    }
                    mc.gameMode.setLocalMode(net.minecraft.world.level.GameType.SURVIVAL);
                    UiOptions.current.animations=false;UiOptions.current.styledTooltips=true;UiOptions.current.smoothText=false;
                    pickaxe=item(Items.NETHERITE_PICKAXE,"Pioche · ULTIME",0xFFD065,"Fortune V","Efficiency IX","Autoloot III","Minage II","Autosell II","Grappin minier I","Marques d’excellence : ☆☆☆☆☆ (0)","","Level 115/115","","Objectifs d’évolution :","✓ Atteindre le niveau max","✗ Posséder 1 lingot MYTHIQUE 0/1","✗ Posséder 3 lingots ANTIQUES 0/3","✗ Posséder 3 lingots ULTIMES 0/3","✓ Miner 10 fragments ANTIQUES","✓ Miner 500 débris","","/autosell pour gérer la vente auto.");
                    mc.player.getInventory().setItem(0,pickaxe.copy());mc.player.getInventory().setItem(10,new ItemStack(Items.DIAMOND,32));
                    mc.gui.setScreen(new CompanionInventoryScreen(mc.player));
                }
                if(age==20){
                    if(!(mc.gui.screen() instanceof CompanionInventoryScreen))throw new AssertionError("Survival inventory replaced before capture");
                    capture(api,"inventory");
                }
                if(age==21)mc.gui.screen().keyPressed(new KeyEvent(InputConstants.KEY_F,0,2));
                if(age==24)capture(api,"inventory-recipes");
                if(age==25)mc.gui.setScreen(new LorePreview());
                if(age==35)capture(api,"pickaxe-lore");
                if(age==40){
                    var menu=new ShulkerBoxMenu(41,mc.player.getInventory());menu.slots.get(0).set(pickaxe.copy());menu.slots.get(7).set(new ItemStack(Items.DIAMOND,64));
                    mc.gui.setScreen(new RpgStorageScreen<>(menu,mc.player.getInventory(),Component.literal("Shulker"),3,RpgSurfaces.ENDER,"Boîte de Shulker"));
                    if(menu.slots.size()!=63||menu.slots.get(27).x!=8)throw new AssertionError("Native shulker layout changed");
                }
                if(age==50)capture(api,"shulker");
                if(age==55){
                    var menu=ChestMenu.sixRows(42,mc.player.getInventory());menu.slots.get(0).set(pickaxe.copy());menu.slots.get(15).set(new ItemStack(Items.EMERALD,64));
                    mc.gui.setScreen(new KiruStorageScreen(menu,mc.player.getInventory(),Component.literal("Ender Chest"),MenuRules.Kind.ENDER_CHEST));
                    if(menu.slots.size()!=90||menu.slots.get(54).y!=139)throw new AssertionError("Native chest layout changed");
                }
                if(age==65)capture(api,"enderchest");
                if(age==66&&Boolean.getBoolean("companion.uilab.disposable")&&!reviewStorageFinder(api,mc)){age--;return;}
                if(age==68&&Boolean.getBoolean("companion.uilab.disposable")&&!reviewSale(api,mc)){age--;return;}
                if(age==70){mc.options.guiScale().set(2);mc.resizeGui();mc.gui.setScreen(new ServerPreview(MenuRules.Kind.SHOP));}
                if(age==80){
                    capture(api,"shop");
                    var preview=(ServerPreview)mc.gui.screen();
                    preview.scrollCatalogueToEnd();
                }
                if(age==82){
                    var slot=((ServerPreview)mc.gui.screen()).fixture.getSlot(44);
                    slot.set(slot.getItem().copyWithCount(7));
                }
                if(age==83)((ServerPreview)mc.gui.screen()).selectLastProduct();
                if(age==84){
                    var preview=(ServerPreview)mc.gui.screen();preview.checkShopEnd();
                    var shopLayout=MenuRules.fit(preview.width,preview.height,MenuRules.Kind.SHOP);
                    preview.checkCardTitle("Diamond Pickaxe",shopLayout.cardWidth()-Math.min(18,shopLayout.cardHeight()-10)-16,.88f,false);
                    capture(api,"shop-last-row");
                    mc.options.guiScale().set(3);mc.resizeGui();
                    var open=ServerMenuView.class.getDeclaredMethod("setShopSearch",boolean.class);
                    open.setAccessible(true);open.invoke(preview.view,true);
                    preview.view.search.setValue("Émeraude");
                    shopQueryDeadline=System.nanoTime()+2_000_000_000L;
                }
                if(age==85){
                    var field=((ServerPreview)mc.gui.screen()).view.search;
                    // A GUI resize can batch two ticks before the first filtered frame.
                    var query=ServerMenuView.class.getDeclaredField("lastQuery");
                    query.setAccessible(true);
                    if(!MenuRules.normalize("Émeraude").equals(query.get(((ServerPreview)mc.gui.screen()).view))){
                        if(System.nanoTime()>=shopQueryDeadline)throw new AssertionError("Shop search did not render");
                        age--;return;
                    }
                    if(field.getX()+field.getWidth()>=mc.gui.screen().width-138)throw new AssertionError("Compact search overlaps toolbar");
                    capture(api,"shop-compact-search");
                    var preview=(ServerPreview)mc.gui.screen();
                    preview.shopKey(com.mojang.blaze3d.platform.InputConstants.KEY_DOWN);
                    preview.shopKey(com.mojang.blaze3d.platform.InputConstants.KEY_END);
                }
                if(age==88){
                    var preview=(ServerPreview)mc.gui.screen();
                    preview.requireShopSlot(40);
                    if(preview.clicked!=-1)throw new AssertionError("Browsing the results activated an item");
                    preview.verifyShopOpen(mc,40);
                    preview.view.search.setValue("Introuvable");
                }
                if(age==91){
                    var preview=(ServerPreview)mc.gui.screen();
                    preview.requireShopSlot(-1);
                    capture(api,"shop-empty-search");
                    var close=ServerMenuView.class.getDeclaredMethod("setShopSearch",boolean.class);
                    close.setAccessible(true);close.invoke(preview.view,false);
                }
                if(age==94){
                    var preview=(ServerPreview)mc.gui.screen();
                    if(!preview.reviewShopProduct(api,mc)){age--;return;}
                    preview.checkShopEnd();preview.requireShopSlot(44);
                    capture(api,"shop-search-return");
                    preview.view.openNavigation();preview.view.searchBox().setValue("client");
                    preview.view.closeNavigation();preview.checkShopEnd();preview.requireShopSlot(44);
                    preview.shopKey(com.mojang.blaze3d.platform.InputConstants.KEY_HOME);
                    preview.requireShopSlot(9);
                    preview.shopKey(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT);
                    preview.requireShopSlot(10);
                    System.out.println("SHOP_SEARCH_RETURN_PASSED filtered keyboard browsing, empty state and restored last product across GUI scales");
                    mc.options.guiScale().set(2);mc.resizeGui();
                    mc.gui.setScreen(new ServerPreview(MenuRules.Kind.AUCTIONS));
                }
                if(age==98){
                    capture(api,"auctions");
                    var view=((ServerPreview)mc.gui.screen()).view;
                    view.search.setValue("Lingot");
                    view.search.setFocused(true);view.search.moveCursorTo(4,false);view.search.setHighlightPos(1);
                    view.openNavigation();
                }
                if(age==101&&!((ServerPreview)mc.gui.screen()).reviewNavigation(api,mc)){age--;return;}
                if(age==105&&Boolean.getBoolean("companion.uilab.disposable")&&!reviewCheckout(api,mc)){age--;return;}
                if(age==106){
                    if(Boolean.getBoolean("companion.uilab.disposable")&&!reviewRankings(api,mc)){age--;return;}
                    mc.gui.setScreen(new ServerPreview(MenuRules.Kind.UPGRADES));
                }
                if(age==111){
                    if(Boolean.getBoolean("companion.uilab.disposable")){
                        if(!((ServerPreview)mc.gui.screen()).reviewUpgrades(api,mc)){age--;return;}
                    }else capture(api,"upgrades");
                    if(containers){
                        mc.options.guiScale().set(2);mc.resizeGui();
                        mc.gui.setScreen(new ServerPreview(MenuRules.Kind.AUTOSELL));
                        age=278;return;
                    }
                    System.out.println("RPG_MENU_SMOKE_PASSED inventory, equipment lore, shulker, enderchest, shop and auction presentation; native slot coordinates retained");
                    if(!Boolean.getBoolean("companion.uilab.disposable")){done=true;mc.stop();return;}
                    UiOptions.current.webUi=true;
                    mc.gui.setScreen(new kiru.swing.modules.HubScreen());
                }
                if(age==122&&!reviewAutoMining(api,mc)){age--;return;}
                if(age==132){
                    if(!reviewDirectory(api,mc)){age--;return;}
                    mc.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(mc.gui.screen()));
                }
                if(age==164){
                    if(!reviewSettingsHome(api,mc)){age--;return;}
                    kiru.swing.hud.HudLayout.settings.pvpOverlay=false;
                    UiOptions.current.webHud=true;
                    UiOptions.current.hudResize=false;
                    var panel=kiru.swing.hud.HudLayout.settings.session;
                    panel.visible=true;panel.positioned=false;panel.scale=.76;
                    kiru.swing.stats.MiningStats.book.active=new kiru.swing.stats.SessionBook.Session();
                    mc.gui.setScreen(null);
                }
                if(age==188){
                    compactBounds=sessionBounds();
                    if(!"true".equals(sessionDom("!!document.querySelector('#SESSION .session-idle')&&!document.querySelector('#SESSION .session-earned')")))
                        throw new AssertionError("Idle web session still renders earnings or drops");
                    String geometry=sessionDom("(function(){var row=document.querySelector('#SESSION .session-idle'),label=row.querySelector('span').getBoundingClientRect(),time=row.querySelector('.session-time').getBoundingClientRect();return Math.abs(label.top-time.top)<2&&time.left-label.right>=2?'ok':JSON.stringify([getComputedStyle(row).display,label.top,time.top,label.right,time.left]);})()");
                    if(!"ok".equals(geometry))throw new AssertionError("Compact session label and clock overlap or wrap "+geometry);
                    System.out.println("IDLE_WEB_BOUNDS "+compactBounds+" gui="+mc.getWindow().getGuiScaledWidth()+"x"+mc.getWindow().getGuiScaledHeight());
                    capture(api,"hud-idle-web");
                    var deadline=kiru.swing.web.WebHud.class.getDeclaredField("nextCollect");
                    deadline.setAccessible(true);deadline.setLong(null,Long.MAX_VALUE);
                    UiOptions.current.webHud=false;
                }
                if(age==201){
                    var box=sessionBounds();
                    var deadline=kiru.swing.web.WebHud.class.getDeclaredField("nextCollect");
                    deadline.setAccessible(true);
                    if(deadline.getLong(null)!=0)throw new AssertionError("Native handoff retained the previous web collection deadline");
                    // Compare content width in GUI units. HUD packing may choose a different scale for each renderer.
                    if(box.height()>32||Math.abs(box.width()/box.scale()-compactBounds.width()/compactBounds.scale())>2)throw new AssertionError("Compact native session bounds "+box);
                    System.out.println("IDLE_NATIVE_BOUNDS "+box);
                    capture(api,"hud-idle-native");
                    var session=kiru.swing.stats.MiningStats.book.active;
                    session.payoutCount=1;session.earnings=new java.math.BigDecimal("120.25");
                    session.drops.put("diamond",new kiru.swing.stats.SessionBook.Drop("minecraft:diamond","","Diamant"));
                    session.drops.get("diamond").count=32;
                }
                if(age==215){
                    if(sessionBounds().height()<=compactBounds.height()*2)throw new AssertionError("Native session did not expand");
                    capture(api,"hud-active-native");
                    UiOptions.current.webHud=true;
                }
                if(age==223){
                    capture(api,"hud-full");
                    kiru.swing.hud.HudLayout.settings.pvpOverlay=true;
                    var session=kiru.swing.stats.MiningStats.book.active;
                    kiru.swing.hud.SessionHud.gained(session,session.drops.get("diamond"),1);
                    kiru.swing.web.WebHud.invalidate();
                }
                if(age==230){
                    capture(api,"pvp-hud");
                    kiru.swing.hud.HudLayout.settings.pvpOverlay=false;
                    var session=kiru.swing.stats.MiningStats.book.active;
                    session.paused=true;
                    kiru.swing.hud.HudLayout.settings.dropRows=3;
                    for(var item:List.of(Items.EMERALD,Items.AMETHYST_SHARD,Items.RAW_GOLD)){
                        var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
                        var drop=new kiru.swing.stats.SessionBook.Drop(id,"",new ItemStack(item).getHoverName().getString());
                        drop.count=1+session.drops.size();session.drops.put(id,drop);
                    }
                    kiru.swing.web.WebHud.invalidate();
                }
                if(age==236){
                    String height="['#SESSION','#SESSION .session-loot'].map(s=>document.querySelector(s).getBoundingClientRect().height).join('/')";
                    if(pageWaitStarted==0)pageWaitStarted=System.nanoTime();
                    if(System.nanoTime()-pageWaitStarted>12_000_000_000L)throw new AssertionError("Session did not display both pages of paused loot");
                    if(fullPageHeight==null){
                        if("true".equals(sessionDom("document.querySelectorAll('#SESSION .row').length===3&&document.querySelector('#SESSION').textContent.includes('Session en pause')&&document.querySelector('#SESSION .session-drops').textContent.includes('1/2')"))){
                            fullPageHeight=sessionDom(height);
                            sessionDom("window.firstLootLabel=document.querySelector('#SESSION .row-label')");
                            capture(api,"hud-active-web");
                        }
                        age--;return;
                    }
                    if(!"true".equals(sessionDom("document.querySelectorAll('#SESSION .row').length===1&&document.querySelector('#SESSION .session-drops').textContent.includes('2/2')"))){age--;return;}
                    if(lastPageSeen==0)lastPageSeen=System.nanoTime();
                    if(System.nanoTime()-lastPageSeen<300_000_000L){age--;return;}
                    String lastLabel=sessionDom("document.querySelector('#SESSION .row-label').textContent");
                    if(!lastLabel.equals("Émeraude"))throw new AssertionError("Emerald drop displayed as "+lastLabel);
                    if(!"false".equals(sessionDom("firstLootLabel.isConnected")))throw new AssertionError("Paged loot kept the previous painted label");
                    if(!fullPageHeight.equals(sessionDom(height)))throw new AssertionError("Partial drop page changed panel/loot height from "+fullPageHeight+" to "+sessionDom(height));
                    capture(api,"hud-loot-last-page");
                    System.out.println("SESSION_HANDOFF_AND_PAGING_PASSED native handoff, paused title, full and partial pages at "+fullPageHeight+"px");
                    var event=kiru.swing.modules.NoelCalendar.settings();event.enabled=true;
                    event.calendars.put(kiru.swing.modules.NoelCalendar.calendarKey(),new java.util.LinkedHashMap<>(java.util.Map.of(
                        1,"sapin",3,"givre",6,"étoile argentée",12,"pain-d’épices",19,"bonhomme-de-neige")));
                    kiru.swing.modules.NoelCalendar.command("noel");
                    var server=mc.getSingleplayerServer();
                    calendarInventory=new net.minecraft.world.SimpleContainer(54);
                    for(int i=1;i<=24;i++)calendarInventory.setItem(i+8,item(Items.CHEST,"Jour "+i,0xdad7ff,"Récompense du jour "+i).copyWithCount(i));
                    server.execute(()->server.getPlayerList().getPlayers().getFirst().openMenu(
                        new net.minecraft.world.SimpleMenuProvider((id,inventory,p)->ChestMenu.sixRows(id,inventory,calendarInventory),Component.literal("Calendrier de Noël"))));
                }
                if(age==242){
                    if(!reviewCalendar(api,mc)){age--;return;}
                    System.out.println("RPG_HUD_REDESIGN_PASSED compact web/native idle, native/web drop expansion, and 24-day calendar fixture");
                    kiru.swing.modules.ModuleWorkbench.open("auto",new kiru.swing.modules.HubScreen());
                }
                if(age==258){
                    inspectorCheck("current.module.id==='auto'&&document.querySelectorAll('.vector-essentials .setting-row').length>0");
                    inspector("document.querySelector('[data-vector-sections]').click()");
                }
                if(age==264){
                    inspectorCheck("document.querySelectorAll('[data-vector-pick-kind=section]').length===current.sections.length");
                    capture(api,"inspector-rubriques");
                    inspector("document.querySelectorAll('[data-vector-pick-kind=section]')[current.sections.length-1].click()");
                }
                if(age==270){
                    inspectorCheck("vectorSettingsView.mode==='all'&&document.querySelector('details:last-of-type').open");
                    inspector("var pane=document.getElementById('vector-module-fields');pane.scrollTop=pane.scrollHeight;var savedTop=pane.scrollTop,savedGroups=Array.from(pane.querySelectorAll('details[open]')).map(n=>n.dataset.section).join();");
                    inspectorCheck("savedTop>0");
                    inspector("function typeQuery(q){var input=document.getElementById('settings-search');input.focus({preventScroll:true});input.value=q;input.dispatchEvent(new Event('input',{bubbles:true}));} typeQuery('horizontale direction')");
                    inspectorCheck("!!document.querySelector('details:not([hidden]) .setting-row:not([hidden])')");
                }
                if(age==274){
                    capture(api,"inspector-search");
                    inspector("typeQuery('missing_zzqq');");
                    inspectorCheck("!document.querySelector('.settings-empty').hidden");
                    inspector("document.querySelector('[data-vector-clear]').click()");
                    inspectorCheck("Math.abs(pane.scrollTop-savedTop)<2&&Array.from(pane.querySelectorAll('details[open]')).map(n=>n.dataset.section).join()===savedGroups");
                    inspector("document.querySelector('[data-vector-mode=essential]').click();document.querySelector('[data-vector-mode=all]').click()");
                    inspectorCheck("Math.abs(document.getElementById('vector-module-fields').scrollTop-savedTop)<2");
                    System.out.println("MODULE_SEARCH_RETURN_PASSED section jump, multi-word search, empty search and restored groups and depth");
                }
                if(age==278){capture(api,"module-inspector");mc.gui.setScreen(new ServerPreview(MenuRules.Kind.AUTOSELL));}
                if(age==288){capture(api,"autosell");((ServerPreview)mc.gui.screen()).verifyEntry(9);mc.gui.setScreen(new ServerPreview(MenuRules.Kind.PRESTIGE));}
                if(age==298){capture(api,"prestige");((ServerPreview)mc.gui.screen()).verifyEntry(9);mc.gui.setScreen(new ServerPreview(MenuRules.Kind.ORES));}
                if(age==308){capture(api,"ore-index");((ServerPreview)mc.gui.screen()).verifyEntry(9);mc.gui.setScreen(new ServerPreview(MenuRules.Kind.MY_AUCTIONS));}
                if(age==318){
                    capture(api,"my-auctions");((ServerPreview)mc.gui.screen()).verifyEntry(9);
                    var inventory=mc.player.getInventory();
                    var furnace=new FurnaceMenu(45,inventory);
                    furnace.getSlot(0).set(new ItemStack(Items.RAW_GOLD,7));
                    furnace.getSlot(1).set(new ItemStack(Items.COAL,12));
                    furnace.getSlot(2).set(new ItemStack(Items.GOLD_INGOT,3));
                    mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.FurnaceScreen(furnace,inventory,Component.translatable("container.furnace")));
                }
                if(containers&&age>=328){
                    if(age==328){
                        capture(api,"workstation");
                        mc.gui.setScreen(new KiruCraftingScreen(new CraftingMenu(47,mc.player.getInventory()),mc.player.getInventory(),Component.literal("Fabrication")));
                    }
                    if(age==338){
                        capture(api,"crafting-preview");
                        mc.player.containerMenu=mc.player.inventoryMenu;
                        mc.gameMode.setLocalMode(net.minecraft.world.level.GameType.CREATIVE);
                        mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player,mc.level.enabledFeatures(),false));
                    }
                    if(age==348){
                        capture(api,"creative");
                        var tool=new ItemStack(Items.DIAMOND_PICKAXE);
                        tool.set(DataComponents.ITEM_MODEL,net.minecraft.resources.Identifier.parse("nexo:mythique_pickaxe"));
                        mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(),ItemStack.EMPTY);
                        mc.player.getInventory().setItem(14,tool);
                        var ingot=new ItemStack(Items.PAPER);
                        ingot.set(DataComponents.ITEM_MODEL,net.minecraft.resources.Identifier.parse("nexo:mythique_ingot"));
                        mc.player.getInventory().setItem(15,ingot);
                        mc.player.getInventory().setItem(16,new ItemStack(Items.GOLD_INGOT,30));
                        var counter=new net.minecraft.server.level.ServerBossEvent(java.util.UUID.randomUUID(),Component.literal("\ua447 2,500,000 \ua437 0"),
                            net.minecraft.world.BossEvent.BossBarColor.BLUE,net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS);
                        mc.gui.hud.getBossOverlay().update(net.minecraft.network.protocol.game.ClientboundBossEventPacket.createAddPacket(counter));
                        mc.gui.setScreen(new kiru.swing.modules.HubScreen());
                    }
                    if(age==360){
                        inspectorCheck("!!document.querySelector('.prestige-link')");
                        inspector("document.querySelector('.prestige-link').click()");
                    }
                    if(age==372){
                        inspectorCheck("current.kind==='prestigeplan'&&current.rank===0&&current.tier===11&&current.rows.length>5");
                        inspectorCheck("current.rows.some(r=>r.name==='Fragments · mythique'&&r.missing==='20')&&current.rows.some(r=>r.name==='Lingots d’or'&&r.used==='30')&&!!current.moneyLeft");
                        capture(api,"prestige-plan");
                        inspector("document.querySelector('[data-action=tab2]').click()");
                    }
                    if(age==382){
                        inspectorCheck("current.tab===2&&current.rows.length===3");
                        capture(api,"prestige-route");
                        System.out.println("CONTAINER_SMOKE_PASSED");
                        done=true;mc.stop();
                    }
                    return;
                }
                if(age==328){
                    capture(api,"workstation");
                    var editor=new kiru.swing.hud.HudEditor();
                    var examples=editor.getClass().getDeclaredField("showExamples");
                    examples.setAccessible(true);examples.setBoolean(editor,true);
                    mc.gui.setScreen(editor);
                }
                if(age==350){
                    capture(api,"hud-layout");
                    mc.options.guiScale().set(3);mc.resizeGui();
                }
                if(age==358){
                    if(!reviewHudKeys(api,mc)){age--;return;}
                    capture(api,"hud-layout-compact");
                    beforePlacement=kiru.swing.hud.HudEditHistory.capture();
                    var editor=(kiru.swing.hud.HudEditor)mc.gui.screen();
                    var box=sessionBounds();
                    compactBounds=box;
                    kiru.swing.web.WebUi.mouse(editor,1,box.x()+5,box.y()+5,0);
                    kiru.swing.web.WebUi.mouse(editor,0,editor.width/3,editor.height/2,-1);
                    if(!editor.canvasOnly())throw new AssertionError("HUD drag did not capture input");
                }
                if(age==362){
                    var editor=(kiru.swing.hud.HudEditor)mc.gui.screen();
                    var box=sessionBounds();
                    if(!box.contains(editor.width/3,editor.height/2))throw new AssertionError("HUD panel did not follow drag");
                    if(Math.abs(box.width()-compactBounds.width())>2)throw new AssertionError("HUD panel changed width when picked up: "+compactBounds+" → "+box);
                    capture(api,"hud-placement");
                    kiru.swing.web.WebUi.mouse(editor,2,editor.width/3,editor.height/2,0);
                    if(editor.canvasOnly())throw new AssertionError("HUD tools did not return after drop");
                }
                if(age==365){
                    var editor=(kiru.swing.hud.HudEditor)mc.gui.screen();
                    compactBounds=sessionBounds();
                    int x=compactBounds.x()+compactBounds.width()-2,y=compactBounds.y()+compactBounds.height()-2;
                    kiru.swing.web.WebUi.mouse(editor,1,x,y,0);
                    kiru.swing.web.WebUi.mouse(editor,0,x+18,y,-1);
                    if(!editor.canvasOnly())throw new AssertionError("HUD resize did not capture input");
                }
                if(age==370){
                    var editor=(kiru.swing.hud.HudEditor)mc.gui.screen();
                    var box=sessionBounds();
                    if(box.width()<=compactBounds.width())throw new AssertionError("HUD resize did not change panel width");
                    capture(api,"hud-resize");
                    kiru.swing.web.WebUi.mouse(editor,2,box.x()+box.width()-2,box.y()+box.height()-2,0);
                    if(editor.canvasOnly())throw new AssertionError("HUD tools did not return after resize");
                    kiru.swing.hud.HudEditHistory.restore(beforePlacement);
                    System.out.println("HUD_PLACEMENT_PASSED compact drag, resize and release");
                }
                if(age==372){
                    if(!reviewHudCorners(api,mc)){age--;return;}
                    kiru.swing.hud.HudEditHistory.restore(beforePlacement);mc.gui.setScreen(null);
                }
                if(age>=375){
                    var types=List.of(MenuType.ANVIL,MenuType.BREWING_STAND,MenuType.ENCHANTMENT,MenuType.GRINDSTONE,MenuType.LOOM,MenuType.MERCHANT,MenuType.SMITHING,MenuType.STONECUTTER);
                    var names=List.of("Anvil","Brewing stand","Enchanting","Grindstone","Loom","Trading","Smithing","Stonecutter");
                    int sample=(age-375)/6;
                    if(sample>=types.size()){
                        if(age==375+types.size()*6){
                            mc.player.containerMenu=mc.player.inventoryMenu;
                            mc.gameMode.setLocalMode(net.minecraft.world.level.GameType.CREATIVE);
                            mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player,mc.level.enabledFeatures(),false));
                        }
                        if(age==380+types.size()*6){
                            capture(api,"creative");
                            var screen=new InventoryButtonOptionsScreen(mc.gui.screen(),new InventoryButtonSettings.Shortcut());
                            var group=kiru.swing.hud.SettingsScreen.class.getDeclaredMethod("initialGroup",int.class);
                            group.setAccessible(true);group.invoke(screen,1);
                            mc.gui.setScreen(screen);
                        }
                        if(age==404+types.size()*6){
                            capture(api,"shortcut-settings");
                            UiOptions.current.animations=true;UiOptions.current.menuAnimations=true;
                            UiOptions.current.switchMillis=350;
                            mc.gui.setScreen(new kiru.swing.modules.HubScreen());
                        }
                        if(age==406+types.size()*6){
                            mc.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(mc.gui.screen()));
                            var image=MenuTransitions.class.getDeclaredField("image");image.setAccessible(true);
                            if(image.get(null)==null)throw new AssertionError("Rapid menu switch lost its composited frame");
                        }
                        if(age==418+types.size()*6){mc.gui.setScreen(null);}
                        if(age==425+types.size()*6){
                            System.out.println("MENU_MOTION_PASSED rapid screen switch and return to gameplay");
                            UiOptions.current.animations=false;
                            mc.options.guiScale().set(2);mc.resizeGui();
                            var auction=new ServerPreview(MenuRules.Kind.AUCTIONS);
                            mc.gui.setScreen(auction);
                            ServerMenus.contents(auction.fixture.containerId);
                        }
                        if(age==431+types.size()*6)((ServerPreview)mc.gui.screen()).loadAuctionPage(mc);
                        if(age==434+types.size()*6){
                            var auction=(ServerPreview)mc.gui.screen();
                            if(!auction.reviewListing(api,mc)){age--;return;}
                            auction.view.search.setValue("Cristal");
                        }
                        if(age==437+types.size()*6){
                            var auction=(ServerPreview)mc.gui.screen();
                            auction.checkSelectedSlot(1010);
                            auction.view.search.setValue("Introuvable");
                        }
                        if(age==440+types.size()*6){
                            var auction=(ServerPreview)mc.gui.screen();
                            auction.checkSelectedSlot(-1);
                            auction.view.search.setValue("");
                            auction.cachedAuction.select(auction.fixture.getSlot(46));
                            if(!auction.cachedAuction.status().contains("actualis"))throw new AssertionError("Missing refresh notice");
                            mc.options.guiScale().set(3);mc.resizeGui();
                        }
                        if(age==444+types.size()*6){
                            var auction=(ServerPreview)mc.gui.screen();
                            capture(api,"auction-compact-notice");
                            auction.checkPersonalShortcut(mc);
                            System.out.println("AUCTION_BROWSING_PASSED live and cached listings, filtered inspector, compact notice and original personal listings action");
                            mc.options.guiScale().set(2);mc.resizeGui();
                            mc.gui.setScreen(new ServerPreview(MenuRules.Kind.AUTOSELL));
                        }
                        if(age==448+types.size()*6){
                            var sale=(ServerPreview)mc.gui.screen();
                            sale.checkRuleSlots(9,10,11,12,13,14);
                            sale.clickRuleFilter(3);
                        }
                        if(age==450+types.size()*6){
                            var sale=(ServerPreview)mc.gui.screen();
                            sale.checkRuleSlots(14);sale.clickRuleFilter(1);
                        }
                        if(age==451+types.size()*6){
                            var sale=(ServerPreview)mc.gui.screen();
                            sale.checkRuleSlots(10,11,13);
                            mc.options.guiScale().set(3);mc.resizeGui();
                        }
                        if(age==454+types.size()*6){
                            var sale=(ServerPreview)mc.gui.screen();
                            capture(api,"autosell-compact-enabled");
                            sale.fixture.getSlot(10).set(item(Items.EMERALD,"Émeraude",0xe8e5ff,"Vente désactivée","Prix : 850 $"));
                            sale.clickEntry(10);
                            if(sale.clicked!=-1)throw new AssertionError("Sent stale autosell toggle after rule changed");
                        }
                        if(age==457+types.size()*6){
                            var sale=(ServerPreview)mc.gui.screen();
                            sale.checkRuleSlots(11,13);sale.clickRuleFilter(2);
                        }
                        if(age==460+types.size()*6){
                            var sale=(ServerPreview)mc.gui.screen();
                            sale.checkRuleSlots(9,10,12);sale.view.search.setValue("Émeraude");
                        }
                        if(age==463+types.size()*6){
                            var sale=(ServerPreview)mc.gui.screen();
                            if(!sale.reviewRuleGrid(api,mc)){age--;return;}
                            System.out.println("AUTOSELL_RULES_PASSED responsive filters, unknown state, server refresh, stale action and original slot");
                            mc.options.guiScale().set(2);mc.resizeGui();
                            var index=new ServerPreview(MenuRules.Kind.ORES);
                            mc.gui.setScreen(index);
                            index.fillOreIndex();
                        }
                        if(age==470+types.size()*6){
                            var index=(ServerPreview)mc.gui.screen();
                            capture(api,"ore-worlds");
                            index.view.search.setValue("Améthyste");
                        }
                        if(age==473+types.size()*6){
                            var index=(ServerPreview)mc.gui.screen();
                            index.checkSelectedSlot(11);index.view.search.setValue("no-such-mineral");
                        }
                        if(age==476+types.size()*6){
                            var index=(ServerPreview)mc.gui.screen();
                            index.checkSelectedSlot(-1);
                            var layout=MenuRules.fit(index.width,index.height,MenuRules.Kind.ORES,true);
                            index.clickAt(layout.bodyX()+12,layout.bodyY()+22);
                            if(!index.view.search.getValue().isEmpty())throw new AssertionError("Ore search did not clear");
                            mc.options.guiScale().set(3);mc.resizeGui();
                        }
                        if(age==482+types.size()*6){
                            var index=(ServerPreview)mc.gui.screen();
                            capture(api,"ore-index-compact");
                            index.scrollCatalogueToEnd();
                        }
                        if(age==489+types.size()*6){
                            var index=(ServerPreview)mc.gui.screen();
                            index.fixture.getSlot(44).set(item(Items.QUARTZ,"Quartz boréal",0xbedfff,"Monde : Overworld","Rareté : Rare",
                                "Origine : Galeries boréales","Couche : 18 à 32","Récolte : Pioche de diamant",
                                "Usage : Cristal raffiné","Échangeable","Collection : Minéraux des profondeurs","Dernière note du guide"));
                        }
                        if(age==495+types.size()*6){
                            var index=(ServerPreview)mc.gui.screen();
                            if(!index.reviewOreSheet(api,mc)){age--;return;}
                            index.verifyEntry(44);
                            capture(api,"ore-index-last-row");
                            index.fixture.getSlot(3).set(ItemStack.EMPTY);
                            index.clickEntry(3);
                            if(index.clicked!=44)throw new AssertionError("Replaced world action was sent");
                            index.verifyEntry(1);
                        }
                        if(age==498+types.size()*6){
                            ((ServerPreview)mc.gui.screen()).verifyEntry(9);
                            System.out.println("ORE_INDEX_PASSED filtered inspector, compact navigation, stable final row and original world actions");
                            mc.options.guiScale().set(2);mc.resizeGui();
                            mc.gui.setScreen(new ServerPreview(MenuRules.Kind.PRESTIGE));
                        }
                        if(age==504+types.size()*6){
                            var ranks=(ServerPreview)mc.gui.screen();
                            capture(api,"prestige-sheet");
                            var layout=MenuRules.fit(ranks.width,ranks.height,MenuRules.Kind.PRESTIGE);
                            ranks.clickAt(layout.x()+20,layout.y()+115);
                            if(ranks.clicked!=-1)throw new AssertionError("Reading another rank sent a server click");
                        }
                        if(age==507+types.size()*6){
                            var ranks=(ServerPreview)mc.gui.screen();
                            ranks.verifyEntry(10);
                            ranks.fixture.getSlot(5).set(item(Items.IRON_NUGGET,"Palier ajouté",0xffffff,"Prix : 8 M"));
                        }
                        if(age==509+types.size()*6){
                            var ranks=(ServerPreview)mc.gui.screen();
                            ranks.verifyEntry(10);
                            ranks.fixture.getSlot(5).set(ItemStack.EMPTY);
                            ranks.view.search.setValue("astrallyth primordiale");
                        }
                        if(age==512+types.size()*6){
                            var ranks=(ServerPreview)mc.gui.screen();
                            ranks.verifyEntry(9);ranks.clicked=-1;
                            var old=ranks.fixture.getSlot(9).getItem().copy();
                            ranks.fixture.getSlot(9).set(item(Items.IRON_INGOT,"Conditions révisées",0xffffff,"Prix : 500 M"));
                            ranks.clickEntry(9);
                            if(ranks.clicked!=-1)throw new AssertionError("Activated obsolete prestige conditions");
                            ranks.fixture.getSlot(9).set(old);ranks.view.search.setValue("");
                            mc.options.guiScale().set(3);mc.resizeGui();
                        }
                        if(age==516+types.size()*6){
                            var ranks=(ServerPreview)mc.gui.screen();
                            if(saleField(ranks.view,"prestigeSlot")!=ranks.fixture.getSlot(10))throw new AssertionError("Clearing search lost the current prestige rank");
                            ranks.prestigeKey(InputConstants.KEY_LEFT);
                        }
                        if(age==520+types.size()*6){
                            var ranks=(ServerPreview)mc.gui.screen();
                            capture(api,"prestige-sheet-compact");
                            ranks.prestigeBottom();
                        }
                        if(age==532+types.size()*6){
                            var ranks=(ServerPreview)mc.gui.screen();
                            if(!ranks.reviewPrestigeSections(api,mc)){age--;return;}
                            ranks.verifyEntry(9);
                            System.out.println("PRESTIGE_SHEET_PASSED rank inspection, search, complete scrollable lore, compact actions and stale slot guard");
                            mc.gameMode.setLocalMode(net.minecraft.world.level.GameType.SURVIVAL);
                            mc.player.containerMenu=mc.player.inventoryMenu;
                            mc.gui.setScreen(new CompanionInventoryScreen(mc.player));
                        }
                        if(age==538+types.size()*6){
                            capture(api,"inventory-recipes");
                            mc.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED,1200));
                        }
                        if(age==541+types.size()*6){
                            capture(api,"inventory-recipes-effects");
                            recipeSearch(mc.gui.screen(),"diamant");
                        }
                        if(age==544+types.size()*6){
                            var screen=mc.gui.screen();
                            screen.keyPressed(new KeyEvent(InputConstants.KEY_DOWN,0,0));
                            var first=saleField(recipeBrowser(screen),"cursor");
                            screen.keyPressed(new KeyEvent(InputConstants.KEY_RIGHT,0,0));
                            if(first==null||saleField(recipeBrowser(screen),"cursor")==first)throw new AssertionError("Recipe grid did not select another diamond result");
                            screen.keyPressed(new KeyEvent(InputConstants.KEY_LEFT,0,0));
                            screen.keyPressed(new KeyEvent(InputConstants.KEY_RETURN,0,0));
                            var browser=recipeBrowser(screen);
                            if(saleField(browser,"selectedItem")!=first)throw new AssertionError("Enter opened a different recipe from the selection");
                            screen.keyPressed(new KeyEvent(InputConstants.KEY_TAB,0,0));
                            screen.keyPressed(new KeyEvent(InputConstants.KEY_RETURN,0,0));
                            if(saleField(browser,"selectedItem")==first||((java.util.Deque<?>)saleField(browser,"history")).size()!=1)throw new AssertionError("Could not follow the diamond ingredient");
                            mc.options.guiScale().set(2);mc.resizeGui();
                        }
                        if(age==548+types.size()*6){
                            var screen=mc.gui.screen();var browser=recipeBrowser(screen);
                            if(!browser.modal()||!browser.search.getValue().equals("diamant"))throw new AssertionError("Lost open recipe or query during resize");
                            if(((java.util.Deque<?>)saleField(browser,"history")).size()!=1)throw new AssertionError("Lost recipe path during resize");
                            capture(api,"inventory-ingredient-recipe");
                            int backX=(int)saleField(browser,"modalX")+20,backY=(int)saleField(browser,"modalY")+11;
                            var back=new net.minecraft.client.input.MouseButtonEvent(backX,backY,new net.minecraft.client.input.MouseButtonInfo(0,0));
                            screen.mouseClicked(back,false);screen.mouseReleased(back);
                            if(saleField(browser,"selectedItem")!=saleField(browser,"cursor")||(int)saleField(browser,"ingredientFocus")<0)throw new AssertionError("Back did not restore the highlighted ingredient on the parent recipe");
                        }
                        if(age==551+types.size()*6){
                            var screen=mc.gui.screen();var browser=recipeBrowser(screen);
                            capture(api,"inventory-recipe-detail");
                            var root=saleField(browser,"selectedItem");
                            int slot=(int)saleField(browser,"ingredientFocus");
                            int ix=(int)saleField(browser,"modalX")+27+slot%3*25,iy=(int)saleField(browser,"modalY")+56+slot/3*25;
                            var ingredient=new net.minecraft.client.input.MouseButtonEvent(ix,iy,new net.minecraft.client.input.MouseButtonInfo(0,0));
                            screen.mouseClicked(ingredient,false);screen.mouseReleased(ingredient);
                            if(saleField(browser,"selectedItem")==root)throw new AssertionError("Ingredient click missed its recipe");
                            screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE,0,0));
                            if(saleField(browser,"selectedItem")!=root)throw new AssertionError("Escape skipped the parent recipe");
                            screen.keyPressed(new KeyEvent(InputConstants.KEY_RETURN,0,0));
                            screen.keyPressed(new KeyEvent(InputConstants.KEY_TAB,0,0));
                            screen.keyPressed(new KeyEvent(InputConstants.KEY_RETURN,0,0));
                            if(saleField(browser,"selectedItem")!=root||!((java.util.Deque<?>)saleField(browser,"history")).isEmpty())throw new AssertionError("Reversible diamond recipe created a navigation loop");
                            screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE,0,0));
                            if(browser.modal()||screen!=mc.gui.screen())throw new AssertionError("Esc closed inventory with its recipe");
                            System.out.println("INGREDIENT_RECIPES_PASSED grid selection, clickable and keyboard ingredient navigation, cyclic conversions, resize and parent focus");
                            mc.gameMode.setLocalMode(net.minecraft.world.level.GameType.CREATIVE);
                            mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player,mc.level.enabledFeatures(),false));
                        }
                        if(age==554+types.size()*6){
                            capture(api,"creative-recipes");
                            recipeSearch(mc.gui.screen(),"diamant");
                            mc.gui.screen().keyPressed(new KeyEvent(InputConstants.KEY_RETURN,0,0));
                            if(!recipeBrowser(mc.gui.screen()).modal())throw new AssertionError("Creative recipe input routed to vanilla search");
                            var screen=mc.gui.screen();var browser=recipeBrowser(screen);
                            var outside=new net.minecraft.client.input.MouseButtonEvent(screen.width-1,screen.height-1,new net.minecraft.client.input.MouseButtonInfo(0,0));
                            screen.mouseClicked(outside,false);
                            if(browser.modal()||!browser.ownsPress(outside)||!screen.mouseReleased(outside)||browser.ownsPress(outside))throw new AssertionError("Closing a recipe leaked the press into the creative inventory");
                            mc.gui.setScreen(new RecipeViewportPreview());
                        }
                        if(age==558+types.size()*6){
                            var browser=((RecipeViewportPreview)mc.gui.screen()).browser;
                            browser.wheel(22,70,-100);
                        }
                        if(age==572+types.size()*6){
                            var browser=((RecipeViewportPreview)mc.gui.screen()).browser;
                            checkRecipeEnd(browser);
                            browser.wheel(22,70,-100);
                        }
                        if(age==584+types.size()*6){
                            var browser=((RecipeViewportPreview)mc.gui.screen()).browser;
                            checkRecipeEnd(browser);
                            browser.key(new KeyEvent(InputConstants.KEY_F,0,InputConstants.MOD_CONTROL));
                            browser.key(new KeyEvent(InputConstants.KEY_DOWN,0,0));browser.key(new KeyEvent(InputConstants.KEY_END,0,0));
                            browser.key(new KeyEvent(InputConstants.KEY_F,0,InputConstants.MOD_CONTROL));browser.search.setValue("diamant");
                        }
                        if(age==589+types.size()*6)((RecipeViewportPreview)mc.gui.screen()).browser.key(new KeyEvent(InputConstants.KEY_ESCAPE,0,0));
                        if(age==594+types.size()*6){
                            var browser=((RecipeViewportPreview)mc.gui.screen()).browser;
                            checkRecipeEnd(browser);
                            browser.key(new KeyEvent(InputConstants.KEY_DOWN,0,0));
                            var results=(List<?>)saleField(browser,"filtered");
                            if(saleField(browser,"cursor")!=results.getLast())throw new AssertionError("Clearing recipe search lost the final selected result");
                            System.out.println("INVENTORY_RECIPES_PASSED survival and creative search, native recipe detail, GUI resize and stable last row after wheel and filter");
                            mc.gui.setScreen(null);
                            var server=mc.getSingleplayerServer();
                            server.execute(()->{
                                var player=server.getPlayerList().getPlayers().getFirst();
                                player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                                var source=server.createCommandSourceStack();
                                server.getCommands().performPrefixedCommand(source,"recipe give @a *");
                                server.getCommands().performPrefixedCommand(source,"give @a minecraft:lapis_lazuli 18");
                                var pos=player.blockPosition().east();
                                player.level().setBlockAndUpdate(pos,net.minecraft.world.level.block.Blocks.CRAFTING_TABLE.defaultBlockState());
                                player.openMenu(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE.defaultBlockState().getMenuProvider(player.level(),pos));
                            });
                        }
                        if(age==626+types.size()*6){
                            if(!(mc.player.containerMenu instanceof CraftingMenu workbench))throw new AssertionError("Server workbench did not open");
                            initialLapisBlocks=mc.player.getInventory().countItem(Items.LAPIS_BLOCK);
                            mc.options.guiScale().set(3);mc.resizeGui();
                            mc.gui.setScreen(new KiruCraftingScreen(workbench,mc.player.getInventory(),Component.literal("Fabrication")));
                        }
                        if(age==635+types.size()*6){
                            var table=(KiruCraftingScreen)mc.gui.screen();
                            capture(api,"crafting-catalogue");
                            checkWorkbenchSlots(table);
                            if(!table.mouseScrolled(craftInt(table,"browserX")+8,craftInt(table,"panelY")+84,0,-5000))throw new AssertionError("Wheel missed crafting catalogue");
                        }
                        if(age==662+types.size()*6){
                            var table=(KiruCraftingScreen)mc.gui.screen();checkCraftEnd(table);
                            workbenchSearch(table,"lapis");
                            mc.options.guiScale().set(2);mc.resizeGui();
                        }
                        if(age==669+types.size()*6){
                            var table=(KiruCraftingScreen)mc.gui.screen();
                            var search=(net.minecraft.client.gui.components.EditBox)craftField(table,"search");
                            if(!search.getValue().equals("lapis"))throw new AssertionError("Crafting query lost on scale change");
                            search.setValue("");
                        }
                        if(age==675+types.size()*6){
                            var table=(KiruCraftingScreen)mc.gui.screen();
                            checkCraftEnd(table);
                            workbenchSearch(table,Items.LAPIS_BLOCK.getDefaultInstance().getHoverName().getString());
                            table.keyPressed(new KeyEvent(InputConstants.KEY_RETURN,0,0));
                        }
                        if(age==693+types.size()*6){
                            var table=(KiruCraftingScreen)mc.gui.screen();
                            if(!mc.player.containerMenu.getSlot(0).getItem().is(Items.LAPIS_BLOCK))throw new AssertionError("Crafting selection did not fill the server grid");
                            capture(api,"crafting-ready");
                            var fill=(net.minecraft.client.gui.components.Button)craftField(table,"fill");
                            table.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(fill.getX()+5,fill.getY()+5,new net.minecraft.client.input.MouseButtonInfo(0,0)),false);
                        }
                        if(age==725+types.size()*6){
                            if(mc.player.getInventory().countItem(Items.LAPIS_BLOCK)<initialLapisBlocks+2)throw new AssertionError("Batch craft failed to deliver two server results");
                            System.out.println("CRAFTING_CATALOGUE_PASSED live server book, search and scale restoration, last row across refresh, server placement and batch transfer");
                            mc.options.guiScale().set(2);mc.resizeGui();
                            var auction=new ServerPreview(MenuRules.Kind.MY_AUCTIONS);
                            for(int slot=15;slot<45;slot++)auction.fixture.getSlot(slot).set(auction.fixture.getSlot(9+slot%6).getItem().copyWithCount(slot));
                            mc.gui.setScreen(auction);
                        }
                        if(age==733+types.size()*6){
                            var auction=(ServerPreview)mc.gui.screen();
                            var layout=MenuRules.fit(auction.width,auction.height,MenuRules.Kind.MY_AUCTIONS);
                            if(layout.columns()<5)throw new AssertionError("Personal auction grid too narrow "+layout);
                            auction.scrollCatalogueToEnd();
                        }
                        if(age==740+types.size()*6)((ServerPreview)mc.gui.screen()).view.search.setValue("diamant");
                        if(age==745+types.size()*6){
                            var auction=(ServerPreview)mc.gui.screen();
                            if(auction.catalogueScroll().motion.position()>1)throw new AssertionError("Personal auction search did not start at the top");
                            auction.view.search.setValue("");
                        }
                        if(age==750+types.size()*6){
                            var auction=(ServerPreview)mc.gui.screen();
                            var scroll=auction.catalogueScroll().motion;
                            if(scroll.max()<=0||Math.abs(scroll.position()-scroll.max())>1)throw new AssertionError("Personal auctions lost the last row");
                            auction.verifyEntry(44);
                            capture(api,"my-auctions-grid");
                            mc.options.guiScale().set(3);mc.resizeGui();
                        }
                        if(age==756+types.size()*6){
                            var auction=(ServerPreview)mc.gui.screen();
                            var scroll=auction.catalogueScroll().motion;
                            if(scroll.max()<=0||Math.abs(scroll.position()-scroll.max())>1)throw new AssertionError("Personal auctions lost the last row on resize");
                            capture(api,"my-auctions-grid-compact");
                            var l=MenuRules.fit(auction.width,auction.height,MenuRules.Kind.MY_AUCTIONS);
                            if(l.columns()!=4)throw new AssertionError("Expected four columns at GUI scale 3: "+l);
                            auction.clicked=-1;
                            auction.listingKey(InputConstants.KEY_END);
                            auction.listingKey(InputConstants.KEY_UP);auction.checkSelectedSlot(40);
                            auction.listingKey(InputConstants.KEY_LEFT);auction.checkSelectedSlot(39);
                            auction.listingKey(InputConstants.KEY_RIGHT);auction.listingKey(InputConstants.KEY_DOWN);
                            auction.checkSelectedSlot(44);
                            auction.clickAt(l.bodyX()+(l.columns()-1)*(l.cardWidth()+8)+12,l.bodyY()+l.rows()*(l.cardHeight()+7)-8-l.cardHeight()/2);
                        }
                        if(age==761+types.size()*6){
                            var auction=(ServerPreview)mc.gui.screen();
                            if(auction.clicked!=-1||((ItemStack)auction.sheetValue("stack")).getCount()!=44)throw new AssertionError("Personal listing inspection activated or lost its slot");
                            capture(api,"my-auction-sheet");
                            auction.clickAt((auction.width+Math.min(428,auction.width-16))/2-55,(auction.height-Math.min((boolean)auction.sheetValue("expanded")?264:177,auction.height-16))/2+22);
                        }
                        if(age==766+types.size()*6){
                            var auction=(ServerPreview)mc.gui.screen();
                            auction.checkSelectedSlot(44);
                            var scroll=auction.catalogueScroll().motion;
                            if(scroll.position()!=scroll.max())throw new AssertionError("Closing personal listing lost its row");
                            System.out.println("PERSONAL_AUCTION_GRID_PASSED wide and compact density, keyboard grid, icon inspection, original slot action and last row after search, inspection and resize");
                            mc.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(new kiru.swing.modules.HubScreen()));
                        }
                        if(age==773+types.size()*6){
                            inspectorCheck("!!document.querySelector('.vector-preferences')");
                            inspector("var groups=document.querySelectorAll('.vector-section-list button');groups[groups.length-1].click();");
                        }
                        if(age==782+types.size()*6){
                            inspectorCheck("current.section==='Par module'");
                            inspector("function globalQuery(q){var input=document.getElementById('settings-search');input.focus({preventScroll:true});input.value=q;input.dispatchEvent(new Event('input',{bubbles:true}));}"+
                                "function globalFields(){return document.querySelector('.vector-preferences .vector-settings-scroll');}"+
                                "var pane=globalFields();pane.scrollTop=pane.scrollHeight;var globalEnd=pane.scrollTop;globalQuery('navigation animations');");
                            inspectorCheck("globalEnd>0&&pane.scrollTop===0");
                            inspectorCheck("Array.from(pane.querySelectorAll('.setting-row:not([hidden]) h3')).some(n=>n.textContent==='Durée de navigation')");
                        }
                        if(age==786+types.size()*6){
                            capture(api,"preferences-search");
                            inspector("globalQuery('zzqqmissing');");
                            inspectorCheck("!pane.querySelector('.settings-empty').hidden");
                            inspector("document.querySelector('[data-vector-clear]').click()");
                            inspectorCheck("Math.abs(pane.scrollTop-globalEnd)<2&&document.activeElement.id==='settings-search'");
                            inspector("globalQuery('avancées');document.querySelector('.vector-section-list [aria-current=page]').click()");
                            inspectorCheck("!settingsQuery&&Math.abs(pane.scrollTop-globalEnd)<2&&pane.querySelectorAll('.settings-section:not([hidden])').length===1");
                            inspector("document.querySelector('.vector-section-list button').click()");
                        }
                        if(age==793+types.size()*6){
                            if(!"true".equals(inspector("current.section==='Pour commencer'&&globalFields().scrollTop===0")))
                                throw new AssertionError("Unexpected category or depth after returning: "+inspector("JSON.stringify([current.section,globalFields().scrollTop,preferencesBrowse])"));
                            inspector("var links=document.querySelectorAll('.vector-section-list button');links[links.length-1].click()");
                        }
                        if(age==801+types.size()*6){
                            inspectorCheck("current.section==='Par module'&&Math.abs(globalFields().scrollTop-globalEnd)<2");
                            capture(api,"preferences-return");
                            System.out.println("PREFERENCES_SEARCH_PASSED cross-category words, empty search, same-category reset and switch away/back from the last row");
                            inspector("var lastGroup=current.sections.find(s=>s.selected),lastOption=lastGroup.rows[lastGroup.rows.length-1];"+
                                "globalQuery(lastOption.label);var openChild=Array.from(globalFields().querySelectorAll('[data-action]')).find(n=>n.dataset.action===lastOption.id);openChild.focus();openChild.click()");
                        }
                        if(age==809+types.size()*6){
                            if(!(mc.gui.screen() instanceof kiru.swing.ui.ModuleOptionsScreen))throw new AssertionError("Search result did not open module options");
                            inspectorCheck("settingsQuery===''&&!!document.querySelector('.vector-customization-symbol svg')&&document.querySelector('.vector-foot [data-action=back]').textContent==='Retour aux réglages'");
                            capture(api,"module-customization");
                            inspector("document.querySelector('[data-action=back]').click()");
                        }
                        if(age==818+types.size()*6){
                            inspectorCheck("current.section==='Par module'&&settingsQuery===lastOption.label&&document.activeElement.dataset.action===lastOption.id");
                            capture(api,"preferences-back");
                            inspector("document.querySelector('[data-vector-clear]').click()");
                            inspectorCheck("Math.abs(globalFields().scrollTop-globalEnd)<2");
                            kiru.swing.modules.ModuleWorkbench.open("auto",new kiru.swing.modules.HubScreen());
                        }
                        if(age==826+types.size()*6){
                            inspector("document.querySelector('[data-vector-sections]').click();var opts=document.querySelectorAll('[data-vector-pick-kind=section]');opts[opts.length-1].click()");
                        }
                        if(age==834+types.size()*6){
                            inspector("var mf=document.getElementById('vector-module-fields');mf.scrollTop=mf.scrollHeight;var moduleEnd=mf.scrollTop;globalQuery('direction horizontale');document.querySelector(\"[data-action='module:appearance']\").click()");
                        }
                        if(age==843+types.size()*6){
                            inspectorCheck("current.module.view==='appearance'&&!settingsQuery");
                            inspector("document.querySelector(\"[data-action='module:options']\").click()");
                        }
                        if(age==851+types.size()*6){
                            inspectorCheck("current.module.view==='options'&&vectorSettingsView.mode==='all'&&settingsQuery==='direction horizontale'");
                            inspector("document.querySelector('[data-vector-clear]').click()");
                            inspectorCheck("moduleEnd>0&&Math.abs(document.getElementById('vector-module-fields').scrollTop-moduleEnd)<2");
                            mc.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(new kiru.swing.modules.HubScreen()));
                        }
                        if(age==860+types.size()*6){
                            inspectorCheck("current.section==='Pour commencer'&&!settingsQuery&&globalFields().scrollTop===0");
                            System.out.println("SETTINGS_CHILD_RETURN_PASSED filtered parent action and focus, clear at original depth, workbench appearance round-trip, isolated fresh screen");
                            UiOptions.current.webUi=false;
                            mc.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(new kiru.swing.modules.HubScreen()));
                        }
                        if(age==868+types.size()*6){
                            var nativeScreen=(kiru.swing.hud.SettingsScreen)mc.gui.screen();
                            var show=kiru.swing.hud.SettingsScreen.class.getDeclaredMethod("showGroup",String.class);
                            show.setAccessible(true);show.invoke(nativeScreen,"Par module");
                            var geometry=(kiru.swing.hud.MenuGeometry)nativeSetting(nativeScreen,"menu");
                            if(!nativeScreen.mouseScrolled(geometry.contentX()+5,geometry.contentY()+5,0,-200))
                                throw new AssertionError("Native module category has no scrollable items");
                            var motion=(kiru.swing.ui.SmoothScroll)nativeSetting(nativeScreen,"scroll");
                            if(motion.max()<=0||motion.target()!=motion.max())throw new AssertionError("Native wheel failed to reach end");
                            var edit=(net.minecraft.client.gui.components.EditBox)nativeSetting(nativeScreen,"search");
                            edit.setValue("navigation animations");
                            if(motion.target()!=0||((List<?>)nativeSetting(nativeScreen,"visibleRows")).isEmpty())throw new AssertionError("Native cross-category search");
                            nativeScreen.setFocused(edit);
                            nativeScreen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE,0,0));
                            if(!edit.getValue().isBlank()||motion.position()!=motion.max()||motion.max()<=0)throw new AssertionError("Escape lost native scroll");
                            show.invoke(nativeScreen,"Pour commencer");
                            if(motion.target()!=0)throw new AssertionError("New native category opened at wrong offset");
                            show.invoke(nativeScreen,"Par module");
                            if(motion.max()<=0||motion.position()!=motion.max())throw new AssertionError("Returning to native category lost scroll");
                            mc.options.guiScale().set(2);mc.resizeGui();
                        }
                        if(age==875+types.size()*6){
                            var nativeScreen=(kiru.swing.hud.SettingsScreen)mc.gui.screen();
                            var motion=(kiru.swing.ui.SmoothScroll)nativeSetting(nativeScreen,"scroll");
                            if(motion.max()<=0||motion.position()!=motion.max())throw new AssertionError("Native scale change lost last row");
                            capture(api,"preferences-native-return");
                            System.out.println("NATIVE_PREFERENCES_RETURN_PASSED wheel, search, Escape, switch away/back and resize");
                            var atlas=mc.getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.ITEMS);
                            var textures=mc.getResourceManager().listResources("textures/imports",id->id.getNamespace().equals("kiru_library")&&id.getPath().endsWith(".png"));
                            if(textures.isEmpty())throw new AssertionError("Bundled model textures missing");
                            for(var texture:textures.keySet()){
                                var id=texture.withPath(texture.getPath().substring("textures/".length(),texture.getPath().length()-4));
                                if(atlas.getSprite(id)==atlas.missingSprite())throw new AssertionError("Missing item texture "+id);
                            }
                            System.out.println("BUNDLED_MODEL_ATLAS_PASSED "+textures.size()+" stitched pickaxe textures");
                            UiOptions.current.webUi=true;
                            mc.gui.setScreen(new kiru.swing.modules.AppearanceScreen());
                        }
                        if(age==889+types.size()*6){
                            inspectorCheck("current.kind==='studio'&&current.total>=70&&current.locker");
                            inspector("function studioQuery(q){var input=document.getElementById('search');input.value=q;input.dispatchEvent(new Event('input',{bubbles:true}));}"+
                                "function gallery(){return document.querySelector('.studio-model-scroll');}"+
                                "var tiles=document.querySelectorAll('.lk-card'),grid=document.querySelector('.lk-grid');var columns=getComputedStyle(grid).gridTemplateColumns.split(' ').length;");
                            inspectorCheck("columns===3&&tiles.length===current.total&&tiles[0].getBoundingClientRect().height>100");
                            inspector("gallery().scrollTop=320");
                        }
                        if(age==897+types.size()*6){
                            inspectorCheck("gallery().scrollTop>0");
                            inspector("gallery().scrollTop=gallery().scrollHeight;var end=gallery().scrollTop;studioQuery('reliques');");
                        }
                        if(age==905+types.size()*6){
                            inspectorCheck("current.total===6&&current.page===1&&gallery().scrollTop===0");
                            inspector("document.querySelector(\"[data-action='try:kiru_library:imports/vesper']\").click()");
                        }
                        if(age==913+types.size()*6){
                            inspectorCheck("current.chosen.indexOf('Vesper')===0&&document.querySelector('.lk-card.selected').title===current.chosen");
                            capture(api,"studio-relics");
                            inspector("document.querySelector('[data-studio-clear]').click()");
                        }
                        if(age==921+types.size()*6){
                            inspectorCheck("Math.abs(gallery().scrollTop-end)<2");
                            inspector("gallery().scrollTop=0");
                        }
                        if(age==928+types.size()*6){
                            inspectorCheck("current.page===1&&gallery().scrollTop===0");
                            inspector("gallery().scrollTop=gallery().scrollHeight;var studioEnd=gallery().scrollTop;studioQuery('rupture');");
                            inspectorCheck("studioEnd>0");
                        }
                        if(age==932+types.size()*6){
                            inspectorCheck("current.total===1&&gallery().scrollTop===0");
                            inspector("studioQuery('')");
                        }
                        if(age==937+types.size()*6){
                            inspectorCheck("Math.abs(gallery().scrollTop-studioEnd)<2");
                            inspector("document.querySelector('[data-action=enlarge]').click()");
                        }
                        if(age==943+types.size()*6){
                            inspectorCheck("!!current.fullscreen");
                            capture(api,"studio-model-preview");
                            inspector("document.querySelector('[data-action=back]').click()");
                        }
                        if(age==949+types.size()*6){
                            inspectorCheck("current.kind==='studio'&&!current.fullscreen&&Math.abs(gallery().scrollTop-studioEnd)<2");
                            capture(api,"studio-catalogue");
                            System.out.println("STUDIO_CATALOGUE_PASSED three-column grid, actual bundled models, search from the last row and fullscreen scroll restoration");
                            UiOptions.current.webUi=false;
                            mc.gui.setScreen(new kiru.swing.modules.AppearanceScreen());
                        }
                        if(age==958+types.size()*6){
                            var studio=(kiru.swing.modules.AppearanceScreen)mc.gui.screen();
                            int x=(int)studioField(studio,"galleryX"),top=(int)studioField(studio,"y")+81;
                            int cols=(int)studioField(studio,"columns");
                            if(cols<7||!studio.mouseScrolled(x+4,top+4,0,-200))throw new AssertionError("Native studio needs a dense scrollable grid");
                            var scroll=(kiru.swing.ui.ListScroll)studioField(studio,"listScroll");
                            if(scroll.motion.max()<=0||scroll.motion.target()!=scroll.motion.max())throw new AssertionError("Native studio wheel missed last row");
                            var search=studio.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance)
                                .map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow();
                            search.setValue("reliques");search.setValue("");
                            mc.options.guiScale().set(3);mc.resizeGui();
                        }
                        if(age==968+types.size()*6){
                            var studio=(kiru.swing.modules.AppearanceScreen)mc.gui.screen();
                            var scroll=(kiru.swing.ui.ListScroll)studioField(studio,"listScroll");
                            if(scroll.motion.max()<=0||scroll.motion.position()!=scroll.motion.max())throw new AssertionError("Native studio lost last row after search and resize");
                            int last=kiru.swing.modules.PickaxeLibrary.entries.size()-1,cols=(int)studioField(studio,"columns");
                            int cx=(int)studioField(studio,"galleryX")+last%cols*((int)studioField(studio,"galleryW")/cols)+8;
                            int cy=(int)studioField(studio,"y")+81+last/cols*46-(int)studioField(studio,"scrollOffset")+10;
                            studio.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(cx,cy,new net.minecraft.client.input.MouseButtonInfo(0,0)),false);
                            if(!kiru.swing.modules.ModuleSettings.data.appearance.model.equals(kiru.swing.modules.PickaxeLibrary.entries.get(last).id()))
                                throw new AssertionError("Native final tile selected the wrong model");
                        }
                        if(age==975+types.size()*6){
                            capture(api,"studio-native-last-row");
                            System.out.println("NATIVE_STUDIO_CATALOGUE_PASSED dense grid, GUI resize, end of search and original model action");
                            UiOptions.current.webUi=true;
                            mc.gui.setScreen(new kiru.swing.modules.AppearanceScreen());
                        }
                        if(age==985+types.size()*6)inspector("gallery().scrollTop=320");
                        if(age==993+types.size()*6){
                            inspectorCheck("gallery().scrollTop>0");
                            inspector("gallery().scrollTop=gallery().scrollHeight;var reloadDepth=gallery().scrollTop;document.querySelector('[data-action=reload]').click()");
                        }
                        if(age>995+types.size()*6&&!kiru.swing.modules.PickaxeLibrary.reloading&&"true".equals(inspector("!!current.status&&current.status.indexOf('importé')>=0"))){
                            inspectorCheck("Math.abs(gallery().scrollTop-reloadDepth)<2");
                            System.out.println("STUDIO_RESOURCE_RELOAD_PASSED real reload retained the current gallery page and offset");
                            System.out.println("VECTOR_WORKSPACES_CAPTURED");drillTick=0;
                        }
                        return;
                    }
                    if((age-375)%6==0)net.minecraft.client.gui.screens.MenuScreens.create(types.get(sample),mc,700+sample,Component.literal(names.get(sample)));
                    if((age-375)%6==5){
                        if(!WorkstationSkin.supported(mc.gui.screen()))throw new AssertionError("Workstation failed to open: "+names.get(sample));
                        capture(api,"station-"+sample);
                    }
                }
            }catch(Throwable failure){failure.printStackTrace();System.out.println("RPG_MENU_SMOKE_FAILED");done=true;mc.stop();}
        });
    }
    private static Object studioField(kiru.swing.modules.AppearanceScreen studio,String name)throws Exception{
        var field=kiru.swing.modules.AppearanceScreen.class.getDeclaredField(name);field.setAccessible(true);return field.get(studio);
    }
    private static Object nativeSetting(kiru.swing.hud.SettingsScreen screen,String name)throws Exception{
        var field=kiru.swing.hud.SettingsScreen.class.getDeclaredField(name);field.setAccessible(true);return field.get(screen);
    }
    private static int saleStep,saleOpenWait,saleWidth,saleHeight,saleScale,saleInitialCount;
    private static int storageStep,storageWait,storageWidth,storageHeight,storageScale;
    private static net.minecraft.world.SimpleContainer storageInventory;
    private static java.util.concurrent.CompletableFuture<Boolean> storageTransfer;
    private static Object storageField(RpgStorageScreen<?> screen,String name)throws Exception{
        var field=RpgStorageScreen.class.getDeclaredField(name);field.setAccessible(true);return field.get(screen);
    }
    private static void storageType(Screen screen,String text){
        screen.keyPressed(new KeyEvent(InputConstants.KEY_F,0,InputConstants.MOD_CONTROL));
        for(int cp:text.codePoints().toArray())if(!screen.charTyped(new net.minecraft.client.input.CharacterEvent(cp)))
            throw new AssertionError("Storage did not accept typing");
    }
    private static void checkStorage(RpgStorageScreen<?> screen,int slot,long total)throws Exception{
        var finder=storageField(screen,"finder");
        if((int)saleField(finder,"selected")!=slot||(long)saleField(finder,"quantity")!=total)
            throw new AssertionError("Incorrect storage selection/count for "+saleField(finder,"rawQuery")+" : "+saleField(finder,"selected")+" / "+saleField(finder,"quantity"));
    }
    private static boolean reviewStorageFinder(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
        int step=storageStep++;
        if(step==0){
            var chest=(KiruStorageScreen)mc.gui.screen();
            storageWidth=mc.getWindow().getWidth();storageHeight=mc.getWindow().getHeight();storageScale=mc.options.guiScale().get();
            chest.getMenu().getSlot(42).set(chest.getMenu().getSlot(0).getItem().copy());
            chest.getMenu().getSlot(2).set(new ItemStack(Items.RAW_IRON,32));
            chest.getMenu().getSlot(3).set(new ItemStack(Items.GOLD_INGOT,18));
            chest.getMenu().getSlot(12).set(new ItemStack(Items.AMETHYST_SHARD,64));
            chest.getMenu().getSlot(13).set(new ItemStack(Items.QUARTZ,48));
            chest.getMenu().getSlot(29).set(new ItemStack(Items.LAPIS_LAZULI,27));
            storageType(chest,"fortune ultime");
        }
        if(step==4){
            var chest=(KiruStorageScreen)mc.gui.screen();
            checkStorage(chest,0,2);chest.keyPressed(new KeyEvent(InputConstants.KEY_DOWN,0,0));checkStorage(chest,42,2);
        }
        if(step==8){
            capture(api,"enderchest-finder");mc.gui.setScreen(null);
            storageInventory=new net.minecraft.world.SimpleContainer(27);
            var amethyst=item(Items.AMETHYST_SHARD,"Cristal d’améthyste",0xcdbbff,"Origine : Galerie boréale");
            storageInventory.setItem(2,amethyst.copyWithCount(16));storageInventory.setItem(25,amethyst.copyWithCount(32));
            storageInventory.setItem(9,item(Items.EMERALD,"Émeraude",0xa8e9be,"Origine : Rivière").copyWithCount(8));
            storageInventory.setItem(19,pickaxe.copy());
            var server=mc.getSingleplayerServer();
            server.execute(()->server.getPlayerList().getPlayers().getFirst().openMenu(
                new net.minecraft.world.SimpleMenuProvider((id,inventory,p)->new ShulkerBoxMenu(id,inventory,storageInventory),Component.literal("Réserve de cristaux"))));
        }
        if(step<13)return false;
        if(!(mc.gui.screen() instanceof RpgStorageScreen<?> screen)||!(screen.getMenu() instanceof ShulkerBoxMenu)||screen.getMenu().getSlot(25).getItem().isEmpty()){
            if(step!=13||++storageWait>80)throw new AssertionError("Shulker finder did not open through the factory");
            storageStep--;return false;
        }
        var field=(net.minecraft.client.gui.components.EditBox)storageField(screen,"search");
        var menu=screen.getMenu();
        switch(step){
            case 13 -> storageType(screen,"boreale cristal");
            case 17 -> {
                checkStorage(screen,2,48);
                field.setCursorPosition(7);field.setHighlightPos(1);
                var enter=new KeyEvent(InputConstants.KEY_RETURN,0,0);
                screen.keyPressed(enter);screen.keyPressed(enter);screen.keyReleased(enter);checkStorage(screen,25,48);
                mc.getWindow().setWindowed(1024,768);mc.options.guiScale().set(3);mc.resizeGui();
            }
            case 22 -> {
                if(!field.isFocused()||!field.getValue().equals("boreale cristal")||field.getCursorPosition()!=7||!field.getHighlighted().equals("oreale"))
                    throw new AssertionError("Storage lost search focus, caret or selection on resize");
                field.moveCursorToEnd(false);
                checkStorage(screen,25,48);
                mc.getSingleplayerServer().execute(()->storageInventory.setItem(25,storageInventory.getItem(25).copyWithCount(28)));
            }
            case 28 -> {
                checkStorage(screen,25,44);capture(api,"shulker-finder-compact");
                field.setValue("amethyste galerie");
            }
            case 30 -> {checkStorage(screen,25,44);field.setValue("introuvable");}
            case 32 -> {
                checkStorage(screen,-1,0);screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE,0,0));
            }
            case 36 -> {
                checkStorage(screen,2,53);
                int panelWidth=(int)storageField(screen,"w");
                int sx=(int)storageField(screen,"x")+(panelWidth>=395?panelWidth-181:5),sy=(int)storageField(screen,"y")+((int)storageField(screen,"h")-168)/2;
                var from=menu.getSlot(25);var to=menu.getSlot(4);
                saleClick(screen,sx+from.x+8,sy+from.y+8,0,0);
                if(menu.getCarried().getCount()!=28)throw new AssertionError("Storage click missed the original slot");
                saleClick(screen,(int)storageField(screen,"x")+(panelWidth>=395?25:205),(int)storageField(screen,"y")+86,0,0);
                if(menu.getCarried().getCount()!=28)throw new AssertionError("Clicking the item preview dropped the carried stack");
                saleClick(screen,sx+to.x+8,sy+to.y+8,1,0);
                saleClick(screen,sx+from.x+8,sy+from.y+8,0,0);
            }
            case 41 -> storageTransfer=mc.getSingleplayerServer().submit(()->storageInventory.getItem(25).getCount()==27&&storageInventory.getItem(4).getCount()==1);
            case 45 -> {
                if(!storageTransfer.join()||!menu.getCarried().isEmpty())throw new AssertionError("Storage transfer was not confirmed");
                screen.onClose();mc.getWindow().setWindowed(storageWidth,storageHeight);mc.options.guiScale().set(storageScale);mc.resizeGui();
                System.out.println("STORAGE_FINDER_PASSED ender chest and real shulker factory, item name and lore search, held Enter, resize focus, live counts, empty search return and server-confirmed native transfer");
                return true;
            }
        }
        return false;
    }
    private static net.minecraft.world.SimpleContainer saleInventory;
    private static java.util.concurrent.CompletableFuture<Boolean> saleTransfer;
    private static Object saleField(Object target,String field)throws Exception{
        var f=target.getClass().getDeclaredField(field);f.setAccessible(true);return f.get(target);
    }
    private static boolean reviewSale(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
        int step=saleStep++;
        if(step==0){
            saleWidth=mc.getWindow().getWidth();saleHeight=mc.getWindow().getHeight();saleScale=mc.options.guiScale().get();
            mc.gui.setScreen(null);mc.options.guiScale().set(2);mc.resizeGui();
            var server=mc.getSingleplayerServer();
            server.execute(()->{
                var player=server.getPlayerList().getPlayers().getFirst();
                saleInventory=new net.minecraft.world.SimpleContainer(54);
                var goods=item(Items.AMETHYST_SHARD,"Éclats de la galerie profonde",0xdcc6ff,
                    "Prix unitaire : 18 jetons","Origine : Veine de cristal","Rareté : Épique","Collection : Galeries profondes",
                    "Usage : Fabrication","Échangeable","Série : Hiver","Lot contrôlé à la sortie de la mine.",
                    "Les lots sont pesés avant leur remise au comptoir.","Qualité : Grade A","Fin de la fiche du serveur");
                saleInventory.setItem(0,goods.copyWithCount(16));saleInventory.setItem(8,new ItemStack(Items.EMERALD,7));
                saleInventory.setItem(11,item(Items.GOLD_INGOT,"Lingot raffiné",0xffd26a,"Prix de vente : 480 $"));
                player.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inventory,p)->ChestMenu.sixRows(id,inventory,saleInventory),Component.literal("Vente")));
            });
            return false;
        }
        if(step<8)return false;
        if(step==8){
            if(!(mc.player.containerMenu instanceof ChestMenu menu)||!menu.getSlot(0).getItem().is(Items.AMETHYST_SHARD)){
                if(++saleOpenWait>72)throw new AssertionError("Server sale container did not open");
                saleStep=8;return false;
            }
            saleInitialCount=mc.player.getInventory().countItem(Items.AMETHYST_SHARD);
            mc.gui.setScreen(new KiruStorageScreen(menu,mc.player.getInventory(),Component.literal("Vente"),MenuRules.Kind.SELL));
            return false;
        }
        var screen=(KiruStorageScreen)mc.gui.screen();
        var sale=saleField(screen,"sale");var menu=screen.getMenu();
        int gx=(int)saleField(sale,"x")+(int)saleField(sale,"width")-182,gy=(int)saleField(sale,"y")+((int)saleField(sale,"height")-216)/2;
        int side=(int)saleField(sale,"x")+10;
        var scroll=(SmoothScroll)saleField(sale,"scroll");
        switch(step){
            case 13 -> {
                for(int i=0;i<menu.slots.size();i++)screen.keyPressed(new KeyEvent(InputConstants.KEY_LEFT,0,0));
                screen.keyPressed(new KeyEvent(InputConstants.KEY_SPACE,0,0));screen.keyPressed(new KeyEvent(InputConstants.KEY_SPACE,0,0));
                screen.keyReleased(new KeyEvent(InputConstants.KEY_SPACE,0,0));
                if(!(boolean)saleField(sale,"pinned")||(int)saleField(sale,"selected")!=0||!menu.getCarried().isEmpty())
                    throw new AssertionError("Inspecting the sale slot moved its stack or repeated pin");
            }
            case 18 -> {
                capture(api,"sale-workspace");
                mc.getWindow().setWindowed(1024,768);mc.options.guiScale().set(3);mc.resizeGui();
            }
            case 23 -> {
                screen.mouseScrolled(side+12,(int)saleField(sale,"y")+108,0,-200);
                if(scroll.max()<=0||scroll.target()!=scroll.max())throw new AssertionError("Sale description could not reach its last line");
                mc.getSingleplayerServer().execute(()->saleInventory.setItem(0,saleInventory.getItem(0).copyWithCount(18)));
            }
            case 29 -> {
                if(menu.getSlot(0).getItem().getCount()!=18||scroll.position()!=scroll.max()||scroll.max()==0)throw new AssertionError("Sale update lost the pinned pile or its scroll");
                capture(api,"sale-workspace-compact");
                var a=menu.getSlot(0);var b=menu.getSlot(1);
                saleClick(screen,gx+a.x+8,gy+a.y+8,0,0);
                saleClick(screen,side+20,(int)saleField(sale,"y")+103,0,0);
                if(menu.getCarried().getCount()!=18)throw new AssertionError("Reader click dropped the carried stack");
                saleClick(screen,gx+b.x+8,gy+b.y+8,1,0);
                if(b.getItem().getCount()!=1||menu.getCarried().getCount()!=17)throw new AssertionError("Right click missed native sale slot");
                saleClick(screen,gx+a.x+8,gy+a.y+8,0,0);
                saleClick(screen,gx+b.x+8,gy+b.y+8,0,InputConstants.MOD_SHIFT);
            }
            case 35 -> {
                var server=mc.getSingleplayerServer();saleTransfer=server.submit(()->saleInventory.getItem(0).getCount()==17&&saleInventory.getItem(1).isEmpty()
                    &&server.getPlayerList().getPlayers().getFirst().getInventory().countItem(Items.AMETHYST_SHARD)==saleInitialCount+1);
            }
            case 40 -> {
                if(!saleTransfer.join()||!menu.getCarried().isEmpty())throw new AssertionError("Native sale inventory transfer unconfirmed by server");
                screen.onClose();mc.getWindow().setWindowed(saleWidth,saleHeight);mc.options.guiScale().set(saleScale);mc.resizeGui();
                System.out.println("SALE_WORKSPACE_PASSED pinned server item, quantity refresh at end of lore, resized slots, carried stack, right placement and server-confirmed shift transfer");
                return true;
            }
        }
        return false;
    }
    private static void saleClick(Screen screen,int x,int y,int button,int modifiers){
        var event=new net.minecraft.client.input.MouseButtonEvent(x,y,new net.minecraft.client.input.MouseButtonInfo(button,modifiers));
        screen.mouseClicked(event,false);screen.mouseReleased(event);
    }
    private static int calendarStep,calendarWait,calendarWidth,calendarHeight,calendarScale;
    private static net.minecraft.world.SimpleContainer calendarInventory;
    private static java.util.concurrent.CompletableFuture<Boolean> calendarTransfer;
    private static boolean reviewCalendar(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
        if(!(mc.gui.screen() instanceof NoelCalendarScreen screen)||!screen.getMenu().getSlot(32).hasItem()){
            if(++calendarWait>100)throw new AssertionError("Calendar factory or native slot sync failed: "+mc.gui.screen());
            return false;
        }
        var menu=screen.getMenu();
        int step=calendarStep++;
        if(step==0){
            calendarWidth=mc.getWindow().getWidth();calendarHeight=mc.getWindow().getHeight();calendarScale=mc.options.guiScale().get();
            screen.keyPressed(new KeyEvent(InputConstants.KEY_HOME,0,0));
            for(int i=0;i<3;i++)screen.keyPressed(new KeyEvent(InputConstants.KEY_DOWN,0,0));
            if((int)saleField(screen,"day")!=19)throw new AssertionError("Calendar arrows missed day 19");
        }
        if(step==5){
            var days=(int[])saleField(screen,"slotDays");
            if(days[27]!=19||days[8]!=0)throw new AssertionError("Calendar day association does not match server item names");
            capture(api,"noel-calendar");mc.getWindow().setWindowed(1024,768);mc.options.guiScale().set(3);mc.resizeGui();
        }
        if(step==10){
            if(!screen.journalVisible()||(int)saleField(screen,"day")!=19)throw new AssertionError("Calendar lost selection on resize");
            var f6=new KeyEvent(InputConstants.KEY_F6,0,0);
            screen.keyPressed(f6);screen.keyPressed(f6);screen.keyReleased(f6);
            if(screen.journalVisible()||mc.player.containerMenu!=menu)throw new AssertionError("Held F6 reopened or replaced the server chest");
            screen.keyPressed(f6);screen.keyReleased(f6);
            var slot=menu.getSlot(32);
            int gx=(int)saleField(screen,"x")+(int)saleField(screen,"journalWidth")+6;
            var top=net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField("topPos");top.setAccessible(true);
            int gy=top.getInt(screen);
            saleClick(screen,gx+slot.x+8,gy+slot.y+8,0,0);
            if(menu.getCarried().getCount()!=24)throw new AssertionError("Calendar missed last native day slot");
            var cx=NoelCalendarScreen.class.getDeclaredMethod("columnEdge",int.class);cx.setAccessible(true);
            var cy=NoelCalendarScreen.class.getDeclaredMethod("rowTop",int.class);cy.setAccessible(true);
            saleClick(screen,(int)cx.invoke(screen,5)+5,(int)cy.invoke(screen,3)+5,0,0);
            if((int)saleField(screen,"day")!=24||menu.getCarried().getCount()!=24)throw new AssertionError("Reading a calendar day moved the carried stack");
            var target=menu.getSlot(0);saleClick(screen,gx+target.x+8,gy+target.y+8,1,0);
            saleClick(screen,gx+slot.x+8,gy+slot.y+8,0,0);
            kiru.swing.modules.NoelCalendar.codes().put(24,"la-dernière-étoile-de-la-forêt-enneigée");
        }
        if(step==16){
            if(!menu.getCarried().isEmpty()||(int)saleField(screen,"day")!=24)throw new AssertionError("Calendar refresh reset the last day");
            var days=(int[])saleField(screen,"slotDays");
            if(days[0]!=24||days[32]!=24)throw new AssertionError("Calendar day highlighting missed a changed native slot");
            var lines=(List<?>)saleField(screen,"codeLines");var joined=new StringBuilder();
            for(var line:lines)joined.append(((Component)line).getString());
            if(lines.size()<2||!((Component)lines.getFirst()).getString().endsWith("-")
                ||!joined.toString().equals(kiru.swing.modules.NoelCalendar.codes().get(24)))
                throw new AssertionError("Calendar wrapped code lost a word or separator");
            capture(api,"noel-calendar-compact");
            calendarTransfer=mc.getSingleplayerServer().submit(()->calendarInventory.getItem(32).getCount()==23&&calendarInventory.getItem(0).getCount()==1);
        }
        if(step==20){
            if(!calendarTransfer.join())throw new AssertionError("Calendar transfer did not reach original server slots");
            screen.onClose();mc.getWindow().setWindowed(calendarWidth,calendarHeight);mc.options.guiScale().set(calendarScale);mc.resizeGui();
            System.out.println("CALENDAR_JOURNAL_PASSED factory, native server transfer, day mouse and keyboard input, live discovery, resize, held F6 and original view");
            return true;
        }
        return false;
    }
    private static int rankReview,rankWidth,rankHeight,rankScale;
    private static boolean reviewRankings(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
        if(rankReview++==0){
            rankWidth=mc.getWindow().getWidth();rankHeight=mc.getWindow().getHeight();rankScale=mc.options.guiScale().get();
            mc.gui.setScreen(new ServerPreview(MenuRules.Kind.BALTOP));return false;
        }
        var preview=(ServerPreview)mc.gui.screen();
        var key=ServerMenuView.class.getDeclaredMethod("rankKey",int.class);key.setAccessible(true);
        var previous=mc.player.containerMenu;
        try{
            mc.player.containerMenu=preview.fixture;
            switch(rankReview){
                case 5 -> {
                    if(MenuRules.fit(preview.width,preview.height,MenuRules.Kind.BALTOP).rows()<6)throw new AssertionError("Leaderboard still uses oversized rows");
                    capture(api,"balance-table");key.invoke(preview.view,InputConstants.KEY_END);
                }
                case 9 -> {
                    var motion=preview.catalogueScroll().motion;
                    if(motion.max()<=0||motion.position()!=motion.max())throw new AssertionError("Could not reach final player");
                    var l=MenuRules.fit(preview.width,preview.height,MenuRules.Kind.BALTOP);
                    preview.clickAt(l.bodyX()+l.bodyWidth()-33,l.bodyY()-37);
                    if(!preview.view.search.getValue().equals(mc.player.getGameProfile().name()))throw new AssertionError("Own name search missed local profile");
                    mc.getWindow().setWindowed(1024,768);mc.options.guiScale().set(3);mc.resizeGui();
                }
                case 14 -> {
                    key.invoke(preview.view,InputConstants.KEY_DOWN);
                    key.invoke(preview.view,InputConstants.KEY_RETURN);preview.view.releaseKey(InputConstants.KEY_RETURN);
                    if(preview.clicked!=17)throw new AssertionError("Filtered row used the wrong server action");
                    preview.view.search.setValue("Personne_Introuvable");
                }
                case 18 -> {
                    var last=preview.fixture.getSlot(43);var other=preview.fixture.getSlot(42);
                    last.set(item(Items.PLAYER_HEAD,"#35 · Silex_4",0xd1d9ff,"Joueur : Silex_4","Solde : 1 142 900 $"));
                    other.set(item(Items.PLAYER_HEAD,"#34 · LesCristauxBleus_4",0xd1d9ff,"Joueur : LesCristauxBleus_4","Solde : 1 160 000 $"));
                    var l=MenuRules.fit(preview.width,preview.height,MenuRules.Kind.BALTOP);
                    preview.clickAt(l.bodyX()+l.bodyWidth()-33,l.bodyY()-37);
                }
                case 23 -> {
                    var motion=preview.catalogueScroll().motion;
                    if(motion.max()<=0||motion.position()!=motion.max())throw new AssertionError("Clearing search lost final rank");
                    if(preview.view.search.isFocused())throw new AssertionError("Clearing the player search did not return keyboard focus to the table");
                    var moved=preview.fixture.getSlot(42);var shown=moved.getItem();moved.set(new ItemStack(Items.STONE));
                    key.invoke(preview.view,InputConstants.KEY_RETURN);preview.view.releaseKey(InputConstants.KEY_RETURN);
                    if(preview.clicked!=17)throw new AssertionError("Changed ranking stack activated");
                    moved.set(shown);key.invoke(preview.view,InputConstants.KEY_RETURN);
                    if(preview.clicked!=42)throw new AssertionError("Selected player lost after refresh");
                    preview.clicked=-1;key.invoke(preview.view,InputConstants.KEY_RETURN);preview.view.releaseKey(InputConstants.KEY_RETURN);
                    if(preview.clicked!=-1)throw new AssertionError("Held Enter repeated server action");
                    capture(api,"balance-table-compact");
                    mc.getWindow().setWindowed(rankWidth,rankHeight);mc.options.guiScale().set(rankScale);mc.resizeGui();
                    System.out.println("BALANCE_TABLE_PASSED dense rows, local player search, empty search, resize, restored deep rank after reorder, live slot and held key");
                    return true;
                }
            }
        }finally{mc.player.containerMenu=previous;}
        return false;
    }
    private static int checkoutReview,checkoutWidth,checkoutHeight,checkoutScale;
    private static boolean reviewCheckout(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
        if(checkoutReview++==0){
            checkoutWidth=mc.getWindow().getWidth();checkoutHeight=mc.getWindow().getHeight();checkoutScale=mc.options.guiScale().get();
            mc.getWindow().setWindowed(1024,768);mc.options.guiScale().set(3);mc.resizeGui();
            mc.gui.setScreen(new ServerPreview(MenuRules.Kind.QUANTITY));
            return false;
        }
        var preview=(ServerPreview)mc.gui.screen();
        int w=Math.min(410,preview.width-12),x=(preview.width-w)/2;
        var field=ServerMenuView.class.getDeclaredField("checkout");field.setAccessible(true);
        var sheet=field.get(preview.view);
        var key=sheet.getClass().getDeclaredMethod("key",int.class);key.setAccessible(true);
        var previous=mc.player.containerMenu;
        try{
            mc.player.containerMenu=preview.fixture;
            switch(checkoutReview){
                case 6 -> {
                    capture(api,"checkout-quantity");
                    int top=(preview.height-199)/2;
                    preview.clickAt(x+20,top+199-36-33+9);
                    if(preview.clicked!=28)throw new AssertionError("Amount control missed server slot -64");
                    int before=preview.shopActivations;
                    var product=preview.fixture.getSlot(31);var shown=product.getItem();
                    product.set(shown.copyWithCount(2));
                    preview.clickAt(x+w-45,top+199-23);
                    if(preview.shopActivations!=before)throw new AssertionError("Accepted purchase after quantity changed");
                    product.set(shown);key.invoke(sheet,InputConstants.KEY_RETURN);preview.view.releaseKey(InputConstants.KEY_RETURN);
                    if(preview.shopActivations!=before)throw new AssertionError("Enter purchased without selecting an action");
                    key.invoke(sheet,InputConstants.KEY_LEFT);key.invoke(sheet,InputConstants.KEY_RETURN);key.invoke(sheet,InputConstants.KEY_RETURN);
                    preview.view.releaseKey(InputConstants.KEY_RETURN);
                    if(preview.clicked!=35||preview.shopActivations!=before+1)throw new AssertionError("Incorrect or repeated confirmation");
                    for(int i=0;i<13;i++)preview.fixture.getSlot(i).set(item(Items.PAPER,"Option "+(i+1),0xffffff));
                }
                case 10,12,14,16 -> key.invoke(sheet,InputConstants.KEY_PAGEDOWN);
                case 20 -> {
                    int top=(preview.height-199)/2;
                    var slot=sheet.getClass().getDeclaredField("page");slot.setAccessible(true);
                    if(slot.getInt(sheet)<2)throw new AssertionError("Overflow server actions inaccessible");
                    // The last action on the final page is the last original extra.
                    var fieldActions=sheet.getClass().getDeclaredField("actions");fieldActions.setAccessible(true);
                    var actions=(List<?>)fieldActions.get(sheet);
                    boolean found=false;
                    for(var action:actions){
                        var id=action.getClass().getDeclaredMethod("id");id.setAccessible(true);
                        if((int)id.invoke(action)!=12)continue;
                        var use=action.getClass().getDeclaredMethod("keyboard");use.setAccessible(true);((Runnable)use.invoke(action)).run();found=true;
                    }
                    if(!found||preview.clicked!=12)throw new AssertionError("Final server option lost its original slot");
                    preview.clickAt(x+w-50,top+57);
                }
                case 24 -> {
                    key.invoke(sheet,InputConstants.KEY_END);
                    var offset=sheet.getClass().getDeclaredField("offset");offset.setAccessible(true);
                    var maximum=sheet.getClass().getDeclaredField("maxOffset");maximum.setAccessible(true);
                    if(offset.getInt(sheet)==0||offset.getInt(sheet)!=maximum.getInt(sheet))throw new AssertionError("Server description did not reach its last line");
                    key.invoke(sheet,InputConstants.KEY_ESCAPE);
                    mc.getWindow().setWindowed(checkoutWidth,checkoutHeight);mc.options.guiScale().set(checkoutScale);mc.resizeGui();
                    mc.gui.setScreen(new ServerPreview(MenuRules.Kind.PURCHASE_CONFIRM));
                }
                case 30 -> {
                    capture(api,"checkout-confirm");
                    int top=(preview.height-163)/2;
                    preview.clickAt(x+40,top+163-21);
                    if(preview.clicked!=15)throw new AssertionError("Cancel missed original red pane");
                    preview.clickAt(x+w-45,top+163-21);
                    if(preview.clicked!=11)throw new AssertionError("Confirm missed original green pane");
                    System.out.println("CHECKOUT_SHEET_PASSED live unit and total prices, keyboard confirm, changed quantity, compact overflow and original confirm/cancel slots");
                    return true;
                }
            }
        }finally{mc.player.containerMenu=previous;}
        return false;
    }
    private static int autoReview,originalSlot,autoWindowWidth,autoWindowHeight,autoGuiScale;
    private static int drillTick=-1;
    private static boolean drillStarted;
    private static final boolean flightDrill=Boolean.getBoolean("companion.uilab.flightSmoke");
    private static final int oreEnd=flightDrill?32:5;
    private static final int roomEnd=flightDrill?78:6;
    private static double peakFlightStep,lastFlightZ;
    private static volatile int instantCuts;
    private static int flyingStartTick;
    private static boolean toggledInFlight;
    private static int endsReached,overviewTicks,dropTicks;
    private static boolean dropStarted;
    private static final int[] expectedLanes={16,9,2,9,16};
    private static java.util.concurrent.CompletableFuture<Boolean> blockMined;
    private static void verifyAdaptiveMining(net.minecraft.client.Minecraft mc)throws Exception{
        var server=mc.getSingleplayerServer();
        var dimension=mc.level.dimension();
        if(++drillTick==1){
            mc.options.pauseOnLostFocus=false;
            mc.gui.setScreen(null);mc.gameMode.setLocalMode(net.minecraft.world.level.GameType.SURVIVAL);
            mc.player.getInventory().setSelectedSlot(0);
            if(flightDrill){
                mc.options.keyDrop.setKey(InputConstants.UNKNOWN);
                mc.options.keySwapOffhand.setKey(InputConstants.UNKNOWN);
                for(var slotKey:mc.options.keyHotbarSlots)slotKey.setKey(InputConstants.UNKNOWN);
                net.minecraft.client.KeyMapping.resetMapping();
            }
            ModuleSettings.data.autoMining=new ModuleSettings.AutoMiningSettings();ModuleSettings.data.autoMiningEnabled=true;
            server.execute(()->{
                var commands=server.getCommands();var source=server.createCommandSourceStack();
                var player=server.getPlayerList().getPlayers().getFirst();
                for(int slot=0;slot<9;slot++)player.getInventory().setItem(slot,ItemStack.EMPTY);
                // Only the server knows this pickaxe cuts five wide and three high.
                net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register((world,miner,cell,state,entity)->{
                    if(world!=server.getLevel(dimension)||cell.getZ()<1||cell.getZ()>oreEnd||cell.getY()<145||cell.getY()>147
                        ||cell.getX()<0||cell.getX()>18||!state.is(net.minecraft.world.level.block.Blocks.STONE))return;
                    if(flightDrill&&state.getDestroyProgress(miner,world,cell)>=1)instantCuts++;
                    for(int dx=-2;dx<=2;dx++)for(int dy=-1;dy<=1;dy++){
                        var neighbor=cell.offset(dx,dy,0);
                        if(world.getBlockState(neighbor).is(net.minecraft.world.level.block.Blocks.STONE))world.removeBlock(neighbor,false);
                    }
                });
                for(var cmd:List.of("gamemode survival @a","fill -1 "+(flightDrill?141:144)+" -3 19 148 "+(roomEnd+1)+" bedrock",
                    "fill 0 "+(flightDrill?142:145)+" -2 18 148 "+roomEnd+" air","fill 0 145 1 18 147 "+oreEnd+" stone",
                    "tp @a 17.15 145 -1.5 14 0","item replace entity @a hotbar.0 with diamond_pickaxe"))
                    commands.performPrefixedCommand(source,cmd);
                if(flightDrill){
                    commands.performPrefixedCommand(source,"attribute @a[limit=1] minecraft:block_break_speed base set 1024");
                    var abilities=player.getAbilities();
                    abilities.mayfly=true;abilities.flying=true;abilities.setFlyingSpeed(1f);
                    player.onUpdateAbilities();
                }
            });
        }
        var inv=mc.player.getInventory();
        var pos=mc.player.position();
        if(drillTick>(flightDrill?1500:900))throw new AssertionError("Row drill timed out after "+endsReached+" ends: "+AutoMining.status()+" at "+pos);
        if(!drillStarted&&drillTick>=(flightDrill?30:6)&&Math.abs(pos.x-17.15)<.1&&(!flightDrill||mc.player.getAbilities().flying)&&inv.getSelectedItem().is(Items.DIAMOND_PICKAXE)){
            // The inventory and teleport packets can arrive before the first block batch.
            mc.player.setYRot(14);mc.player.setXRot(0);
            var target=mc.player.pick(mc.player.blockInteractionRange(),1,false);
            if(!(target instanceof net.minecraft.world.phys.BlockHitResult block)
                ||target.getType()!=net.minecraft.world.phys.HitResult.Type.BLOCK||block.getBlockPos().getX()!=16||block.getBlockPos().getZ()!=1)return;
            var focus=mc.getWindow().getClass().getDeclaredField("focused");focus.setAccessible(true);focus.setBoolean(mc.getWindow(),true);
            net.minecraft.client.KeyMapping.click(InputConstants.getKey("key.keyboard.j"));drillStarted=true;
        }else if(drillStarted&&endsReached<expectedLanes.length){
            if(AutoMining.status().endsWith("Minage en ligne droite")&&Math.abs(mc.player.getXRot())>.01)throw new AssertionError("Camera pitch changed at "+pos+" pitch="+mc.player.getXRot()+" tool="+AutoMining.dimensions()+" tick="+drillTick);
            if(flightDrill){
                if(!mc.player.getAbilities().flying||Math.abs(pos.y-145)>.15)throw new AssertionError("Lost flight altitude at "+pos+" flying="+mc.player.getAbilities().flying+" state="+AutoMining.status()+" tick="+drillTick);
                if(lastFlightZ!=0)peakFlightStep=Math.max(peakFlightStep,Math.abs(pos.z-lastFlightZ));
                lastFlightZ=pos.z;
            }
            int lane=expectedLanes[endsReached];
            if((endsReached%2==0?pos.z>roomEnd-.15:pos.z<-.85)&&Math.abs(pos.x-(lane+.5))<.15){
                endsReached++;
                if(endsReached==1&&!AutoMining.dimensions().contains("5 × 3 × 1"))
                    throw new AssertionError("Undeclared five-wide server cut was not learned: "+AutoMining.dimensions());
                if(flightDrill&&endsReached==1)mc.gui.setScreen(new net.minecraft.client.gui.screens.ChatScreen("flight drill",false));
                System.out.println("AUTOMINE_ROW_END "+endsReached+" lane="+lane+" pos="+pos);
            }
        }else if(endsReached==expectedLanes.length&&blockMined==null){
            blockMined=server.submit(()->{
                for(int x=0;x<=18;x++)for(int y=145;y<=147;y++)for(int z=1;z<=oreEnd;z++){
                    boolean wall=x==5||x==6||x==12||x==13;
                    var actual=server.getLevel(dimension).getBlockState(new net.minecraft.core.BlockPos(x,y,z));
                    if(wall?!actual.is(net.minecraft.world.level.block.Blocks.STONE):!actual.isAir())return false;
                }
                return true;
            });
        }else if(blockMined!=null&&blockMined.isDone()){
            if(!blockMined.join())throw new AssertionError("At least one stone block remains in a tested lane");
            if(!AutoMining.active()||!inv.getSelectedItem().is(Items.DIAMOND_PICKAXE))
                throw new AssertionError("Did not keep the held pickaxe: "+inv.getSelectedItem()+" · "+AutoMining.status());
            if(flightDrill){
                if(!(mc.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen)||mc.mouseHandler.isMouseGrabbed())
                    throw new AssertionError("Chat lost focus during flight turns");
                mc.gui.setScreen(null);
            }
            net.minecraft.client.KeyMapping.click(InputConstants.getKey("key.keyboard.j"));
            blockMined=null;endsReached++;
        }else if(endsReached>expectedLanes.length){
            if(overviewTicks==0&&flyingStartTick==0&&AutoMining.active())return;
            if(flightDrill){
                if(peakFlightStep<8||instantCuts!=3*oreEnd)throw new AssertionError("Incomplete high-speed test: peak="+peakFlightStep+" instantCuts="+instantCuts);
                if(++flyingStartTick==1){
                    server.execute(()->server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 9.5 145 0.5 0 0"));
                    return;
                }
                if(!toggledInFlight){
                    if(Math.abs(pos.x-9.5)>.15)return;
                    mc.options.keyUp.setDown(true);mc.options.keySprint.setDown(true);
                    if(mc.player.getDeltaMovement().z<8)return;
                    net.minecraft.client.KeyMapping.click(InputConstants.getKey("key.keyboard.j"));
                    toggledInFlight=true;return;
                }
                if(!AutoMining.active())throw new AssertionError("Held forward cancelled a flying start: "+AutoMining.status());
                if(!AutoMining.status().startsWith("Rangée 2 ·")||pos.z>55)return;
                mc.options.keyUp.setDown(false);mc.options.keySprint.setDown(false);
                if(Math.abs(pos.x-2.5)>.15)throw new AssertionError("Flying restart lost the measured pickaxe width at "+pos);
                AutoMining.stop();
                System.out.println("AUTOMINE_FLIGHT_PASSED peak="+peakFlightStep+" blocks/tick, "+instantCuts+" instant server cuts; three five-wide lanes, two-block walls and a running start above eight blocks/tick verified");
                done=true;mc.stop();return;
            }
            if(overviewTicks++==0){
                server.execute(()->{
                    var commands=server.getCommands();var source=server.createCommandSourceStack();
                    for(var command:List.of("gamemode spectator @a","time set noon","weather clear","tp @a 9.5 160 -8 0 50"))
                        commands.performPrefixedCommand(source,command);
                });
                if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();
            }
            if(overviewTicks==30){
                net.minecraft.client.Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(),image->{
                    try{image.writeToFile(Path.of(System.getProperty("companion.uilab.root"),"build","automine-tunnels.png"));}
                    catch(Exception failure){throw new RuntimeException(failure);}
                    finally{image.close();}
                });
            }
            if(overviewTicks<45)return;
            if(++dropTicks==1){
                server.execute(()->{
                    var commands=server.getCommands();var source=server.createCommandSourceStack();
                    for(var command:List.of("fill 30 142 0 34 150 10 air","fill 30 142 0 34 142 10 bedrock","fill 30 144 0 34 144 2 bedrock","fill 32 143 8 32 144 8 stone",
                        "gamemode survival @a","tp @a 32.5 145 0.5 0 0","item replace entity @a weapon.mainhand with iron_pickaxe"))commands.performPrefixedCommand(source,command);
                });
                return;
            }
            if(!dropStarted&&Math.abs(pos.x-32.5)<.1&&!mc.player.isSpectator()){
                kiru.swing.modules.ModuleControls.toggle("auto");dropStarted=true;
            }
            if(!dropStarted||pos.z<9)return;
            if(!mc.level.getBlockState(new net.minecraft.core.BlockPos(32,143,8)).isAir()
                ||!mc.level.getBlockState(new net.minecraft.core.BlockPos(32,144,8)).isAir())
                throw new AssertionError("Single-block pickaxe left a feet or head obstruction");
            if(!AutoMining.active()||Math.abs(pos.y-143)>.1||Math.abs(pos.x-32.5)>.15||Math.abs(mc.player.getXRot())>.01)
                throw new AssertionError("Floor opening interrupted the straight row at "+pos);
            AutoMining.stop();
            ModuleSettings.data.autoMining=originalAuto;ModuleSettings.data.autoMiningEnabled=originalShortcut;
            System.out.println("AUTOMINE_TUNNELS_PASSED crosshair column alignment, 5x3x1 level pitch, 7-block strides, five row ends, two-block descent and single-block tool clearance");
            done=true;mc.stop();
        }
        if(drillTick%80==0)System.out.println("AUTOMINE_DRILL state="+AutoMining.status()+" position="+pos+" held="+inv.getSelectedItem());
    }
    private static final ItemStack[] originalBar=new ItemStack[9];
    private static ModuleSettings.AutoMiningSettings originalAuto;
    private static boolean originalShortcut;
    private static boolean reviewAutoMining(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
        var inv=mc.player.getInventory();
        switch(autoReview++){
            case 0 -> {
                originalAuto=ModuleSettings.data.autoMining;originalShortcut=ModuleSettings.data.autoMiningEnabled;
                ModuleSettings.data.autoMining=new ModuleSettings.AutoMiningSettings();ModuleSettings.data.autoMiningEnabled=true;
                originalSlot=inv.getSelectedSlot();
                for(int i=0;i<9;i++){originalBar[i]=inv.getItem(i).copy();inv.setItem(i,ItemStack.EMPTY);}
                inv.setSelectedSlot(0);inv.setItem(0,new ItemStack(Items.TORCH));
                var worn=new ItemStack(Items.NETHERITE_PICKAXE);worn.setDamageValue(worn.getMaxDamage()-2);
                inv.setItem(1,worn);inv.setItem(2,new ItemStack(Items.IRON_PICKAXE));
                inv.setItem(5,item(Items.DIAMOND_PICKAXE,"Pioche des galeries",0xabdaff,"Zone de minage : 3 × 3 × 2"));
                inv.setSelectedSlot(5);
                if(!AutoMining.detectedTool().contains("case 6")||!AutoMining.dimensions().contains("3 × 3 × 2")||inv.getSelectedSlot()!=5)
                    throw new AssertionError("Incorrect tool preview or hotbar changed during preview");
                inspector("document.querySelector('[data-action=\"open:auto\"]').click()");
            }
            case 8 -> {
                inspector("function launchButtons(){return document.querySelectorAll('.mining-controls button')} function launchState(){return document.querySelector('.mining-status').dataset.state}");
                inspectorCheck("current.module.id==='auto'&&launchState()==='ready'&&!launchButtons()[0].disabled&&launchButtons()[1].disabled&&document.querySelector('.mining-facts').textContent.includes('3 × 3 × 2')&&document.querySelector('.mining-facts').textContent.includes('Pioche des galeries')");
                capture(api,"automine-start");
                inspector("launchButtons()[0].click()");
            }
            case 17 -> {
                if(!AutoMining.active()||inv.getSelectedSlot()!=5||AutoMining.input(mc.options.keyAttack,false))
                    throw new AssertionError("Start control failed to keep the held tool and isolate settings input");
                inspectorCheck("launchState()==='active'&&launchButtons()[0].disabled&&!launchButtons()[1].disabled");
                inspector("launchButtons()[1].click()");
            }
            case 25 -> {
                if(AutoMining.active())throw new AssertionError("Stop button did not release the session");
                inv.setItem(2,ItemStack.EMPTY);inv.setItem(5,ItemStack.EMPTY);
                autoWindowWidth=mc.getWindow().getWidth();autoWindowHeight=mc.getWindow().getHeight();autoGuiScale=mc.options.guiScale().get();
                mc.getWindow().setWindowed(1024,768);mc.options.guiScale().set(3);mc.resizeGui();
            }
            case 34 -> {
                inspectorCheck("launchState()==='blocked'&&launchButtons()[0].disabled&&document.querySelector('.mining-status').textContent.includes('pioche')");
                inspectorCheck("launchButtons()[0].getBoundingClientRect().right<=document.querySelector('#vector-module-fields').getBoundingClientRect().right+1");
                capture(api,"automine-tool-needed");
            }
            case 41 -> {
                inv.setItem(5,new ItemStack(Items.DIAMOND_PICKAXE));
            }
            case 48 -> {
                inspectorCheck("launchState()==='ready'&&!launchButtons()[0].disabled&&!document.querySelector('[data-mining-group]')");
            }
            case 55 -> {
                mc.getWindow().setWindowed(autoWindowWidth,autoWindowHeight);mc.options.guiScale().set(autoGuiScale);mc.resizeGui();
                ModuleSettings.data.autoMining.adaptive=false;
                ModuleSettings.data.autoMining.forward=false;
                ModuleSettings.data.autoMining.mine=false;
                kiru.swing.modules.ModuleControls.toggle("auto");
                if(!AutoMining.active()||inv.getSelectedSlot()!=5)throw new AssertionError("Module toggle did not start held tool with a legacy profile");
                kiru.swing.modules.ModuleControls.toggle("auto");
                if(AutoMining.active())throw new AssertionError("Module toggle did not stop the route");
                for(int i=0;i<9;i++)inv.setItem(i,originalBar[i]);
                inv.setSelectedSlot(originalSlot);
                ModuleSettings.data.autoMining=originalAuto;ModuleSettings.data.autoMiningEnabled=originalShortcut;
                mc.gui.screen().onClose();
                System.out.println("AUTOMINE_LAUNCHER_PASSED ready, running behind settings, stop, missing tool, recovery after hotbar change, compact layout and single route");
                System.out.println("AUTOMINE_START_PASSED settings action, held pickaxe, footprint, module toggle and legacy profile");
                return true;
            }
        }
        return false;
    }
    private static int hudKeyStep,hudDirection,hudWindowWidth,hudWindowHeight;
    private static kiru.swing.hud.HudEditHistory.Snapshot hudOriginal,hudAuto,hudMoved;
    private static kiru.swing.hud.PanelLayout.Bounds hudStart;
    private static kiru.swing.hud.HudEditor webEditor;
    private static void hudKey(net.minecraft.client.gui.screens.Screen screen,int key,int mods,boolean down){
        if(!kiru.swing.web.WebUi.key(screen,new KeyEvent(key,0,mods),down))throw new AssertionError("HUD key was not routed");
    }
    private static boolean reviewHudKeys(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
        var editor=(kiru.swing.hud.HudEditor)mc.gui.screen();
        var panel=kiru.swing.hud.HudLayout.settings.session;
        switch(hudKeyStep++){
            case 0 -> {
                webEditor=editor;hudOriginal=kiru.swing.hud.HudEditHistory.capture();
                panel.positioned=false;panel.scale=1.15;panel.opacity=1;
                hudAuto=kiru.swing.hud.HudEditHistory.capture();
            }
            case 4 -> {
                hudStart=sessionBounds();
                hudDirection=hudStart.x()>8?-1:1;
                int key=hudDirection<0?InputConstants.KEY_LEFT:InputConstants.KEY_RIGHT;
                hudKey(editor,key,0,true);hudKey(editor,key,0,true);
                hudKey(editor,key,InputConstants.MOD_SHIFT,true);hudKey(editor,key,0,false);
            }
            case 8 -> {
                var box=sessionBounds();
                if(Math.abs(box.x()-hudStart.x()-7*hudDirection)>1||Math.abs(box.y()-hudStart.y())>1
                    ||Math.abs(box.width()-hudStart.width())>2||Math.abs(box.height()-hudStart.height())>2)
                    throw new AssertionError("Batched HUD nudges moved or resized the panel incorrectly: "+hudStart+" to "+box);
                hudMoved=kiru.swing.hud.HudEditHistory.capture();
                hudKey(editor,InputConstants.KEY_Z,InputConstants.MOD_CONTROL,true);
                if(!hudAuto.equals(kiru.swing.hud.HudEditHistory.capture()))throw new AssertionError("One undo did not recover automatic placement");
                hudKey(editor,InputConstants.KEY_Y,InputConstants.MOD_CONTROL,true);
                if(!hudMoved.equals(kiru.swing.hud.HudEditHistory.capture()))throw new AssertionError("Redo lost part of the keyboard gesture");
                hudKey(editor,InputConstants.KEY_A,0,true);
            }
            case 13 -> {
                inspectorCheck("current.tray==='ALIGN'&&!!document.querySelector('[data-action=\"align:2\"]')");
                inspector("document.querySelector('[data-action=\"align:2\"]').click();document.querySelector('[data-action=\"align:3\"]').click()");
            }
            case 18 -> {
                var box=sessionBounds();
                if(Math.abs(editor.width-box.width()-box.x()-8)>1||box.y()!=8)throw new AssertionError("Alignment on the second axis lost the first: "+box+" in "+editor.width+" × "+editor.height+" saved "+panel.x+", "+panel.y+" label "+inspector("current.position"));
                inspectorCheck("current.tray==='ALIGN'&&document.querySelector('.hud-position strong').textContent===current.position");
                capture(api,"hud-precision");
                for(int i=0;i<4;i++)hudKey(editor,InputConstants.KEY_RIGHT,InputConstants.MOD_SHIFT,true);
                hudKey(editor,InputConstants.KEY_RIGHT,0,false);
            }
            case 22 -> {
                var box=sessionBounds();
                if(box.x()+box.width()!=editor.width)throw new AssertionError("Keyboard movement missed the right edge");
                hudKey(editor,InputConstants.KEY_RIGHT,0,true);hudKey(editor,InputConstants.KEY_RIGHT,0,false);
                hudKey(editor,InputConstants.KEY_Z,InputConstants.MOD_CONTROL,true);
                inspector("document.querySelector('input[data-field=opacity]').focus()");
                hudKey(editor,InputConstants.KEY_LEFT,0,true);hudKey(editor,InputConstants.KEY_LEFT,0,false);
            }
            case 27 -> {
                var box=sessionBounds();
                if(Math.abs(editor.width-box.width()-box.x()-8)>1||panel.opacity>=1)
                    throw new AssertionError("Focused opacity range did not own the arrow key or no-op movement consumed undo");
                UiOptions.current.webUi=false;
                mc.gui.setScreen(new kiru.swing.hud.HudEditor(kiru.swing.hud.HudLayout.Widget.SESSION));
            }
            case 32 -> {
                var before=kiru.swing.hud.HudEditHistory.capture();
                editor.keyPressed(new KeyEvent(InputConstants.KEY_A,0,0));
                var left=editor.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance)
                    .map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Gauche")).findFirst().orElseThrow();
                var click=new net.minecraft.client.input.MouseButtonEvent(left.getX()+3,left.getY()+3,new net.minecraft.client.input.MouseButtonInfo(0,0));
                editor.mouseClicked(click,false);editor.mouseReleased(click);
                if(before.equals(kiru.swing.hud.HudEditHistory.capture()))throw new AssertionError("Native alignment ignored click");
                editor.keyPressed(new KeyEvent(InputConstants.KEY_Z,0,InputConstants.MOD_CONTROL));
                if(!before.equals(kiru.swing.hud.HudEditHistory.capture()))throw new AssertionError("Native alignment could not be undone");
                kiru.swing.hud.HudEditHistory.restore(hudOriginal);
                UiOptions.current.webUi=true;mc.gui.setScreen(webEditor);
            }
            case 38 -> inspector("document.querySelector('[data-action=widgets]').click()");
            case 43 -> inspector("document.querySelector('[data-action=examples]').click();document.querySelector('[data-action=alignment]').click()");
            case 48 -> inspector("document.querySelector('[data-action=\"align:2\"]').click();document.querySelector('[data-action=\"align:4\"]').click()");
            case 53 -> {
                inspectorCheck("current.tray==='ALIGN'&&!current.examples");
                inspectHudClearance(editor,true);
                capture(api,"hud-placement-live");
                inspector("document.querySelector('[data-action=\"align:0\"]').click();document.querySelector('[data-action=dock]').click()");
            }
            case 58 -> {
                inspectHudClearance(editor,false);
                inspectorCheck("current.dockTop&&document.querySelector('.hud-inspector').getBoundingClientRect().top<=9");
                hudWindowWidth=mc.getWindow().getWidth();hudWindowHeight=mc.getWindow().getHeight();
                mc.getWindow().setWindowed(1024,768);mc.resizeGui();
            }
            case 65 -> {
                inspectHudClearance(editor,false);
                var meters=kiru.swing.hud.HudLayout.bounds.get(kiru.swing.hud.HudLayout.Widget.STATUS);
                if(meters==null||kiru.swing.hud.HudPacking.overlaps(sessionBounds(),meters,0))
                    throw new AssertionError("Compact session and status collide: "+sessionBounds()+" / "+meters);
                System.out.println("HUD_COMPACT_STATUS_PASSED "+meters);
                capture(api,"hud-inspector-compact");
                inspector("var dockRect=document.querySelector('[data-action=dock]').getBoundingClientRect()");
                double x=editor.width*Double.parseDouble(inspector("(dockRect.x+dockRect.width/2)/innerWidth"));
                double y=editor.height*Double.parseDouble(inspector("(dockRect.y+dockRect.height/2)/innerHeight"));
                if(!kiru.swing.web.WebUi.controlContains(editor,x,y))throw new AssertionError("Moved HUD inspector lost its button hit area");
                kiru.swing.web.WebUi.mouse(editor,0,x,y,-1);
                kiru.swing.web.WebUi.mouse(editor,1,x,y,0);
                kiru.swing.web.WebUi.mouse(editor,2,x,y,0);
            }
            case 71 -> {
                inspectorCheck("!current.dockTop&&!document.querySelector('.hud-inspector').classList.contains('at-top')");
                mc.getWindow().setWindowed(hudWindowWidth,hudWindowHeight);mc.resizeGui();
                kiru.swing.hud.HudEditHistory.restore(hudOriginal);
                inspector("document.querySelector('[data-action=widgets]').click()");
            }
            case 78 -> {mc.getWindow().setWindowed(854,480);mc.resizeGui();}
            case 84 -> {
                inspector("function toolsEnd(){var s=document.querySelector('.hud-inspector');return s.scrollTop>0&&Math.abs(s.scrollHeight-s.clientHeight-s.scrollTop)<2} var pickerRect=document.querySelector('.hud-inspector').getBoundingClientRect()");
                inspectorCheck("current.tray==='WIDGETS'&&document.querySelector('.hud-inspector').scrollHeight>pickerRect.height");
                double x=editor.width*Double.parseDouble(inspector("(pickerRect.x+pickerRect.width/2)/innerWidth"));
                double y=editor.height*Double.parseDouble(inspector("(pickerRect.y+pickerRect.height/2)/innerHeight"));
                kiru.swing.web.WebUi.wheel(editor,x,y,0,-200);
            }
            case 91 -> {
                inspectorCheck("toolsEnd()");
                inspector("document.querySelector('[data-action=examples]').click()");
            }
            case 98 -> {
                inspectorCheck("toolsEnd()&&current.examples");
                inspector("document.querySelector('[data-action=adjust]').click()");
            }
            case 105 -> {
                inspectorCheck("current.tray==='ADJUST'&&document.querySelector('.hud-inspector').scrollTop===0");
                mc.getWindow().setWindowed(hudWindowWidth,hudWindowHeight);mc.resizeGui();
            }
            case 112 -> inspector("document.querySelector('[data-action=adjust]').click()");
            case 119 -> {
                inspectorCheck("current.tray==='NONE'&&current.examples");
                System.out.println("HUD_INSPECTOR_PASSED selected panel clear on both sides, resize, top and bottom docking, real mouse hit area");
                System.out.println("HUD_PRECISION_PASSED batched nudges, held gesture undo and redo, automatic size, independent alignment axes, edge clamping, focused range and native alignment undo");
                return true;
            }
        }
        return false;
    }

    private static int cornerStep,cornerScale;
    private static kiru.swing.hud.PanelLayout.Bounds cornerStart;
    private static kiru.swing.hud.HudEditHistory.Snapshot beforeCorner,afterCorner,firstCorner;
    private static void cornerMouse(kiru.swing.hud.HudEditor editor,int type,int x,int y){
        if(UiOptions.current.webUi){kiru.swing.web.WebUi.mouse(editor,type,x,y,type==0?-1:0);return;}
        var event=new net.minecraft.client.input.MouseButtonEvent(x,y,new net.minecraft.client.input.MouseButtonInfo(0,0));
        if(type==1)editor.mouseClicked(event,false);else if(type==2)editor.mouseReleased(event);else editor.mouseDragged(event,0,0);
    }
    private static boolean reviewHudCorners(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
        var editor=(kiru.swing.hud.HudEditor)mc.gui.screen();
        int step=cornerStep++;
        if(step==0){
            var panel=kiru.swing.hud.HudLayout.settings.session;
            panel.positioned=true;panel.x=.5;panel.y=.5;panel.scale=.88;
            cornerScale=mc.options.guiScale().get();
        }
        if(step>=4&&step<36){
            int corner=(step-4)/8,phase=(step-4)%8;
            boolean left=(corner%2)==0,top=corner<2;
            if(phase==0){
                beforeCorner=kiru.swing.hud.HudEditHistory.capture();cornerStart=sessionBounds();
                int x=left?cornerStart.x()-2:cornerStart.x()+cornerStart.width()+2;
                int y=top?cornerStart.y()-2:cornerStart.y()+cornerStart.height()+2;
                cornerMouse(editor,1,x,y);cornerMouse(editor,0,x,y+(top?-8:8));
            }else if(phase==3){
                var b=sessionBounds();
                if(b.height()<=cornerStart.height()||Math.abs((left?b.x()+b.width():b.x())-(left?cornerStart.x()+cornerStart.width():cornerStart.x()))>2
                    ||Math.abs((top?b.y()+b.height():b.y())-(top?cornerStart.y()+cornerStart.height():cornerStart.y()))>2)
                    throw new AssertionError("Wrong HUD anchor after vertical corner drag "+corner+": "+cornerStart+" -> "+b);
                if(corner==0)capture(api,"hud-corner-resize");
                if(corner==1){
                    var esc=new KeyEvent(InputConstants.KEY_ESCAPE,0,0);
                    kiru.swing.web.WebUi.key(editor,esc,true);kiru.swing.web.WebUi.key(editor,esc,true);
                    kiru.swing.web.WebUi.key(editor,esc,false);
                    if(editor.canvasOnly()||mc.gui.screen()!=editor||!beforeCorner.equals(kiru.swing.hud.HudEditHistory.capture()))throw new AssertionError("Escape did not cancel just this gesture");
                }
                afterCorner=kiru.swing.hud.HudEditHistory.capture();
                if(corner==3){
                    mc.options.guiScale().set(2);mc.resizeGui();
                    if(editor.canvasOnly())throw new AssertionError("Window resize left the pointer captured");
                }
                cornerMouse(editor,2,b.x(),b.y());
                if(corner==0)firstCorner=afterCorner;
                if(corner!=1&&afterCorner.equals(beforeCorner))throw new AssertionError("Released corner resize was lost");
            }else if(phase==6&&corner!=1){
                if(!afterCorner.equals(kiru.swing.hud.HudEditHistory.capture()))throw new AssertionError("GUI scale changed saved HUD layout");
                var undo=new KeyEvent(InputConstants.KEY_Z,0,InputConstants.MOD_CONTROL);
                if(UiOptions.current.webUi)kiru.swing.web.WebUi.key(editor,undo,true);else editor.keyPressed(undo);
                if(!beforeCorner.equals(kiru.swing.hud.HudEditHistory.capture()))throw new AssertionError("A corner resize did not undo as one edit");
            }
            if(corner==1&&phase==7){
                hudKey(editor,InputConstants.KEY_Y,InputConstants.MOD_CONTROL,true);
                if(!firstCorner.equals(kiru.swing.hud.HudEditHistory.capture()))throw new AssertionError("Cancelling a drag cleared the earlier redo");
                hudKey(editor,InputConstants.KEY_Z,InputConstants.MOD_CONTROL,true);
                UiOptions.current.webUi=false;
                mc.gui.setScreen(new kiru.swing.hud.HudEditor(kiru.swing.hud.HudLayout.Widget.SESSION));
                var hide=mc.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance)
                    .map(net.minecraft.client.gui.components.Button.class::cast).filter(button->button.getMessage().getString().equals("Masquer")).findFirst().orElseThrow();
                var press=new net.minecraft.client.input.MouseButtonEvent(hide.getX()+3,hide.getY()+3,new net.minecraft.client.input.MouseButtonInfo(0,0));
                mc.gui.screen().mouseClicked(press,false);mc.gui.screen().mouseReleased(press);
            }
        }
        if(step!=37)return false;
        UiOptions.current.webUi=true;mc.options.guiScale().set(cornerScale);mc.resizeGui();
        System.out.println("HUD_CORNERS_PASSED four visible handles, vertical resizing, anchored opposite corners, Escape cancellation, undo and GUI scale changes across native and Ultralight editors");
        return true;
    }
    private static int settingsHomeStep,homeWidth,homeHeight,homeScale;
    private static Screen settingsParent;
    private static boolean reviewSettingsHome(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
        switch(settingsHomeStep++){
            case 0 -> {
                settingsParent=mc.gui.screen();
                inspector("function homeCards(){return Array.from(document.querySelectorAll('.settings-launchers .settings-destination'))}"+
                    "function homeColumns(){var cards=homeCards(),y=cards[0].getBoundingClientRect().top;return cards.filter(b=>Math.abs(b.getBoundingClientRect().top-y)<2).length}");
                inspectorCheck("homeCards().length===6&&homeColumns()>=2&&homeCards().every(b=>b.querySelector('svg')&&b.getBoundingClientRect().height>40&&Math.abs(b.getBoundingClientRect().width-b.parentElement.getBoundingClientRect().width)<=2)");
                capture(api,"vector-settings");
                inspector("var keyOn=function(e,k){e.dispatchEvent(new KeyboardEvent('keydown',{key:k,bubbles:true,cancelable:true}))};"+
                    "var field=document.querySelector('#settings-search');field.focus();keyOn(field,'ArrowDown');keyOn(document.activeElement,'End')");
                inspectorCheck("document.activeElement===homeCards()[5]");
                inspector("keyOn(document.activeElement,'Home');keyOn(document.activeElement,'ArrowRight')");
                inspectorCheck("document.activeElement===homeCards()[1]");
                inspector("document.activeElement.click()");
            }
            case 4 -> {
                inspectorCheck("current.section==='Lisibilité'");
                inspector("document.querySelector('.vector-section-list button').click()");
                homeWidth=mc.getWindow().getWidth();homeHeight=mc.getWindow().getHeight();homeScale=mc.options.guiScale().get();
                mc.getWindow().setWindowed(854,600);mc.options.guiScale().set(3);mc.resizeGui();
            }
            case 10 -> {
                inspectorCheck("homeCards().length===6&&homeCards().every(b=>b.scrollWidth<=b.clientWidth+1&&b.getBoundingClientRect().right<=innerWidth&&Math.abs(b.getBoundingClientRect().width-b.parentElement.getBoundingClientRect().width)<=2)");
                capture(api,"settings-home-compact");
                inspector("var search=document.querySelector('#settings-search');search.value='pioche allure';search.dispatchEvent(new Event('input',{bubbles:true}))");
                inspectorCheck("document.querySelectorAll('.destination-row:not([hidden])').length===1");
                inspector("document.querySelector('[data-vector-clear]').click()");
                inspectorCheck("document.querySelectorAll('.destination-row:not([hidden])').length===6");
                mc.getWindow().setWindowed(homeWidth,homeHeight);mc.options.guiScale().set(homeScale);mc.resizeGui();
            }
            case 15 -> inspector("document.querySelectorAll('.settings-destination')[0].click()");
            case 19 -> {
                inspectorCheck("current.section==='Apparence'");inspector("document.querySelector('.vector-section-list button').click()");
            }
            case 23 -> inspector("document.querySelectorAll('.settings-destination')[2].click()");
            case 27 -> {
                if(!(mc.gui.screen() instanceof kiru.swing.hud.HudEditor))throw new AssertionError("HUD settings card missed the editor");
                mc.gui.setScreen(settingsParent);
            }
            case 31 -> inspector("document.querySelectorAll('.settings-destination')[3].click()");
            case 35 -> {
                if(!(mc.gui.screen() instanceof kiru.swing.modules.KeybindScreen))throw new AssertionError("Shortcut settings card missed the key bindings");
                mc.gui.setScreen(settingsParent);
            }
            case 39 -> inspector("document.querySelectorAll('.settings-destination')[4].click()");
            case 43 -> {
                inspectorCheck("current.module.id==='auto'");mc.gui.setScreen(settingsParent);
            }
            case 47 -> inspector("document.querySelectorAll('.settings-destination')[5].click()");
            case 51 -> {
                inspectorCheck("current.section==='Mises à jour'");
                UiOptions.current.webUi=false;
                mc.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(null));
            }
            case 56 -> {
                var screen=mc.gui.screen();
                var cards=screen.children().stream().filter(c->c.getClass().getSimpleName().equals("SettingAction"))
                    .map(net.minecraft.client.gui.components.Button.class::cast).toList();
                if(cards.size()!=6)throw new AssertionError("Native settings lost a destination");
                capture(api,"settings-home-native");
                var card=cards.get(1);
                var press=new net.minecraft.client.input.MouseButtonEvent(card.getX()+4,card.getY()+4,new net.minecraft.client.input.MouseButtonInfo(0,0));
                screen.mouseClicked(press,false);screen.mouseReleased(press);
                if(screen.children().stream().anyMatch(c->c==card))throw new AssertionError("Native settings destination did not open");
                UiOptions.current.webUi=true;
                System.out.println("SETTINGS_HOME_PASSED responsive destination cards, full-card action, multiword search, clear and native destination");
                return true;
            }
        }
        return false;
    }

    private static void inspectHudClearance(kiru.swing.hud.HudEditor editor,boolean inspectorOnLeft)throws Exception{
        var box=sessionBounds();
        inspector("var toolRect=document.querySelector('.hud-inspector').getBoundingClientRect()");
        inspectorCheck("toolRect.left>=0&&toolRect.right<=innerWidth+1&&toolRect.top>=0&&toolRect.bottom<=innerHeight+1");
        double toolEdge=Double.parseDouble(inspector(inspectorOnLeft?"toolRect.right/innerWidth":"toolRect.left/innerWidth"))*editor.width;
        if(inspectorOnLeft?toolEdge>=box.x():toolEdge<=box.x()+box.width())throw new AssertionError("HUD inspector crosses selected panel: "+toolEdge+" "+box);
        if(kiru.swing.web.WebUi.controlContains(editor,box.x()+box.width()/2.,box.y()+box.height()/2.))
            throw new AssertionError("HUD inspector intercepts the selected panel");
    }

    private static int directoryReview,directoryWidth,directoryHeight,zoomBindingStep;
    private static boolean directoryFps;
    private static kiru.swing.modules.HubScreen directory,nativeDirectory;
    private static boolean reviewDirectory(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
        switch(directoryReview++){
            case 0 -> {
                directory=(kiru.swing.modules.HubScreen)mc.gui.screen();
                capture(api,"vector-modules");
                inspector("function hubList(){return document.querySelector('.directory-results')} function hubQuery(q){var f=document.getElementById('search');f.focus({preventScroll:true});f.value=q;f.dispatchEvent(new Event('input',{bubbles:true}))} function hubKey(k){document.activeElement.dispatchEvent(new KeyboardEvent('keydown',{key:k,bubbles:true,cancelable:true}))} function hubEnd(){var s=hubList();return s.scrollTop>0&&Math.abs(s.scrollTop+s.clientHeight-s.scrollHeight)<2} hubList().scrollTop=hubList().scrollHeight");
                inspectorCheck("hubEnd()");
                inspector("hubQuery('zoom');hubKey('Enter')");
            }
            case 7 -> {
                if(zoomBindingStep++==0){
                    inspectorCheck("current.kind==='settings'&&current.module.id==='zoom'");
                    inspector("document.querySelector('[data-action=\"row:0:1\"]').click()");
                }
                if(zoomBindingStep==7){
                    inspectorCheck("current.presentation==='keybindings'&&current.query.length>0&&current.entries.some(r=>r.id==='key.kiru.zoom')&&!current.capture");
                    mc.gui.screen().onClose();
                }
                if(zoomBindingStep<13){directoryReview--;return false;}
                inspectorCheck("current.kind==='settings'&&current.module.id==='zoom'");
                mc.gui.screen().onClose();
            }
            case 13 -> {
                if(mc.gui.screen()!=directory)throw new AssertionError("Module settings lost the parent directory");
                inspectorCheck("current.query==='zoom'&&document.activeElement.dataset.action==='open:zoom'");
                directoryWidth=mc.getWindow().getWidth();directoryHeight=mc.getWindow().getHeight();
                mc.getWindow().setWindowed(1024,768);mc.resizeGui();
                inspector("hubQuery('minage')");
            }
            case 18 -> {
                inspectorCheck("current.query==='minage'&&document.querySelectorAll('.search-results .result-help').length>=2");
                inspector("document.getElementById('search').focus();hubKey('ArrowDown');var firstResult=document.activeElement.dataset.action;hubKey('End')");
                inspectorCheck("document.activeElement.dataset.action!==firstResult&&document.activeElement.matches('.tile-name')");
                inspector("hubKey('Home')");
                inspectorCheck("document.activeElement.dataset.action===firstResult");
                capture(api,"directory-search");
                inspector("hubQuery('inexistant-zz')");
            }
            case 21 -> {
                inspectorCheck("!!document.querySelector('.library-empty [data-directory-clear]')");
                inspector("document.querySelector('.library-empty button').click()");
            }
            case 23 -> {
                inspectorCheck("current.query===''&&hubEnd()");
                inspector("document.querySelector('[data-action=\"category:1\"]').click()");
            }
            case 28 -> {
                inspectorCheck("hubList().scrollTop===0");
                inspector("document.querySelector('[data-action=\"category:0\"]').click()");
            }
            case 33 -> {
                inspectorCheck("hubEnd()");
                inspector("document.querySelector('[data-module-filter=favourites]').click()");
                inspectorCheck("moduleFilter==='favourites'&&hubList().scrollTop===0");
                inspector("document.querySelector('[data-module-filter=all]').click()");
                inspectorCheck("hubEnd()");
                inspector("document.querySelector('[data-action=shortcuts]').click()");
            }
            case 39 -> {
                if(!(mc.gui.screen() instanceof kiru.swing.modules.KeybindScreen))throw new AssertionError("Shortcut route missed");
                if(!reviewBindings(api,mc)){directoryReview--;return false;}
                mc.gui.screen().onClose();
            }
            case 45 -> {
                if(mc.gui.screen()!=directory)throw new AssertionError("Shortcut route created another directory");
                inspectorCheck("hubEnd()");
                mc.getWindow().setWindowed(directoryWidth,directoryHeight);mc.resizeGui();
                UiOptions.current.webUi=false;nativeDirectory=new kiru.swing.modules.HubScreen();mc.gui.setScreen(nativeDirectory);
            }
            case 51 -> {
                var geometry=(kiru.swing.hud.HubGeometry)hubField("layout");
                var motion=(kiru.swing.ui.SmoothScroll)hubField("scroll");
                nativeDirectory.mouseScrolled(geometry.contentX()+2,geometry.listTop()+5,0,-200);
                if(motion.max()<=0||motion.target()!=motion.max())throw new AssertionError("Native module fixture needs overflow");
            }
            case 56 -> {
                var field=(net.minecraft.client.gui.components.EditBox)hubField("search");
                field.setValue("zoom");
                if(((kiru.swing.ui.SmoothScroll)hubField("scroll")).target()!=0)throw new AssertionError("Filtered native list opened below the first row");
                mc.options.guiScale().set(3);mc.resizeGui();
            }
            case 61 -> {
                ((net.minecraft.client.gui.components.EditBox)hubField("search")).setValue("");
                var motion=(kiru.swing.ui.SmoothScroll)hubField("scroll");
                if(motion.max()<=0||motion.position()!=motion.max())throw new AssertionError("Clearing native search after resize lost last row");
                var category=kiru.swing.modules.HubScreen.class.getDeclaredMethod("chooseCategory",int.class);category.setAccessible(true);
                category.invoke(nativeDirectory,1);category.invoke(nativeDirectory,0);
                if(motion.position()!=motion.max())throw new AssertionError("Native category switch lost last row");
                ((net.minecraft.client.gui.components.EditBox)hubField("search")).setValue("zoom");
                var geometry=(kiru.swing.hud.HubGeometry)hubField("layout");
                var right=new net.minecraft.client.input.MouseButtonEvent(geometry.cardX(0)+6,geometry.cardY(0)+6,
                    new net.minecraft.client.input.MouseButtonInfo(InputConstants.MOUSE_BUTTON_RIGHT,0));
                nativeDirectory.mouseClicked(right,false);
                if(!(mc.gui.screen() instanceof kiru.swing.hud.SettingsScreen))throw new AssertionError("Native module right-click missed its settings");
                mc.gui.screen().onClose();
                if(mc.gui.screen()!=nativeDirectory)throw new AssertionError("Native right-click lost the parent catalogue");
                mc.options.guiScale().set(2);mc.resizeGui();UiOptions.current.webUi=true;mc.gui.setScreen(directory);
            }
            case 67 -> {
                directoryFps=kiru.swing.hud.HudLayout.settings.fps.visible;
                inspector("hubQuery('fps')");
            }
            case 74 -> {
                inspectorCheck("document.querySelector('[data-action=\"toggle:fps\"] .tile-switch').getBoundingClientRect().width>0");
                inspector("document.querySelector('[data-action=\"toggle:fps\"]').click()");
            }
            case 80 -> {
                if(kiru.swing.hud.HudLayout.settings.fps.visible==directoryFps)throw new AssertionError("FPS icon did not switch HUD visibility");
                inspectorCheck("document.querySelector('[data-action=\"toggle:fps\"]').getAttribute('aria-checked')==='"+!directoryFps+"'");
                inspector("document.querySelector('[data-action=\"toggle:fps\"]').click()");
            }
            case 86 -> {
                if(kiru.swing.hud.HudLayout.settings.fps.visible!=directoryFps)throw new AssertionError("FPS icon did not restore HUD visibility");
                inspector("var switchBox=document.querySelector('[data-action=\"toggle:fps\"]').getBoundingClientRect()");
                double x=directory.width*Double.parseDouble(inspector("(switchBox.x+switchBox.width/2)/innerWidth"));
                double y=directory.height*Double.parseDouble(inspector("(switchBox.y+switchBox.height/2)/innerHeight"));
                kiru.swing.web.WebUi.mouse(directory,0,x,y,-1);
                kiru.swing.web.WebUi.mouse(directory,1,x,y,InputConstants.MOUSE_BUTTON_RIGHT);
                kiru.swing.web.WebUi.mouse(directory,2,x,y,InputConstants.MOUSE_BUTTON_RIGHT);
            }
            case 93 -> {
                inspectorCheck("current.kind==='settings'&&current.module.id==='fps'");
                if(kiru.swing.hud.HudLayout.settings.fps.visible!=directoryFps)throw new AssertionError("Right-click changed module state");
                mc.gui.screen().onClose();
            }
            case 99 -> {
                inspectorCheck("current.query==='fps'&&document.activeElement.dataset.action==='open:fps'");
                inspector("hubQuery('')");
                System.out.println("DIRECTORY_CONTROLS_PASSED live switch, native settings shortcut, Ultralight right-click on switch and focused search return");
                System.out.println("MODULE_DIRECTORY_RETURN_PASSED web keyboard settings, search and filter return, shortcuts parent, native resize and category bookmarks");
                return true;
            }
        }
        return false;
    }
    private static Object hubField(String name)throws Exception{
        var field=kiru.swing.modules.HubScreen.class.getDeclaredField(name);field.setAccessible(true);return field.get(nativeDirectory);
    }
    private static int bindingStep;
    private static InputConstants.Key originalBinding;
    private static boolean reviewBindings(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
        var screen=mc.gui.screen();
        var binding=java.util.Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals("key.kiru.block_overlay")).findFirst().orElseThrow();
        switch(bindingStep++){
            case 0 -> {
                originalBinding=net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(binding);
                inspector("function bindAction(id){document.querySelector('[data-action=\"'+id+'\"]').click()} function bindList(){return document.querySelector('.shortcut-list')} function bindEnd(){return bindList().scrollTop>0&&Math.abs(bindList().scrollTop+bindList().clientHeight-bindList().scrollHeight)<2} bindList().scrollTop=bindList().scrollHeight");
                inspectorCheck("bindEnd()");
                inspector("bindAction('bind:key.kiru.block_overlay')");
            }
            case 5 -> {
                inspectorCheck("!!current.capture");
                kiru.swing.web.WebUi.key(screen,new KeyEvent(InputConstants.KEY_ESCAPE,0,0),true);
                if(!originalBinding.equals(net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(binding))||mc.gui.screen()!=screen)
                    throw new AssertionError("Cancelling shortcut capture changed the binding or closed the screen");
            }
            case 10 -> inspector("bindAction('bind:key.kiru.block_overlay')");
            case 15 -> {
                kiru.swing.web.WebUi.mouse(screen,1,7,7,InputConstants.MOUSE_BUTTON_LEFT);
                kiru.swing.web.WebUi.mouse(screen,2,7,7,InputConstants.MOUSE_BUTTON_LEFT);
                if(!binding.same(mc.options.keyAttack))throw new AssertionError("Mouse capture did not share the attack binding");
            }
            case 20 -> inspector("bindAction('filter:CONFLICT')");
            case 26 -> {
                inspectorCheck("current.filter==='CONFLICT'&&current.entries.every(r=>!!r.clashes)&&current.entries.some(r=>r.id==='key.kiru.block_overlay')");
                capture(api,"shortcut-conflicts");
                inspector("bindAction('bind:key.kiru.block_overlay')");
            }
            case 31 -> {
                kiru.swing.web.WebUi.key(screen,new KeyEvent(InputConstants.KEY_DELETE,0,0),true);
                if(!binding.isUnbound())throw new AssertionError("Delete did not clear the captured binding");
            }
            case 36 -> {
                inspectorCheck("!current.entries.some(r=>r.id==='key.kiru.block_overlay')");
                inspector("bindAction('filter:UNBOUND')");
            }
            case 41 -> {
                inspectorCheck("current.entries.every(r=>r.unbound)&&current.entries.some(r=>r.id==='key.kiru.block_overlay')");
                inspector("bindAction('filter:ALL')");
            }
            case 47 -> {
                inspectorCheck("bindEnd()");
                inspector("bindAction('bind:key.kiru.block_overlay')");
            }
            case 52 -> kiru.swing.web.WebUi.key(screen,new KeyEvent(InputConstants.KEY_F8,0,0),true);
            case 57 -> {
                if(!binding.matches(new KeyEvent(InputConstants.KEY_F8,0,0)))throw new AssertionError("Shortcut keyboard assignment missed F8");
                inspector("bindAction('reset:key.kiru.block_overlay')");
            }
            case 62 -> {
                if(!binding.isDefault())throw new AssertionError("Restore did not use the action's default binding");
                binding.setKey(originalBinding);net.minecraft.client.KeyMapping.resetMapping();mc.options.save();
                UiOptions.current.webUi=false;
                mc.gui.setScreen(new kiru.swing.modules.KeybindScreen(directory,"key.kiru.block_overlay"));
            }
            case 68 -> {
                var input=screen.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance)
                    .map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow();
                if(!input.getValue().equals(Component.translatable(binding.getName()).getString()))throw new AssertionError("Native module shortcut opened the full list");
                input.setValue("");
                var tab=screen.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance)
                    .map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Sans touche")).findFirst().orElseThrow();
                var click=new net.minecraft.client.input.MouseButtonEvent(tab.getX()+3,tab.getY()+3,new net.minecraft.client.input.MouseButtonInfo(0,0));
                screen.mouseClicked(click,false);screen.mouseReleased(click);
            }
            case 74 -> {
                var tab=screen.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance)
                    .map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Sans touche")).findFirst().orElseThrow();
                if(tab.active)throw new AssertionError("Native unbound filter ignored the mouse click");
                capture(api,"shortcut-unbound-native");
                UiOptions.current.webUi=true;
                System.out.println("SHORTCUT_WORKSPACE_PASSED module deep link, native filter, mouse and keyboard capture, cancel, shared vanilla action, conflict and unbound filters, clear, reset and scroll return");
                return true;
            }
        }
        return false;
    }
    private static String inspector(String script)throws Exception{
        var field=kiru.swing.web.WebUi.class.getDeclaredField("view");field.setAccessible(true);
        return ((kiru.swing.web.UltralightView)field.get(null)).evaluate(script);
    }
    private static void inspectorCheck(String expression)throws Exception{
        if(!"true".equals(inspector(expression)))throw new AssertionError("Settings screen: "+expression);
    }
    private static Object craftField(KiruCraftingScreen table,String name)throws Exception{
        var field=KiruCraftingScreen.class.getDeclaredField(name);field.setAccessible(true);return field.get(table);
    }
    private static int craftInt(KiruCraftingScreen table,String name)throws Exception{return (int)craftField(table,name);}
    private static void checkCraftEnd(KiruCraftingScreen table)throws Exception{
        var motion=((ListScroll)craftField(table,"listScroll")).motion;
        if(motion.max()<=0||Math.abs(motion.position()-motion.max())>1||motion.target()!=motion.max())throw new AssertionError("Crafting catalogue left last row");
    }
    private static void checkWorkbenchSlots(KiruCraftingScreen table)throws Exception{
        var menu=table.getMenu();
        var supply=menu.slots.stream().filter(s->s.index>=10&&s.getItem().is(Items.LAPIS_LAZULI)).findFirst().orElseThrow();
        int starting=supply.getItem().getCount();
        clickWorkSlot(table,supply,0,0);
        clickWorkSlot(table,menu.getSlot(1),1,0);
        if(menu.getSlot(1).getItem().getCount()!=1||menu.getCarried().getCount()!=starting-1)throw new AssertionError("Native right click did not place one ingredient");
        clickWorkSlot(table,supply,0,0);
        clickWorkSlot(table,menu.getSlot(1),0,InputConstants.MOD_SHIFT);
        if(menu.getSlot(1).hasItem()||!menu.getCarried().isEmpty())throw new AssertionError("Shift-click did not return ingredient to inventory");
    }
    private static void clickWorkSlot(KiruCraftingScreen table,net.minecraft.world.inventory.Slot slot,int button,int modifiers)throws Exception{
        int x=craftInt(table,"panelX")+craftInt(table,"panelWidth")-186+slot.x+8;
        int y=craftInt(table,"panelY")+48+slot.y+8;
        var event=new net.minecraft.client.input.MouseButtonEvent(x,y,new net.minecraft.client.input.MouseButtonInfo(button,modifiers));
        table.mouseClicked(event,false);table.mouseReleased(event);
    }
    private static void workbenchSearch(KiruCraftingScreen table,String query){
        table.keyPressed(new KeyEvent(InputConstants.KEY_F,0,InputConstants.MOD_CONTROL));
        for(int cp:query.codePoints().toArray())table.charTyped(new net.minecraft.client.input.CharacterEvent(cp));
    }
    private static InventoryRecipes recipeBrowser(Screen screen)throws Exception{
        if(screen instanceof InventoryRecipes.Host host&&host.companionRecipeBrowser()!=null)return host.companionRecipeBrowser();
        throw new AssertionError("No inventory recipe sidebar");
    }
    private static void recipeSearch(Screen screen,String query)throws Exception{
        screen.keyPressed(new KeyEvent(InputConstants.KEY_F,0,InputConstants.MOD_CONTROL));
        for(int cp:query.codePoints().toArray())screen.charTyped(new net.minecraft.client.input.CharacterEvent(cp));
        if(!recipeBrowser(screen).search.getValue().equals(query))throw new AssertionError("Inventory did not route search input");
    }
    private static void checkRecipeEnd(InventoryRecipes browser)throws Exception{
        var field=InventoryRecipes.class.getDeclaredField("scroll");field.setAccessible(true);
        var motion=((ListScroll)field.get(browser)).motion;
        if(motion.max()<=0||Math.abs(motion.position()-motion.max())>1||motion.target()!=motion.max())throw new AssertionError("Recipe list left its last row");
    }
    private static final class RecipeViewportPreview extends Screen {
        private final InventoryRecipes browser=new InventoryRecipes(10,10,102,115);
        RecipeViewportPreview(){super(Component.literal("Recettes"));}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){browser.draw(g,mx,my,dt);}
    }
    private static final class LorePreview extends Screen {
        LorePreview(){super(Component.literal("Equipment"));}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
            g.fill(0,0,width,height,0xFF080E18);TooltipPainter.item(pickaxe);g.setTooltipForNextFrame(font,pickaxe,width/3,height/3);
        }
    }
    private static final class ServerPreview extends Screen {
        private final ServerMenuView view;
        private ChestMenu fixture;
        private int clicked=-1;
        private int shopReview,shopActivations;
        private AuctionBrowser cachedAuction;
        private int listingReview;
        private int ruleReview;
        private boolean reviewRuleGrid(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
            switch(ruleReview++){
                case 0 -> {
                    checkRuleSlots(10);verifyEntry(10);clicked=-1;
                    view.search.setValue("");clickRuleFilter(0);
                    var minerals=List.of(Items.LAPIS_LAZULI,Items.REDSTONE,Items.COAL,Items.RAW_COPPER,Items.RAW_GOLD,
                        Items.RAW_IRON,Items.NETHERITE_SCRAP,Items.QUARTZ,Items.GLOWSTONE_DUST,Items.FLINT);
                    String[] names={"Lapis-lazuli","Redstone","Charbon","Cuivre brut","Or brut","Fer brut",
                        "Fragment de Netherite","Quartz","Poudre lumineuse","Silex"};
                    for(int i=15;i<44;i++){
                        int mineral=(i-15)%minerals.size(),tier=(i-15)/minerals.size();
                        String name=names[mineral]+switch(tier){case 1->" poli";case 2->" ancien";default->"";};
                        fixture.getSlot(i).set(item(minerals.get(mineral),name,0xe8e5ff,
                            i%3==0?"Vente désactivée":"Vente activée","Prix : "+(15+i*9)+" $"));
                    }
                    fixture.getSlot(44).set(item(Items.QUARTZ,"Quartz des profondeurs",0xd3cfff,"Vente activée","Prix : 975 $"));
                    reviewWidth=mc.getWindow().getWidth();reviewHeight=mc.getWindow().getHeight();
                    mc.options.guiScale().set(2);mc.resizeGui();
                }
                case 5 -> {
                    if(MenuRules.fit(width,height,MenuRules.Kind.AUTOSELL).columns()<3)throw new AssertionError("Wide Autosell still uses two columns");
                    capture(api,"autosell-rule-grid");
                    mc.getWindow().setWindowed(1024,768);mc.options.guiScale().set(3);mc.resizeGui();
                }
                case 10 -> ruleKey(InputConstants.KEY_END);
                case 15 -> {
                    requireRuleEnd();capture(api,"autosell-rule-grid-compact");
                    ruleKey(InputConstants.KEY_SPACE);itemKey("productKey",InputConstants.KEY_SPACE);
                    if(saleField(view,"inspectedSlot")!=fixture.getSlot(44)||clicked!=-1)throw new AssertionError("Opening the rule changed its sale state");
                    view.releaseKey(InputConstants.KEY_SPACE);
                }
                case 17 -> {
                    capture(api,"autosell-rule-sheet");
                    var slot=fixture.getSlot(44);var snapshot=slot.getItem();var previous=mc.player.containerMenu;
                    try{
                        mc.player.containerMenu=fixture;slot.set(new ItemStack(Items.STONE));
                        itemKey("productKey",InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(clicked!=-1)throw new AssertionError("Changed rule received a stale sheet action");
                        slot.set(snapshot);itemKey("productKey",InputConstants.KEY_RETURN);
                        if(clicked!=44)throw new AssertionError("Rule sheet sent the wrong slot");
                        clicked=-1;itemKey("productKey",InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(clicked!=-1)throw new AssertionError("Held Enter repeated the sheet action");
                    }finally{mc.player.containerMenu=previous;slot.set(snapshot);}
                    itemKey("productKey",InputConstants.KEY_ESCAPE);
                }
                case 19 -> {
                    requireRuleEnd();
                    var l=MenuRules.fit(width,height,MenuRules.Kind.AUTOSELL);
                    clickAt(l.bodyX()+(l.columns()-1)*(l.cardWidth()+8)+12,l.bodyY()+(l.rows()-1)*(l.cardHeight()+7)+l.cardHeight()/2);
                    if(saleField(view,"inspectedSlot")!=fixture.getSlot(44)||clicked!=-1)throw new AssertionError("Rule icon missed its sheet");
                    itemKey("productKey",InputConstants.KEY_ESCAPE);
                }
                case 22 -> {
                    requireRuleEnd();
                    clickRuleFilter(1);
                }
                case 25 -> clickRuleFilter(0);
                case 28 -> {requireRuleEnd();view.search.setValue("Introuvable");}
                case 30 -> {checkRuleSlots();view.search.setValue("");}
                case 35 -> {
                    requireRuleEnd();var previous=mc.player.containerMenu;
                    var slot=fixture.getSlot(44);var original=slot.getItem();
                    try{
                        mc.player.containerMenu=fixture;
                        slot.set(new ItemStack(Items.STONE));ruleKey(InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(clicked!=-1)throw new AssertionError("Changed rule received a stale action");
                        slot.set(original);ruleKey(InputConstants.KEY_RETURN);
                        if(clicked!=44)throw new AssertionError("Filter or search lost the focused sale rule");
                        clicked=-1;ruleKey(InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(clicked!=-1)throw new AssertionError("Holding Enter repeated a sale rule action");
                    }finally{mc.player.containerMenu=previous;slot.set(original);}
                    fixture.getSlot(15).set(ItemStack.EMPTY);ServerMenus.slotContents(fixture.containerId);
                }
                case 40 -> {
                    requireRuleEnd();view.search.setValue("Quartz des profondeurs");view.search.setFocused(true);
                }
                case 45 -> {
                    ruleKey(InputConstants.KEY_DOWN);
                    if(view.search.isFocused())throw new AssertionError("Down did not leave the query for its results");
                    var previous=mc.player.containerMenu;
                    try{mc.player.containerMenu=fixture;ruleKey(InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);}
                    finally{mc.player.containerMenu=previous;}
                    if(clicked!=44)throw new AssertionError("Search result activated another rule");
                    mc.getWindow().setWindowed(reviewWidth,reviewHeight);
                    System.out.println("AUTOSELL_GRID_PASSED responsive density, keyboard and icon inspection, stale sheet and held Enter, filter and query bookmarks, live deletion at last row and original server slot");
                    return true;
                }
            }
            return false;
        }
        private void requireRuleEnd()throws Exception{
            var motion=catalogueScroll().motion;
            if(motion.max()<=0||motion.position()!=motion.max()||motion.target()!=motion.max())
                throw new AssertionError("Autosell lost the last row: "+motion.position()+" / "+motion.max());
        }
        private void ruleKey(int key)throws Exception{
            var method=ServerMenuView.class.getDeclaredMethod("autosellKey",int.class);method.setAccessible(true);
            if(!(boolean)method.invoke(view,key))throw new AssertionError("Autosell ignored key "+key);
        }
        private int workshopReview,reviewWidth,reviewHeight;
        private boolean reviewUpgrades(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
            switch(workshopReview++){
                case 0 -> {
                    capture(api,"upgrades");reviewWidth=mc.getWindow().getWidth();reviewHeight=mc.getWindow().getHeight();
                    mc.getWindow().setWindowed(1024,768);mc.options.guiScale().set(3);mc.resizeGui();
                }
                case 5 -> workshopKey(InputConstants.KEY_END);
                case 10 -> {
                    if(catalogueScroll().motion.max()<=0||catalogueScroll().motion.position()!=catalogueScroll().motion.max())throw new AssertionError("Workshop last row outside viewport");
                    var previous=mc.player.containerMenu;mc.player.containerMenu=fixture;
                    try{workshopKey(InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);}finally{mc.player.containerMenu=previous;}
                    if(clicked!=-1)throw new AssertionError("Maximum rank activated a server slot");
                    view.search.setValue("gemmes vitesse");
                }
                case 15 -> {view.search.setFocused(true);workshopKey(InputConstants.KEY_DOWN);}
                case 20 -> {
                    capture(api,"upgrades-filtered-compact");
                    var previous=mc.player.containerMenu;mc.player.containerMenu=fixture;
                    var main=fixture.getSlot(19);var original=main.getItem();var action=fixture.getSlot(23);var price=action.getItem();
                    try{
                        main.set(new ItemStack(Items.STONE));
                        workshopKey(InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(clicked!=-1)throw new AssertionError("Upgrade changed while its action stayed the same");
                        main.set(original);action.set(new ItemStack(Items.EMERALD));
                        workshopKey(InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(clicked!=-1)throw new AssertionError("Changed cost still actionable");
                        action.set(price);workshopKey(InputConstants.KEY_RETURN);
                        if(clicked!=23)throw new AssertionError("Upgrade did not use original server slot");
                        clicked=-1;workshopKey(InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(clicked!=-1)throw new AssertionError("Holding Enter repeated upgrade");
                    }finally{main.set(original);action.set(price);mc.player.containerMenu=previous;}
                    view.search.setValue("Introuvable");
                }
                case 25 -> view.search.setValue("");
                case 30 -> {
                    var focus=ServerMenuView.class.getDeclaredField("focusedUpgrade");focus.setAccessible(true);
                    if(focus.getInt(view)!=28||catalogueScroll().motion.position()!=catalogueScroll().motion.max())throw new AssertionError("Workshop search lost selection or list depth");
                    var previous=mc.player.containerMenu;mc.player.containerMenu=fixture;
                    try{clickEntry(26);}finally{mc.player.containerMenu=previous;}
                    if(clicked!=26)throw new AssertionError("Reapply utility lost its original slot");
                    mc.getWindow().setWindowed(reviewWidth,reviewHeight);mc.options.guiScale().set(2);mc.resizeGui();
                    System.out.println("UPGRADE_WORKSHOP_PASSED live costs, compact search return, max rank, changed icon and price, held key, server upgrade and utility slots");
                    return true;
                }
            }
            return false;
        }
        private void workshopKey(int key)throws Exception{
            var method=ServerMenuView.class.getDeclaredMethod("workshopKey",int.class);method.setAccessible(true);
            if(!(boolean)method.invoke(view,key))throw new AssertionError("Workshop ignored "+key);
        }
        private boolean reviewListing(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
            switch(listingReview++){
                case 0 -> {capture(api,"auction-listings");listingKey(InputConstants.KEY_END);}
                case 5 -> {
                    checkSelectedSlot(1020);
                    var l=MenuRules.fit(width,height,MenuRules.Kind.AUCTIONS);
                    clickAt(l.bodyX()+l.cardWidth()-13,l.bodyY()+l.rows()*(l.cardHeight()+7)-8-l.cardHeight()/2);
                }
                case 10 -> {
                    if(!ItemStack.matches((ItemStack)sheetValue("stack"),pickaxe)||!(boolean)sheetValue("expanded"))throw new AssertionError("Pickaxe inspection lost its original text");
                    mc.options.guiScale().set(3);mc.resizeGui();
                }
                case 15 -> {
                    capture(api,"auction-sheet-compact");
                    clickAt((width+Math.min(428,width-16))/2-55,(height-Math.min(264,height-16))/2+22);
                }
                case 20 -> {
                    checkSelectedSlot(1020);
                    var motion=catalogueScroll().motion;
                    if(motion.max()<=0||motion.position()!=motion.max())throw new AssertionError("Leaving resized sheet lost the last listing");
                    mc.options.guiScale().set(2);mc.resizeGui();
                    listingKey(InputConstants.KEY_UP);listingKey(InputConstants.KEY_UP);
                }
                case 25 -> {checkSelectedSlot(1018);listingKey(InputConstants.KEY_SPACE);}
                case 30 -> {
                    if((boolean)sheetValue("expanded"))throw new AssertionError("Structured price and seller shown twice");
                    capture(api,"auction-sheet");
                    clickAt((width-Math.min(428,width-16))/2+54,(height+177)/2-20);
                }
                case 33 -> {
                    if(!(boolean)sheetValue("expanded"))throw new AssertionError("Original server description is inaccessible");
                    clickAt((width+Math.min(428,width-16))/2-55,(height-Math.min(264,height-16))/2+22);
                    view.search.setValue("Silex");
                }
                case 35 -> {checkSelectedSlot(1011);view.search.setValue("");}
                case 40 -> {
                    checkSelectedSlot(1018);
                    if(clicked!=-1)throw new AssertionError("Inspecting listings activated server slot "+clicked);
                    listingKey(InputConstants.KEY_SPACE);
                }
                case 45 -> {
                    var slot=fixture.getSlot(18);var original=slot.getItem();
                    slot.set(new ItemStack(Items.STONE));
                    try{useListingButton(mc);}finally{slot.set(original);}
                    if(clicked!=-1)throw new AssertionError("Changed listing dispatched a server action");
                }
                case 50 -> listingKey(InputConstants.KEY_SPACE);
                case 55 -> {
                    useListingButton(mc);
                    if(clicked!=18)throw new AssertionError("Explicit open failed to use original server slot 18, got "+clicked);
                    listingKey(InputConstants.KEY_HOME);
                    System.out.println("AUCTION_SHEET_PASSED row magnifier, keyboard inspection, GUI scale, list return, changed listing rejected and original server action retained");
                    return true;
                }
            }
            return false;
        }
        private Object sheetValue(String name)throws Exception{
            var field=ServerMenuView.class.getDeclaredField("inspectedListing");field.setAccessible(true);
            Object sheet=field.get(view);
            if(sheet==null)throw new AssertionError("Listing sheet missing");
            var value=sheet.getClass().getDeclaredField(name);value.setAccessible(true);return value.get(sheet);
        }
        private void useListingButton(net.minecraft.client.Minecraft mc)throws Exception{
            var previous=mc.player.containerMenu;
            try{
                mc.player.containerMenu=fixture;
                clickAt((width+Math.min(428,width-16))/2-78,(height+177)/2-20);
            }finally{mc.player.containerMenu=previous;}
        }
        private void listingKey(int key)throws Exception{
            var method=ServerMenuView.class.getDeclaredMethod("auctionKey",int.class);method.setAccessible(true);
            if(!(boolean)method.invoke(view,key))throw new AssertionError("Auction keyboard input ignored");
        }
        private void loadAuctionPage(net.minecraft.client.Minecraft mc)throws Exception{
            var previous=mc.player.containerMenu;
            try{
                mc.player.containerMenu=fixture;
                String title="Hôtel des ventes (1 / 1)";
                cachedAuction=AuctionBrowser.attach(fixture,title,MenuRules.Kind.AUCTIONS,(slot,index,button,type)->clicked=index);
                cachedAuction.tick(title);
                if(cachedAuction.entries("").size()!=12)throw new AssertionError("Fixture auction page did not load");
                var browser=ServerMenuView.class.getDeclaredField("auctionBrowser");
                browser.setAccessible(true);browser.set(view,cachedAuction);
            }finally{mc.player.containerMenu=previous;}
        }
        private Object prestigeReader()throws Exception{
            var f=ServerMenuView.class.getDeclaredField("prestigeSheet");f.setAccessible(true);return f.get(view);
        }
        private void prestigeBottom()throws Exception{
            var reader=prestigeReader();
            var wheel=reader.getClass().getDeclaredMethod("wheel",double.class);wheel.setAccessible(true);wheel.invoke(reader,-100.0);
        }
        private int prestigeStep;
        private void prestigeKey(int key)throws Exception{
            var input=ServerMenuView.class.getDeclaredMethod("prestigeKey",int.class);input.setAccessible(true);
            if(!(boolean)input.invoke(view,key))throw new AssertionError("Prestige ignored key "+key);
        }
        private void checkSection(String name)throws Exception{
            if(!name.equals(saleField(prestigeReader(),"measuredSection").toString()))throw new AssertionError("Wrong prestige section, expected "+name);
        }
        private String prestigeText()throws Exception{
            var displayed=new StringBuilder();
            for(var row:(List<?>)saleField(prestigeReader(),"rows")){
                var line=(net.minecraft.util.FormattedCharSequence)saleField(row,"text");
                line.accept((index,style,codePoint)->{displayed.appendCodePoint(codePoint);return true;});
                displayed.append(' ');
            }
            return displayed.toString();
        }
        private boolean reviewPrestigeSections(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
            switch(prestigeStep++){
                case 0 -> {checkPrestigeBottom();capture(api,"prestige-effects");prestigeKey(InputConstants.KEY_TAB);}
                case 3 -> {
                    checkSection("PRICE");
                    if(!prestigeText().contains("10 000 000")||prestigeText().contains("astrallyth"))throw new AssertionError("Price view mixes other requirements into the price");
                    prestigeKey(InputConstants.KEY_TAB);
                }
                case 6 -> {
                    checkSection("REQUIREMENTS");
                    if(!prestigeText().contains("astrallyth")||prestigeText().contains("autosell"))throw new AssertionError("Conditions view omitted a requirement or included effects");
                    capture(api,"prestige-conditions-tab");
                    var l=MenuRules.fit(width,height,MenuRules.Kind.PRESTIGE);
                    int left=l.bodyX();
                    for(String name:List.of("Tout","Prix","Conditions"))left+=mc.font.width(kiru.swing.ui.RpgSurfaces.clientComponent(Component.literal(name)))+19;
                    clicked=-1;clickAt(left+5,l.y()+70);
                    if(clicked!=-1)throw new AssertionError("Reading effects activated prestige");
                }
                case 9 -> {
                    checkSection("EFFECTS");capture(api,"prestige-effects-tab");
                    if(!prestigeText().contains("autosell")||prestigeText().contains("10 000 000"))throw new AssertionError("Effects view changed server details");
                    prestigeKey(InputConstants.KEY_RIGHT);
                }
                case 12 -> {
                    checkSection("ALL");
                    if(saleField(view,"prestigeSlot")!=fixture.getSlot(10))throw new AssertionError("Rank navigation changed server slot");
                    prestigeKey(InputConstants.KEY_TAB);
                }
                case 15 -> {
                    checkSection("PRICE");
                    if(!prestigeText().contains("20 M")||prestigeText().contains("niveaux"))throw new AssertionError("Inline server price was not isolated correctly");
                    view.search.setValue("no rank matches");
                }
                case 18 -> {
                    if(saleField(view,"prestigeSlot")!=null)throw new AssertionError("Empty search retained old rank");
                    view.search.setFocused(true);prestigeKey(InputConstants.KEY_ESCAPE);view.search.setFocused(false);
                }
                case 21 -> {
                    if(saleField(view,"prestigeSlot")!=fixture.getSlot(10))throw new AssertionError("Lost rank after empty search");
                    prestigeKey(InputConstants.KEY_LEFT);
                }
                case 24 -> {
                    checkSection("EFFECTS");prestigeKey(InputConstants.KEY_TAB);
                }
                case 27 -> {
                    checkSection("ALL");checkPrestigeBottom();
                    mc.options.guiScale().set(2);mc.resizeGui();
                }
                case 30 -> {mc.options.guiScale().set(3);mc.resizeGui();}
                case 33 -> {
                    checkPrestigeBottom();
                    var before=mc.player.containerMenu;
                    try{
                        mc.player.containerMenu=fixture;
                        view.search.setFocused(true);clicked=-1;
                        prestigeKey(InputConstants.KEY_RETURN);prestigeKey(InputConstants.KEY_RETURN);
                        if(clicked!=-1)throw new AssertionError("Leaving search activated the rank");
                        view.releaseKey(InputConstants.KEY_RETURN);prestigeKey(InputConstants.KEY_RETURN);
                        if(clicked!=9)throw new AssertionError("Rank action lost its original slot");
                        clicked=-1;prestigeKey(InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(clicked!=-1)throw new AssertionError("Held Enter repeated the prestige action");
                    }finally{mc.player.containerMenu=before;}
                    System.out.println("PRESTIGE_SECTIONS_PASSED section click and keyboard, original rank after search, per-rank section and reading depth after resize, guarded server action");
                    return true;
                }
            }
            return false;
        }
        private void checkPrestigeBottom()throws Exception{
            var reader=prestigeReader();
            var f=reader.getClass().getDeclaredField("scroll");f.setAccessible(true);
            var scroll=(kiru.swing.ui.SmoothScroll)f.get(reader);
            if(scroll.max()<30||Math.abs(scroll.position()-scroll.max())>1)throw new AssertionError("Cannot reach last line of prestige conditions");
        }
        private void fillOreIndex(){
            var ores=List.of(Items.COAL_ORE,Items.COPPER_ORE,Items.IRON_ORE,Items.REDSTONE_ORE,Items.LAPIS_ORE,Items.GOLD_ORE,Items.DIAMOND_ORE,
                Items.EMERALD_ORE,Items.DEEPSLATE_COAL_ORE,Items.DEEPSLATE_COPPER_ORE,Items.DEEPSLATE_IRON_ORE,Items.DEEPSLATE_REDSTONE_ORE,
                Items.DEEPSLATE_LAPIS_ORE,Items.DEEPSLATE_GOLD_ORE,Items.DEEPSLATE_DIAMOND_ORE,Items.DEEPSLATE_EMERALD_ORE);
            String[] names={"Charbon","Cuivre","Fer","Redstone","Lapis-lazuli","Or","Diamant","Émeraude"};
            for(int i=15;i<=44;i++){
                int n=(i-15)%ores.size();
                var stack=item(ores.get(n),names[n%8]+(n>=8?" des abîmes":" brut"),0xcac8ff,"Monde : Overworld",
                    "Rareté : "+(n%8>=5?"Rare":"Commun"));
                fixture.getSlot(i).set(stack);
            }
        }
        private int oreStep,oreWidth,oreHeight,oreScale;
        private void checkOreTitles()throws Exception{
            var layout=MenuRules.fit(width,height,MenuRules.Kind.ORES,true);
            int available=layout.cardWidth()-12;
            float scale=layout.cardHeight()>=36?.88f:.8f;
            for(String name:List.of("Émeraude brut","Charbon des abîmes","Lapis-lazuli des abîmes"))
                checkCardTitle(name,available,scale,false);
            checkCardTitle("Cristal ancien de la galerie des profondeurs boréales",available,scale,true);
        }
        @SuppressWarnings("unchecked")
        private void checkCardTitle(String name,int available,float scale,boolean clipped)throws Exception{
            var method=ServerMenuView.class.getDeclaredMethod("cardTitle",Component.class,int.class,float.class);
            method.setAccessible(true);
            var lines=(List<net.minecraft.network.chat.FormattedText>)method.invoke(view,Component.literal(name),available,scale);
            var text=lines.stream().map(net.minecraft.network.chat.FormattedText::getString)
                .collect(java.util.stream.Collectors.joining()).replace(" ","");
            if(lines.isEmpty()||lines.size()>2||lines.stream().anyMatch(line->minecraft.font.width(line)*scale>available))
                throw new AssertionError("Item name escaped the card: "+name);
            if(clipped?lines.size()!=2||!text.endsWith("…"):!text.equals(name.replace(" ","")))
                throw new AssertionError("Incorrect item name wrapping: "+text);
        }
        private void itemKey(String handler,int key)throws Exception{
            var input=ServerMenuView.class.getDeclaredMethod(handler,int.class);input.setAccessible(true);
            if(!(boolean)input.invoke(view,key))throw new AssertionError(handler+" ignored key "+key);
        }
        private void requireOreEnd()throws Exception{
            checkSelectedSlot(44);
            var motion=catalogueScroll().motion;
            if(motion.max()<=0||motion.position()!=motion.max()||motion.target()!=motion.max())throw new AssertionError("Ore guide lost the final row");
        }
        private boolean reviewOreSheet(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
            switch(oreStep++){
                case 0 -> {
                    oreWidth=mc.getWindow().getWidth();oreHeight=mc.getWindow().getHeight();oreScale=mc.options.guiScale().get();
                    view.search.setFocused(false);itemKey("oreKey",InputConstants.KEY_END);
                }
                case 5 -> {requireOreEnd();checkOreTitles();view.search.setValue("rare amethyste");}
                case 10 -> {checkSelectedSlot(11);view.search.setValue("rien ici");}
                case 15 -> {
                    checkSelectedSlot(-1);
                    mc.getWindow().setWindowed(1024,768);mc.options.guiScale().set(3);mc.resizeGui();
                    view.search.setFocused(true);itemKey("oreKey",InputConstants.KEY_ESCAPE);view.search.setFocused(false);
                }
                case 20 -> {
                    requireOreEnd();checkOreTitles();capture(api,"ore-index-bookmark");
                    int old=clicked;
                    itemKey("oreKey",InputConstants.KEY_SPACE);itemKey("productKey",InputConstants.KEY_SPACE);
                    view.releaseKey(InputConstants.KEY_SPACE);
                    if(saleField(view,"inspectedSlot")!=fixture.getSlot(44)||clicked!=old)throw new AssertionError("Reading an ore dispatched an action or repeated Space");
                }
                case 25 -> {
                    capture(api,"ore-sheet-compact");itemKey("productKey",InputConstants.KEY_END);
                }
                case 30 -> {
                    if((int)saleField(view,"detailScroll")<=0)throw new AssertionError("Could not read the final server description line");
                    var slot=fixture.getSlot(44);var snapshot=slot.getItem();var previous=mc.player.containerMenu;
                    try{
                        mc.player.containerMenu=fixture;clicked=-1;slot.set(new ItemStack(Items.STONE));
                        itemKey("productKey",InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(clicked!=-1)throw new AssertionError("Replaced ore forwarded the old action");
                        slot.set(snapshot);itemKey("productKey",InputConstants.KEY_RETURN);
                        if(clicked!=44)throw new AssertionError("Wrong original slot from ore sheet");
                        clicked=-1;itemKey("productKey",InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(clicked!=-1)throw new AssertionError("Held Enter sent the action twice");
                    }finally{mc.player.containerMenu=previous;slot.set(snapshot);}
                    itemKey("productKey",InputConstants.KEY_ESCAPE);
                }
                case 35 -> {
                    requireOreEnd();
                    var l=MenuRules.fit(width,height,MenuRules.Kind.ORES,true);
                    int index=35%l.columns(),col=l.bodyX()+index*(l.cardWidth()+8),row=l.bodyY()+(l.rows()-1)*(l.cardHeight()+7);
                    clickAt(col+12,row+l.cardHeight()/2);
                    if(saleField(view,"inspectedSlot")!=fixture.getSlot(44))throw new AssertionError("Ore icon missed its read-only sheet");
                    mc.getWindow().setWindowed(oreWidth,oreHeight);mc.options.guiScale().set(oreScale);mc.resizeGui();
                    itemKey("productKey",InputConstants.KEY_ESCAPE);fixture.getSlot(16).set(ItemStack.EMPTY);
                }
                case 40 -> {
                    requireOreEnd();
                    System.out.println("ORE_SHEET_PASSED multiword rarity search, restored selection and last row after resize, keyboard and icon inspection, complete server text, stale action and original slot");
                    return true;
                }
            }
            return false;
        }
        private void checkSelectedSlot(int expected)throws Exception{
            var selected=ServerMenuView.class.getDeclaredField("selected");selected.setAccessible(true);
            if(selected.getInt(view)!=expected)throw new AssertionError("Inspector retained the wrong server slot");
        }
        private void checkPersonalShortcut(net.minecraft.client.Minecraft mc)throws Exception{
            var previous=mc.player.containerMenu;
            try{
                mc.player.containerMenu=fixture;
                var layout=MenuRules.fit(width,height,MenuRules.Kind.AUCTIONS);
                clickAt(layout.bodyX()+4,layout.y()+layout.height()-19);
                if(clicked!=46)throw new AssertionError("Personal listings shortcut did not activate original slot 46");
            }finally{mc.player.containerMenu=previous;AuctionBrowser.close();}
        }
        private int navReview,navWidth,navHeight,navScale;
        private boolean navMotion,navSmooth;
        private ItemStack navBack;
        private void navKey(int key,boolean alt)throws Exception{
            var input=ServerMenuView.class.getDeclaredMethod("navigationKey",int.class,boolean.class,boolean.class);
            input.setAccessible(true);
            if(!(boolean)input.invoke(view,key,false,alt))throw new AssertionError("Unhandled navigation key "+key);
            view.releaseKey(key);
        }
        private Object navigator()throws Exception{
            var field=ServerMenuView.class.getDeclaredField("navigator");field.setAccessible(true);
            return field.get(view);
        }
        private void requireNavSlot(int expected)throws Exception{
            var navigator=navigator();
            var selected=navigator.getClass().getDeclaredMethod("selected");selected.setAccessible(true);
            var route=selected.invoke(navigator);
            if(route==null&&expected==-1)return;
            if(route==null||expected<0)throw new AssertionError("Unexpected navigation result for slot "+expected);
            var slot=route.getClass().getDeclaredMethod("slot");slot.setAccessible(true);
            if(slot.invoke(route)!=fixture.getSlot(expected))throw new AssertionError("Wrong navigation slot for "+expected);
        }
        private void requireNavEnd()throws Exception{
            var navigator=navigator();
            var field=navigator.getClass().getDeclaredField("scroll");field.setAccessible(true);
            var scroll=(kiru.swing.ui.SmoothScroll)field.get(navigator);
            if(scroll.max()<=0||Math.abs(scroll.position()-scroll.max())>1||scroll.target()!=scroll.max())
                throw new AssertionError("Navigation did not preserve the final row");
        }
        private boolean reviewNavigation(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
            // A catch-up tick may precede the first layout pass.
            if(navReview==0&&view.searchBox().getY()==0)return false;
            switch(navReview++){
                case 0 -> {
                    capture(api,"server-navigation");
                    var box=view.searchBox();
                    if(box==view.search||!view.search.getValue().equals("Lingot"))throw new AssertionError("Navigation overwrote listing search");
                    clickAt(box.getX()-22+(box.getWidth()+29)*3/8,box.getY()+30);
                    requireNavSlot(46);
                    navKey(InputConstants.KEY_RIGHT,true);
                    requireNavSlot(48);
                    navKey(InputConstants.KEY_TAB,false);navKey(InputConstants.KEY_TAB,false);requireNavSlot(53);
                    box.setValue("suivante page");
                }
                case 5 -> {
                    requireNavSlot(50);
                    navKey(InputConstants.KEY_ESCAPE,false);requireNavSlot(53);
                    navWidth=mc.getWindow().getWidth();navHeight=mc.getWindow().getHeight();navScale=mc.options.guiScale().get();
                    mc.getWindow().setWindowed(1024,768);mc.options.guiScale().set(3);mc.resizeGui();
                    view.searchBox().setValue("menu RETOUR");
                }
                case 12 -> {
                    requireNavSlot(53);
                    capture(api,"server-navigation-compact");
                    navBack=fixture.getSlot(53).getItem();fixture.getSlot(53).set(ItemStack.EMPTY);
                    ServerMenus.slotContents(fixture.containerId);
                }
                case 16 -> {
                    requireNavSlot(-1);
                    if(!view.searchBox().getValue().equals("menu RETOUR"))throw new AssertionError("Server refresh cleared navigation query");
                    fixture.getSlot(53).set(navBack);ServerMenus.slotContents(fixture.containerId);
                }
                case 20 -> {
                    requireNavSlot(53);
                    navKey(InputConstants.KEY_ESCAPE,false);
                    navKey(InputConstants.KEY_RIGHT,true);navKey(InputConstants.KEY_RIGHT,true);
                    navMotion=UiOptions.current.animations;navSmooth=UiOptions.current.smoothScrolling;
                    UiOptions.current.animations=true;UiOptions.current.smoothScrolling=true;
                    var nav=navigator();var wheel=nav.getClass().getDeclaredMethod("wheel",double.class);wheel.setAccessible(true);
                    wheel.invoke(nav,-100d);
                }
                case 32 -> {
                    requireNavEnd();capture(api,"server-navigation-last-row");
                    view.searchBox().setValue("originale");
                }
                case 37 -> {
                    navKey(InputConstants.KEY_ESCAPE,false);requireNavEnd();
                    ServerMenus.slotContents(fixture.containerId);
                }
                case 42 -> {
                    requireNavEnd();view.searchBox().setValue("menu RETOUR");
                }
                case 47 -> {
                    requireNavSlot(53);
                    UiOptions.current.animations=navMotion;UiOptions.current.smoothScrolling=navSmooth;
                    var previous=mc.player.containerMenu;
                    try{mc.player.containerMenu=fixture;navKey(InputConstants.KEY_RETURN,false);}
                    finally{mc.player.containerMenu=previous;}
                    if(clicked!=53||view.searchBox()!=view.search||!view.search.isFocused()||!view.search.getValue().equals("Lingot")
                            ||view.search.getCursorPosition()!=4||!view.search.getHighlighted().equals("ing"))
                        throw new AssertionError("Navigation lost server action, catalogue query, caret, selection or focus");
                    view.search.setValue("");view.search.setFocused(false);
                    mc.getWindow().setWindowed(navWidth,navHeight);mc.options.guiScale().set(navScale);mc.resizeGui();
                    System.out.println("SERVER_NAVIGATION_PASSED mouse tabs, keyboard categories, multi-word filter, final scroll row after search and refresh, compact resize, live route removal and return, original slot, catalogue search focus and caret");
                    return true;
                }
            }
            return false;
        }
        private void clickAt(double x,double y)throws Exception{
            var hits=ServerMenuView.class.getDeclaredField("hits");hits.setAccessible(true);
            for(var hit:((List<?>)hits.get(view)).reversed()){
                var contains=hit.getClass().getDeclaredMethod("contains",double.class,double.class);contains.setAccessible(true);
                if(!(boolean)contains.invoke(hit,x,y))continue;
                var action=hit.getClass().getDeclaredMethod("action");action.setAccessible(true);
                ((Runnable)action.invoke(hit)).run();return;
            }
            throw new AssertionError("Missing hit target at "+x+", "+y);
        }
        private void clickRuleFilter(int index)throws Exception{
            var l=MenuRules.fit(width,height,MenuRules.Kind.AUTOSELL);
            if(l.rail()>0)clickAt(l.x()+20,l.y()+83+index*25);
            else clickAt(l.bodyX()+(index+.5)*l.bodyWidth()/4,l.y()+100);
        }
        private void checkRuleSlots(int... expected)throws Exception{
            var hits=ServerMenuView.class.getDeclaredField("hits");hits.setAccessible(true);
            var visible=new java.util.TreeSet<Integer>();
            for(var hit:(List<?>)hits.get(view)){
                var slot=hit.getClass().getDeclaredMethod("slot");slot.setAccessible(true);
                if(slot.invoke(hit) instanceof Slot entry)visible.add(entry.index);
            }
            if(!visible.equals(java.util.Arrays.stream(expected).boxed().collect(java.util.stream.Collectors.toSet())))
                throw new AssertionError("Unexpected active autosell rows "+visible+" for "+java.util.Arrays.toString(expected));
        }
        private kiru.swing.ui.ListScroll catalogueScroll()throws Exception{
            var field=ServerMenuView.class.getDeclaredField("listScroll");field.setAccessible(true);
            return (kiru.swing.ui.ListScroll)field.get(view);
        }
        private void scrollCatalogueToEnd()throws Exception{
            var scroll=catalogueScroll();
            var page=ServerMenuView.class.getDeclaredField("page");page.setAccessible(true);
            page.setInt(view,scroll.wheel(-100));
            if(scroll.motion.max()<=0)throw new AssertionError("Catalogue fixture needs overflow");
        }
        private void checkShopEnd()throws Exception{
            var scroll=catalogueScroll().motion;
            if(scroll.position()!=scroll.max()||scroll.target()!=scroll.max())throw new AssertionError("Catalogue snapped back after refresh");
            if(fixture.getSlot(44).getItem().getCount()!=7)throw new AssertionError("Missing updated last product");
            System.out.println("CATALOGUE_END_STABLE "+scroll.position());
        }
        private void selectLastProduct()throws Exception{
            clickEntry(44);
            requireShopSlot(44);
        }
        private void shopKey(int key)throws Exception{
            var input=ServerMenuView.class.getDeclaredMethod("shopKey",int.class);input.setAccessible(true);
            if(!(boolean)input.invoke(view,key))throw new AssertionError("Shop ignored key "+key);
        }
        private void requireShopSlot(int expected)throws Exception{
            var selection=ServerMenuView.class.getDeclaredField("shopSlot");selection.setAccessible(true);
            if(selection.getInt(view)!=expected)throw new AssertionError("Expected shop slot "+expected+", got "+selection.getInt(view));
        }
        private void verifyShopOpen(net.minecraft.client.Minecraft mc,int index)throws Exception{
            var previous=mc.player.containerMenu;
            var slot=fixture.getSlot(index);
            var expected=slot.getItem();
            try{
                mc.player.containerMenu=fixture;
                slot.set(new ItemStack(Items.STONE));
                shopKey(com.mojang.blaze3d.platform.InputConstants.KEY_RETURN);
                view.releaseKey(InputConstants.KEY_RETURN);
                if(clicked!=-1)throw new AssertionError("Enter used a replaced shop listing");
                slot.set(expected);
                shopKey(com.mojang.blaze3d.platform.InputConstants.KEY_RETURN);
                view.releaseKey(InputConstants.KEY_RETURN);
                if(clicked!=index)throw new AssertionError("Enter missed the selected listing");
            }finally{slot.set(expected);mc.player.containerMenu=previous;}
        }
        private boolean reviewShopProduct(CompanionApi api,net.minecraft.client.Minecraft mc)throws Exception{
            var read=ServerMenuView.class.getDeclaredMethod("productKey",int.class);read.setAccessible(true);
            var reading=ServerMenuView.class.getDeclaredField("readingProduct");reading.setAccessible(true);
            switch(shopReview++){
                case 0 -> {
                    checkShopEnd();requireShopSlot(44);
                    var l=MenuRules.fit(width,height,MenuRules.Kind.SHOP);
                    clickAt(l.x()+l.rail()+35,l.y()+l.height()-62);
                    if(!reading.getBoolean(view))throw new AssertionError("Selected product has no readable detail target");
                    reviewWidth=mc.getWindow().getWidth();reviewHeight=mc.getWindow().getHeight();
                    mc.getWindow().setWindowed(1024,768);mc.resizeGui();
                }
                case 5 -> {
                    var action=ServerMenuView.class.getDeclaredMethod("productAction");action.setAccessible(true);
                    if(!"Acheter · 640 jetons".equals(action.invoke(view)))throw new AssertionError("Shop price taken from the product name");
                    capture(api,"shop-product-compact");
                    read.invoke(view,InputConstants.KEY_END);
                }
                case 9 -> {
                    var scroll=ServerMenuView.class.getDeclaredField("detailScroll");scroll.setAccessible(true);
                    if(scroll.getInt(view)<=0||scroll.getInt(view)==Integer.MAX_VALUE)throw new AssertionError("Long server text could not be scrolled to its last line");
                    var prev=mc.player.containerMenu;var slot=fixture.getSlot(44);var original=slot.getItem();
                    try{
                        mc.player.containerMenu=fixture;
                        int before=shopActivations;
                        slot.set(original.copyWithCount(1));
                        read.invoke(view,InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(shopActivations!=before)throw new AssertionError("Previous quantity activated from product sheet");
                        slot.set(original);
                        read.invoke(view,InputConstants.KEY_RETURN);read.invoke(view,InputConstants.KEY_RETURN);view.releaseKey(InputConstants.KEY_RETURN);
                        if(clicked!=44||shopActivations!=before+1)throw new AssertionError("Product action missed or repeated the original server slot");
                    }finally{slot.set(original);mc.player.containerMenu=prev;}
                    read.invoke(view,InputConstants.KEY_ESCAPE);
                }
                case 14 -> {
                    checkShopEnd();requireShopSlot(44);
                    shopKey(InputConstants.KEY_SPACE);view.releaseKey(InputConstants.KEY_SPACE);
                    if(!reading.getBoolean(view))throw new AssertionError("Keyboard inspection missed the last product");
                    mc.getWindow().setWindowed(reviewWidth,reviewHeight);mc.resizeGui();
                }
                case 19 -> {
                    clickAt((width+Math.min(375,width-16))/2-45,(height-Math.min(228,height-16))/2+18);
                    if(reading.getBoolean(view))throw new AssertionError("Shop back button left the sheet open");
                }
                case 23 -> {
                    System.out.println("SHOP_PRODUCT_SHEET_PASSED full server text, quantity change, held purchase key, original server slot and last row after resize");
                    return true;
                }
            }
            return false;
        }
        private void verifyEntry(int slotIndex)throws Exception{
            clickEntry(slotIndex);
            if(clicked!=slotIndex)throw new AssertionError("Wrong server slot: "+clicked);
        }
        private void clickEntry(int slotIndex)throws Exception{
            var hits=ServerMenuView.class.getDeclaredField("hits");hits.setAccessible(true);
            for(Object hit:(List<?>)hits.get(view)){
                var slot=hit.getClass().getDeclaredMethod("slot");slot.setAccessible(true);
                if(slot.invoke(hit)!=fixture.getSlot(slotIndex))continue;
                var action=hit.getClass().getDeclaredMethod("action");action.setAccessible(true);
                ((Runnable)action.invoke(hit)).run();
                return;
            }
            throw new AssertionError("Missing hit target for slot "+slotIndex);
        }
        ServerPreview(MenuRules.Kind kind)throws Exception{
            super(Component.literal(kind.title));
            var menu=ChestMenu.sixRows(43,net.minecraft.client.Minecraft.getInstance().player.getInventory());
            var items=List.of(pickaxe,item(Items.NETHERITE_INGOT,"Lingot · LÉGENDAIRE",0xFFD065,"Prix : 499 000","Vendeur : Minerite"),item(Items.DIAMOND,"Cristal · PRIMORDIAL",0x9BCBFF,"Prix : 1 250 000"),item(Items.AMETHYST_SHARD,"Fragment · MYTHIQUE",0xD092FF,"Prix : 75 000"));
            for(int i=9;i<21;i++)menu.slots.get(i).set(items.get(i%items.size()).copy());
            if(kind==MenuRules.Kind.SHOP){
                for(int i=0;i<54;i++)menu.slots.get(i).set(ItemStack.EMPTY);
                var products=List.of(item(Items.DIAMOND,"Diamant",0xffffff,"Prix : 1 250 $"),item(Items.EMERALD,"Émeraude",0xffffff,"Prix : 850 $"),item(Items.GOLD_INGOT,"Lingot d’or",0xffffff,"Prix : 320 $"),item(Items.IRON_INGOT,"Fer",0xffffff,"Prix : 120 $"),new ItemStack(Items.DIAMOND_PICKAXE),new ItemStack(Items.STONE));
                for(int i=0;i<36;i++){
                    var stack=products.get(i%products.size()).copy();stack.setCount(1+i/products.size());
                    menu.slots.get(9+i).set(stack);
                }
                menu.getSlot(44).set(item(Items.AMETHYST_BLOCK,"Prisme d’améthyste de la galerie des cristaux anciens",0xd9c4ff,
                    "Prix de vente : 640 jetons","", "Une pierre taillée dans les galeries profondes.",
                    "Sa surface reflète les veines de cristal voisines.","", "Collection : Cristaux anciens","Origine : Galerie inférieure",
                    "Rareté : Épique","Usage : Décoration","Échangeable","Stock renouvelé chaque semaine."));
            }
            if(kind==MenuRules.Kind.AUCTIONS){
                var listings=List.of(item(Items.NETHERITE_INGOT,"Lingot · LÉGENDAIRE",0xFFD065,"» Prix : 499 000 $","» Vendeur : Nacre","» Expire dans : 1j 18h"),
                    item(Items.DIAMOND,"Cristal · PRIMORDIAL",0x9BCBFF,"» Prix : 1 250 000 $","» Vendeur : Oriel","» Expire dans : 4h 10m"),
                    item(Items.AMETHYST_SHARD,"Fragment · MYTHIQUE",0xD092FF,"» Prix : 75 000 $","» Vendeur : Silex"),pickaxe);
                for(int i=0;i<12;i++){
                    var stack=listings.get(i%4).copy();
                    if(!stack.isDamageableItem())stack.setCount(1+i/4);
                    menu.getSlot(9+i).set(stack);
                }
                menu.slots.get(46).set(item(Items.CHEST,"Mes objets",0xdbd6ff));
                menu.slots.get(48).set(item(Items.ARROW,"Page précédente",0xdbd6ff));
                menu.slots.get(50).set(item(Items.ARROW,"Page suivante",0xdbd6ff));
                menu.slots.get(53).set(item(Items.BARRIER,"Retour",0xdbd6ff));
            }
            if(kind==MenuRules.Kind.UPGRADES){
                for(int i=0;i<54;i++)menu.slots.get(i).set(ItemStack.EMPTY);
                String[] names={"Distance de minage","Vitesse de minage","Vitesse de déplacement"};
                for(int i=0;i<3;i++){
                    int slot=10+i*9;
                    menu.slots.get(slot).set(item(Items.NETHERITE_PICKAXE,names[i],0xCFDBE6,"Niveau actuel : "+(i==0?3:i==1?6:10)+"/10"));
                    menu.slots.get(slot+4).set(i==1?item(Items.EMERALD,"Améliorer",0x83CCAC,"Coût : 1 250 gemmes","Condition : Prestige II"):
                        item(Items.EMERALD,"Améliorer",0x83CCAC,i==2?"Maximum atteint":"Coût : 25 niveaux"));
                }
                menu.getSlot(26).set(item(Items.NETHER_STAR,"Réappliquer les statistiques",0xe6cc87));
            }
            if(kind==MenuRules.Kind.AUTOSELL||kind==MenuRules.Kind.ORES||kind==MenuRules.Kind.PRESTIGE||kind==MenuRules.Kind.MY_AUCTIONS){
                for(int i=0;i<54;i++)menu.slots.get(i).set(ItemStack.EMPTY);
                var ores=List.of(Items.DIAMOND,Items.EMERALD,Items.AMETHYST_SHARD,Items.GOLD_INGOT,Items.COPPER_INGOT,Items.IRON_INGOT);
                String[] names={"Diamant","Émeraude","Améthyste","Lingot d’or","Cuivre","Fer"};
                if(kind==MenuRules.Kind.ORES){
                    String[] worlds={"Overworld","Nether","End","Heavens"};
                    var icons=List.of(Items.GRASS_BLOCK,Items.NETHERRACK,Items.END_STONE,Items.QUARTZ_BLOCK);
                    for(int i=0;i<4;i++)menu.getSlot(i*2+1).set(item(icons.get(i),worlds[i],0xdad7ff));
                }
                int count=kind==MenuRules.Kind.PRESTIGE?3:ores.size();
                for(int i=0;i<count;i++){
                    var stack=switch(kind){
                        case PRESTIGE -> i==0?item(Items.TRIPWIRE_HOOK,"Prestige 1",0xffcf83,
                            "Ton prestige : 0/10","Prix","✗ 10 000 000 $","✓ 100 niveaux (416)","Conditions",
                            "✗ Atteindre la pioche Primordiale","✗ Posséder 32 lingots d’astrallyth (0)","✗ Posséder 1 lingot primordial (0)",
                            "Changements","Retour à la pioche commune, son avancée est perdue.","Accès à de nouveaux enchants.",
                            "×1.5 stats sur les tâches de minage","×1.3 vente autosell","Il te manque encore quelque chose."):item(List.of(Items.COPPER_INGOT,Items.GOLD_INGOT,Items.NETHER_STAR).get(i),"Prestige "+(i+1),0xffda8b,"Coût : "+(10+i*10)+" M","Expérience : "+(100+i*50)+" niveaux");
                        case AUTOSELL -> item(ores.get(i),names[i],0xe8e5ff,i==5?"Bonus actif":i%3==0?"Vente désactivée":"Vente activée",
                            "Prix : "+List.of("1 250","850","640","320","150","120").get(i)+" $",i==5?"Cliquez pour configurer":i%3==0?"Cliquez pour activer":"Cliquez pour désactiver");
                        case ORES -> item(ores.get(i),names[i],0xcac8ff,"Monde : Overworld","Rareté : "+(i%2==0?"Rare":"Commun"));
                        default -> item(ores.get(i),names[i],0xe5e2ff,"Prix : "+(i+1)+" 250 $","Vendeur : Vector","Expire dans : "+(1+i)+"h 20m");
                    };
                    if(kind==MenuRules.Kind.MY_AUCTIONS)stack.setCount((i+1)*4);
                    menu.getSlot(9+i).set(stack);
                }
                menu.getSlot(53).set(item(Items.BARRIER,"Retour",0xe4ddff));
            }
            if(kind==MenuRules.Kind.BALTOP){
                for(int i=0;i<54;i++)menu.getSlot(i).set(ItemStack.EMPTY);
                String[] names={"Aurore","Silex","LesCristauxBleus","Éclat","Argile","Merlin","Lazuli","Onyx"};
                for(int i=0;i<35;i++){
                    String name=i==8?net.minecraft.client.Minecraft.getInstance().player.getGameProfile().name():names[i%8]+(i<8?"":"_"+(i/8));
                    String amount=String.format(java.util.Locale.FRANCE,"%,d",9185000-i*243700)+" $";
                    menu.getSlot(9+i).set(item(Items.PLAYER_HEAD,"#"+(i+1)+" · "+name,0xd1d9ff,"Joueur : "+name,"Solde : "+amount,"Consulter la fiche du joueur"));
                }
                menu.getSlot(53).set(item(Items.ARROW,"Retour",0xffffff));
            }
            if(kind.transaction()){
                for(int i=0;i<54;i++)menu.getSlot(i).set(ItemStack.EMPTY);
                if(kind==MenuRules.Kind.QUANTITY){
                    menu.getSlot(31).set(item(Items.AMETHYST_SHARD,"Éclats de la galerie",0xe0d5ff,"Quantité : 64","Prix unitaire : 25 jetons","Cristaux récoltés dans les galeries inférieures.","Collection : Cristaux anciens","Origine : Améthyste","Rareté : Épique","Échangeable","Usage : Fabrication","Renouvelé chaque semaine").copyWithCount(64));
                    int[] slots={28,29,33,34};String[] amounts={"-64","-1","+1","+64"};
                    for(int i=0;i<4;i++)menu.getSlot(slots[i]).set(item(i<2?Items.CONCRETE.red():Items.CONCRETE.lime(),amounts[i],0xffffff));
                    menu.getSlot(35).set(item(Items.STAINED_GLASS_PANE.lime(),"Acheter",0xbbffbb,"Total : 1 540 jetons"));
                    menu.getSlot(45).set(item(Items.ARROW,"Retour",0xffffff));
                }else{
                    menu.getSlot(13).set(item(Items.DYED_SHULKER_BOX.yellow(),"Boîte de stockage renforcée",0xffde83,"Prix de vente : 24 500 $","Capacité : 27 emplacements"));
                    menu.getSlot(11).set(item(Items.STAINED_GLASS_PANE.lime(),"Confirmer",0xffffff));
                    menu.getSlot(15).set(item(Items.STAINED_GLASS_PANE.red(),"Annuler",0xffffff));
                }
            }
            fixture=menu;view=new ServerMenuView(menu,Component.literal(kind.title),(slot,index,button,type)->{clicked=index;if(kind==MenuRules.Kind.SHOP||kind.transaction())shopActivations++;},()->{});
            var field=ServerMenuView.class.getDeclaredField("kind");field.setAccessible(true);field.set(view,kind);
            view.search.visible=true;view.search.active=true;
            if(kind==MenuRules.Kind.SHOP){var selection=ServerMenuView.class.getDeclaredField("selected");selection.setAccessible(true);selection.set(view,12);}
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){view.render(g,-100,-100,dt,width,height);}
    }
    private RpgMenuSmoke(){}
}
