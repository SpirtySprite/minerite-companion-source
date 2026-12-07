package fr.minerite.uilab;

import fr.minerite.companion.api.CompanionApi;
import java.nio.file.Path;
import java.util.List;
import kiru.swing.menus.*;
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
    private static int ticks,age;
    private static ItemStack pickaxe;
    private static kiru.swing.hud.PanelLayout.Bounds compactBounds;
    private static String sessionDom(String script)throws Exception{
        var field=kiru.swing.web.WebHud.class.getDeclaredField("view");
        field.setAccessible(true);
        var view=(kiru.swing.web.UltralightView)field.get(null);
        if(view==null)throw new AssertionError("Web HUD unavailable");
        return view.evaluate(script);
    }
    private static kiru.swing.hud.PanelLayout.Bounds sessionBounds(){
        var box=kiru.swing.hud.HudLayout.bounds.get(kiru.swing.hud.HudLayout.Widget.SESSION);
        if(box==null)throw new AssertionError("Session panel was not drawn");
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
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(done||mc.gui.overlay()!=null)return;
            try{
                if(!started){if(!(mc.gui.screen() instanceof TitleScreen))return;started=true;TestWorld.open(api);}
                ticks++;TestWorld.tick(api);if(ticks>1200)throw new AssertionError("RPG smoke timeout");if(mc.level==null||mc.player==null)return;
                age++;
                if(age==10){
                    mc.options.pauseOnLostFocus=false;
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
                if(age==70){mc.options.guiScale().set(2);mc.resizeGui();mc.gui.setScreen(new ServerPreview(MenuRules.Kind.SHOP));}
                if(age==80)capture(api,"shop");
                if(age==85)mc.gui.setScreen(new ServerPreview(MenuRules.Kind.AUCTIONS));
                if(age==95)capture(api,"auctions");
                if(age==100){
                    System.out.println("RPG_MENU_SMOKE_PASSED inventory, equipment lore, shulker, enderchest, shop and auction presentation; native slot coordinates retained");
                    if(!Boolean.getBoolean("companion.uilab.disposable")){done=true;mc.stop();return;}
                    UiOptions.current.webUi=true;
                    UiOptions.current.webHud=true;
                    UiOptions.current.hudResize=false;
                    var panel=kiru.swing.hud.HudLayout.settings.session;
                    panel.visible=true;panel.scale=.76;
                    kiru.swing.stats.MiningStats.book.active=new kiru.swing.stats.SessionBook.Session();
                    mc.gui.setScreen(null);
                }
                if(age==124){
                    compactBounds=sessionBounds();
                    if(!"true".equals(sessionDom("!!document.querySelector('#SESSION .session-idle')&&!document.querySelector('#SESSION .session-earned')")))
                        throw new AssertionError("Idle web session still renders earnings or drops");
                    String geometry=sessionDom("(function(){var row=document.querySelector('#SESSION .session-idle'),label=row.children[0].getBoundingClientRect(),time=row.children[1].getBoundingClientRect();return Math.abs(label.top-time.top)<2&&time.left-label.right>=2?'ok':JSON.stringify([getComputedStyle(row).display,label.top,time.top,label.right,time.left]);})()");
                    if(!"ok".equals(geometry))throw new AssertionError("Compact session label and clock overlap or wrap "+geometry);
                    System.out.println("IDLE_WEB_BOUNDS "+compactBounds+" gui="+mc.getWindow().getGuiScaledWidth()+"x"+mc.getWindow().getGuiScaledHeight());
                    capture(api,"hud-idle-web");
                    UiOptions.current.webHud=false;
                }
                if(age==137){
                    var box=sessionBounds();
                    if(box.height()>32||Math.abs(box.width()-compactBounds.width())>2)throw new AssertionError("Compact native session bounds "+box);
                    System.out.println("IDLE_NATIVE_BOUNDS "+box);
                    capture(api,"hud-idle-native");
                    var session=kiru.swing.stats.MiningStats.book.active;
                    session.payoutCount=1;session.earnings=new java.math.BigDecimal("120.25");
                    session.drops.put("diamond",new kiru.swing.stats.SessionBook.Drop("minecraft:diamond","","Diamant"));
                    session.drops.get("diamond").count=32;
                }
                if(age==151){
                    if(sessionBounds().height()<=compactBounds.height()*2)throw new AssertionError("Native session did not expand");
                    capture(api,"hud-active-native");
                    UiOptions.current.webHud=true;
                }
                if(age==166){
                    if(!"true".equals(sessionDom("!!document.querySelector('#SESSION .row')&&!document.querySelector('#SESSION .session-idle')")))
                        throw new AssertionError("New drops did not expand the web session");
                    capture(api,"hud-active-web");
                    var menu=ChestMenu.sixRows(884,mc.player.getInventory());
                    for(int i=1;i<=24;i++)menu.slots.get(i+8).set(new ItemStack(Items.CHEST,i));
                    mc.player.containerMenu=menu;
                    mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.ContainerScreen(menu,mc.player.getInventory(),Component.literal("Calendrier de Noël")));
                    var event=kiru.swing.modules.NoelCalendar.settings();event.enabled=true;
                    event.calendars.put(kiru.swing.modules.NoelCalendar.calendarKey(),new java.util.LinkedHashMap<>(java.util.Map.of(1,"sapin",19,"bonhomme-de-neige")));
                    kiru.swing.modules.NoelCalendar.command("noel");
                    kiru.swing.modules.NoelCalendar.opened(884,"Calendrier de Noël",true);
                }
                if(age==178){
                    capture(api,"noel-calendar");
                    System.out.println("RPG_HUD_REDESIGN_PASSED compact web/native idle, native/web drop expansion, and 24-day calendar fixture");
                    done=true;mc.stop();
                }
            }catch(Throwable failure){failure.printStackTrace();System.out.println("RPG_MENU_SMOKE_FAILED");done=true;mc.stop();}
        });
    }
    private static final class LorePreview extends Screen {
        LorePreview(){super(Component.literal("Equipment"));}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
            g.fill(0,0,width,height,0xFF080E18);TooltipPainter.item(pickaxe);g.setTooltipForNextFrame(font,pickaxe,width/3,height/3);
        }
    }
    private static final class ServerPreview extends Screen {
        private final ServerMenuView view;
        ServerPreview(MenuRules.Kind kind)throws Exception{
            super(Component.literal(kind.title));
            var menu=ChestMenu.sixRows(43,net.minecraft.client.Minecraft.getInstance().player.getInventory());
            var items=List.of(pickaxe,item(Items.NETHERITE_INGOT,"Lingot · LÉGENDAIRE",0xFFD065,"Prix : 499 000","Vendeur : Minerite"),item(Items.DIAMOND,"Cristal · PRIMORDIAL",0x9BCBFF,"Prix : 1 250 000"),item(Items.AMETHYST_SHARD,"Fragment · MYTHIQUE",0xD092FF,"Prix : 75 000"));
            for(int i=9;i<21;i++)menu.slots.get(i).set(items.get(i%items.size()).copy());
            view=new ServerMenuView(menu,Component.literal(kind.title),(slot,index,button,type)->{},()->{});
            var field=ServerMenuView.class.getDeclaredField("kind");field.setAccessible(true);field.set(view,kind);
            view.search.visible=true;view.search.active=true;
            if(kind==MenuRules.Kind.SHOP){var selection=ServerMenuView.class.getDeclaredField("selected");selection.setAccessible(true);selection.set(view,12);}
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){view.render(g,-100,-100,dt,width,height);}
    }
    private RpgMenuSmoke(){}
}
