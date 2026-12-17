package kiru.swing.stats;

import com.google.gson.GsonBuilder;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.ItemTags;

public final class MiningStats {
    public static SessionBook book = new SessionBook();
    private static final com.google.gson.Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final java.util.concurrent.ExecutorService WRITER = Executors.newSingleThreadExecutor(runnable -> {
        var thread = new Thread(runnable, "Kiru session saves"); thread.setDaemon(true); return thread;
    });
    private static final Path FILE = FabricLoader.getInstance().getGameDir().resolve("kiru/mining-sessions.json");
    private static KeyMapping open;
    private static final InventoryDeltaTracker deltas=new InventoryDeltaTracker();
    private static String connection = "";
    private static String account = "";
    private static long lastTick;
    private static long lastMining;
    private static long joined;
    private static long lastSave;
    private static BigDecimal previousPayout;
    private static String previousMessage = "";
    public static volatile String saveError = "";

    public static void initialize() {
        open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector.mining_stats", com.mojang.blaze3d.platform.InputConstants.KEY_F8,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("vector", "mining"))));
        try {
            if (Files.exists(FILE)) {
                var loaded = GSON.fromJson(Files.readString(FILE), SessionBook.class);
                if (loaded != null) { loaded.sanitize();book = loaded; book.removeNonDrops(); }
                book.finish(System.currentTimeMillis(), "Recovered after restart");
            }
        } catch (Exception failure) {
            saveError = "Could not read session history; original file preserved.";
            try { Files.copy(FILE, FILE.resolveSibling("mining-sessions-unreadable-" + System.currentTimeMillis() + ".json")); }
            catch (Exception ignored) { }
        }
    }

    private static final java.util.LinkedHashMap<Long,Long> attempts=new java.util.LinkedHashMap<>();
    private static final java.util.LinkedHashSet<Long> confirmed=new java.util.LinkedHashSet<>();
    private static Object blockLevel;
    public static void attempt(net.minecraft.core.BlockPos pos){var mc=Minecraft.getInstance();if(mc.level!=null&&!mc.level.getBlockState(pos).isAir()){if(blockLevel!=mc.level){blockLevel=mc.level;attempts.clear();confirmed.clear();}attempts.put(pos.asLong(),System.nanoTime());while(attempts.size()>128)attempts.remove(attempts.keySet().iterator().next());}}
    public static void blockUpdate(net.minecraft.client.multiplayer.ClientLevel level,net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState replacement){
        var mc=Minecraft.getInstance();if(level!=mc.level||mc.player==null)return;
        if(blockLevel!=level){blockLevel=level;attempts.clear();confirmed.clear();}
        long key=pos.asLong();if(!replacement.isAir()){confirmed.remove(key);return;}
        if(book.active==null||book.active.paused||!kiru.swing.hud.HudLayout.gameplay(mc.gui.screen())||lastMining==0||System.nanoTime()-lastMining>3_000_000_000L||mc.player.blockPosition().distSqr(pos)>32*32)return;
        Long attempt=attempts.remove(key);boolean predicted=attempt!=null&&System.nanoTime()-attempt<3_000_000_000L;
        if((!level.getBlockState(pos).isAir()||predicted)&&confirmed.add(key)){book.active.observedBlocks++;kiru.swing.addons.AddonManager.blockMined(pos);while(confirmed.size()>8192)confirmed.remove(confirmed.iterator().next());}
    }

    public static void mining() {
        var mc = Minecraft.getInstance();
        if (mc.player == null || !kiru.swing.hud.HudLayout.gameplay(mc.gui.screen())) { return; }
        var held = mc.player.getMainHandItem();
        var model = held.get(DataComponents.ITEM_MODEL);
        if (!held.is(ItemTags.PICKAXES) && (model == null || !model.getPath().contains("pickaxe"))) { return; }
        lastMining = System.nanoTime();
        if (book.active == null) { start(); }
        if(!deltas.ready()&&!book.active.paused&&lastMining-joined>1_500_000_000L&&mc.player.containerMenu==mc.player.inventoryMenu&&mc.player.containerMenu.getCarried().isEmpty())deltas.baseline(snapshot(false).counts());
    }

    public static void start() {
        deltas.reset();
        attempts.clear();confirmed.clear();
        book.start(server(), System.currentTimeMillis());
        previousPayout = null;
        previousMessage = "";
        save();
    }

    public static void reset() {
        book.finish(System.currentTimeMillis(), "Saved manually");
        lastMining = 0;
        start();
        deltas.reset();attempts.clear();confirmed.clear();
    }

    public static void pause() {
        if (book.active == null) { start(); }
        else { book.active.paused = !book.active.paused; }
        deltas.reset();
        previousPayout = null;
        lastMining = 0;
        save();
    }

    public static void togglePayoutMode() {
        if (book.active == null) { start(); }
        book.active.cumulativePayouts = !book.active.cumulativePayouts;
        previousPayout = null;
        previousMessage = "";
        save();
    }

    public static boolean isOpenKey(net.minecraft.client.input.KeyEvent event) { return open != null && open.matches(event); }

    public static void tick() {
        var mc = Minecraft.getInstance();
        long now = System.nanoTime();
        if(!kiru.swing.modules.RemoteModules.allowed("session")){deltas.reset();lastTick=now;lastMining=0;return;}
        if (mc.player == null || mc.level == null) {
            if (!connection.isEmpty()) { book.finish(System.currentTimeMillis(), "Disconnected"); save(); }
            connection = ""; account = ""; deltas.reset(); lastTick = now; lastMining = 0; return;
        }
        String current = server();
        String player = mc.player.getUUID().toString();
        if (!current.equals(connection) || !player.equals(account)) {
            book.finish(System.currentTimeMillis(), "Server changed");
            connection = current; account = player; joined = now; deltas.reset(); lastMining = 0;
            previousPayout = null; previousMessage = ""; lastTick = now; save();
        }
        while (open != null && open.consumeClick()) {
            if (mc.gui.screen() == null) { mc.gui.setScreen(new StatsScreen()); }
        }
        if (book.active != null && !book.active.paused && lastTick != 0) {
            book.active.elapsedMillis += Math.min(2000, Math.max(0, (now - lastTick) / 1_000_000));
        }
        lastTick = now;
        boolean collect=book.active!=null&&!book.active.paused&&kiru.swing.hud.HudLayout.gameplay(mc.gui.screen())&&mc.player.containerMenu==mc.player.inventoryMenu&&mc.player.containerMenu.getCarried().isEmpty()
                &&now-joined>1_500_000_000L&&lastMining>0&&now-lastMining<3_000_000_000L;
        if(!collect){deltas.reset();periodicSave(now);return;}
        var sample=snapshot(true);var counts=sample.counts();var details=sample.details();
        var gains=deltas.sample(counts,true);
        if(book.active!=null){
            gains.forEach((key, amount) -> {
                var drop = book.active.drops.computeIfAbsent(key, ignored -> details.get(key));
                drop.titleJson = details.get(key).titleJson;
                DropRates.record(book.active,drop,amount,kiru.swing.modules.RarityOutlines.glyphNames());
                drop.count += amount;
                kiru.swing.hud.SessionHud.gained(book.active,drop,amount);
                drop.lastSeen = System.currentTimeMillis();
            });
        }
        periodicSave(now);
    }
    private record InventorySnapshot(Map<String,Long> counts,Map<String,SessionBook.Drop> details){}
    private static InventorySnapshot snapshot(boolean titles){
        var mc=Minecraft.getInstance();var counts=new HashMap<String,Long>();var details=new HashMap<String,SessionBook.Drop>();
        for (int slot = 0; slot < mc.player.getInventory().getContainerSize(); slot++) {
            var stack = mc.player.getInventory().getItem(slot);
            if (stack.isEmpty()) { continue; }
            String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            var modelId = stack.get(DataComponents.ITEM_MODEL);
            String model = modelId == null ? "" : modelId.toString();
            if (MiningDropRules.excluded(item,model) || stack.is(ItemTags.PICKAXES)
                    || kiru.swing.modules.PickaxeLibrary.pickaxe(stack)) { continue; }
            String name = stack.getHoverName().getString();
            String key = item + "|" + model + "|" + name;
            counts.merge(key, (long) stack.getCount(), Long::sum);
            if(titles){
                var detail = new SessionBook.Drop(item, model, name);
                detail.titleJson = kiru.swing.hud.DropTitleRenderer.encode(stack.getHoverName());
                if (book.active != null) { var existingDrop = book.active.drops.get(key); if (existingDrop != null) { existingDrop.titleJson = detail.titleJson; } }
                details.putIfAbsent(key, detail);
            }
        }
        return new InventorySnapshot(counts,details);
    }
    private static void periodicSave(long now){if(now-lastSave>15_000_000_000L){save();lastSave=now;}}

    public static void payout(String message) {
        if(!kiru.swing.modules.RemoteModules.allowed("session"))return;
        if (book.active == null || book.active.paused || lastMining == 0 || System.nanoTime() - lastMining > 5_000_000_000L) { return; }
        PayoutParser.parse(message).ifPresent(amount -> {
            BigDecimal gain = amount;
            if (book.active.cumulativePayouts) {
                if (message.equals(previousMessage)) { return; }
                gain = previousPayout == null ? BigDecimal.ZERO : amount.compareTo(previousPayout) >= 0 ? amount.subtract(previousPayout) : amount;
            }
            previousPayout = amount;
            previousMessage = message;
            if (gain.signum() > 0) {
                book.active.earnings = book.active.earnings.add(gain);
                book.active.payoutCount++;
            }
        });
    }

    public static void save() {
        if (WRITER.isShutdown()) { return; }
        String json = GSON.toJson(book);
        WRITER.submit(() -> {
            try {
                Files.createDirectories(FILE.getParent());
                Path temp = FILE.resolveSibling("mining-sessions.tmp");
                Files.writeString(temp, json, StandardCharsets.UTF_8);
                try { Files.move(temp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
                catch (java.nio.file.AtomicMoveNotSupportedException failure) { Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING); }
                saveError = "";
            } catch (Exception failure) { saveError = "Session save failed: " + failure.getClass().getSimpleName(); }
        });
    }

    public static void shutdown() {
        if (WRITER.isShutdown()) { return; }
        book.finish(System.currentTimeMillis(), "Game closed");
        save();
        WRITER.shutdown();
        try { WRITER.awaitTermination(3, java.util.concurrent.TimeUnit.SECONDS); }
        catch (InterruptedException failure) { Thread.currentThread().interrupt(); }
    }

    public static ItemStack icon(SessionBook.Drop drop) {
        try {
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(drop.item));
            var stack = new ItemStack(item);
            if (!drop.model.isEmpty()) { stack.set(DataComponents.ITEM_MODEL, Identifier.parse(drop.model)); }
            return stack;
        } catch (Exception failure) { return ItemStack.EMPTY; }
    }

    private static String server() {
        var data = Minecraft.getInstance().getCurrentServer();
        return data == null ? "Singleplayer" : data.ip;
    }
}
