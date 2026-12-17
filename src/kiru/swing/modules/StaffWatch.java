package kiru.swing.modules;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import kiru.swing.hud.HudLayout;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.GameType;

/** Ticked on the client thread. The HUD only reads the last observation and cached heads. */
public final class StaffWatch {
    private static final StaffPresence presence=new StaffPresence(ModuleSettings.data.extraStaff);
    private static PlayerInfo[] online=new PlayerInfo[presence.names().size()];
    private static final class Face {
        PlayerSkin skin;
        Supplier<PlayerSkinRenderCache.RenderInfo> lookup;
    }
    private static Face[] faces=new Face[online.length];
    private static ClientPacketListener active;
    private static ServerData checked;
    private static boolean target;
    private static long nextScan, readyAt;
    private static boolean suggestions;
    private static int interval;
    private static SettingsWriter writer;
    private static final Gson JSON=new Gson();

    private StaffWatch() {}
    public static boolean active() { return active!=null; }
    public static List<String> names() { return presence.names(); }
    public static StaffPresence.Addition add(String name) {
        var old=presence.names();
        var result=presence.add(name);
        if (result==StaffPresence.Addition.ADDED) saveRoster(old);
        return result;
    }
    public static boolean remove(String name) {
        var old=presence.names();
        if (!presence.remove(name)) return false;
        saveRoster(old);
        return true;
    }
    private static void saveRoster(List<String> previous) {
        online=new PlayerInfo[presence.names().size()];
        var retained=new Face[online.length];
        for (int i=0;i<previous.size();i++) {
            int index=presence.index(previous.get(i));
            if (index>=0) retained[index]=faces[i];
        }
        faces=retained;
        nextScan=Long.MIN_VALUE;
        ModuleSettings.data.extraStaff=List.copyOf(presence.extras());
        ModuleSettings.save();
        saveChanges();
    }
    public static StaffPresence.Observation get(int i) { return presence.get(i); }
    private static long millis() { return System.nanoTime()/1_000_000L; }
    private static boolean enabled() { return HudLayout.settings.staff.visible && RemoteModules.allowed("staff"); }

    public static void tick() {
        var mc=Minecraft.getInstance();
        var server=mc.getCurrentServer();
        if (checked!=server) {
            checked=server;
            target=server!=null && StaffPresence.minerite(server.ip);
        }
        var listener=target && enabled() && mc.player!=null && mc.level!=null ? mc.getConnection() : null;
        if (listener!=active) {
            disconnect();
            if (listener==null) return;
            load();
            active=listener;
            presence.reset();
            nextScan=Long.MIN_VALUE;
            readyAt=millis()+2000;
        }
        if (active==null) return;
        long now=millis();
        if (now<nextScan) return;
        nextScan=now+500;
        var settings=HudLayout.settings;
        if (suggestions!=settings.staffSuggestions || interval!=settings.staffInterval) {
            suggestions=settings.staffSuggestions;
            interval=settings.staffInterval;
            presence.stopSuggestions();
        }
        Arrays.fill(online,null);
        for (var player:active.getOnlinePlayers()) {
            int index=presence.index(player.getProfile().name());
            if (index>=0) online[index]=player;
        }
        long wall=System.currentTimeMillis();
        for (int i=0;i<online.length;i++) {
            var player=online[i];
            presence.roster(i,player!=null,player!=null && player.getGameMode()==GameType.SPECTATOR,wall);
            if (player!=null) {
                if (faces[i]==null) faces[i]=new Face();
                faces[i].skin=player.getSkin();
            }
        }
        var request=presence.poll(now,interval,suggestions && now>=readyAt && !(mc.gui.screen() instanceof ChatScreen)
                && active.getConnection().isConnected());
        if (request!=null) active.send(new ServerboundCommandSuggestionPacket(request.id(),request.input()));
        saveChanges();
    }

    /** Observe only replies to this connection's outstanding completion. Never handle user chat. */
    public static void suggestions(ClientPacketListener from, ClientboundCommandSuggestionsPacket packet) {
        if (active!=from || !enabled() || !HudLayout.settings.staffSuggestions) return;
        long now=millis();
        var pending=presence.pending(packet.id(),now);
        if (pending==null) return;
        boolean found=false;
        for (var suggestion:packet.suggestions()) {
            if (pending.matches(packet.start(),packet.length(),suggestion.text())) { found=true; break; }
        }
        presence.reply(packet.id(),found,now,System.currentTimeMillis());
        saveChanges();
    }
    public static PlayerSkin face(int i) {
        if (active==null || i<0 || i>=faces.length) return DefaultPlayerSkin.getDefaultSkin();
        if (faces[i]==null) faces[i]=new Face();
        var face=faces[i];
        if (face.skin!=null) return face.skin;
        if (face.lookup==null) {
            var profile=ResolvableProfile.createUnresolved(presence.names().get(i));
            face.lookup=Minecraft.getInstance().playerSkinRenderCache().createLookup(profile);
        }
        return face.lookup.get().playerSkin();
    }

    private static void disconnect() {
        if (active==null) return;
        active=null;
        presence.reset();
        Arrays.fill(online,null);
        Arrays.fill(faces,null);
        saveChanges();
    }
    private static void load() {
        if (writer!=null) return;
        Path file=FabricLoader.getInstance().getConfigDir().resolve("minerite-companion/staff-history.json");
        var log=System.getLogger("VectorStaff");
        writer=new SettingsWriter(file,failure->log.log(System.Logger.Level.WARNING,"Cannot save staff observations",failure));
        try {
            if (Files.isRegularFile(file) && Files.size(file)<=65536) {
                var history=JSON.fromJson(Files.readString(file),StaffPresence.Observation[].class);
                if (history!=null) {
                    presence.restore(Arrays.asList(history),System.currentTimeMillis());
                    var kept=presence.history(System.currentTimeMillis());
                    if (kept.size()!=history.length) writer.submit(JSON.toJson(kept));
                }
            }
        } catch (Exception failure) {
            log.log(System.Logger.Level.WARNING,"Cannot load staff observations",failure);
        }
    }
    private static void saveChanges() {
        if (writer!=null && presence.takeChanges()) writer.submit(JSON.toJson(presence.history(System.currentTimeMillis())));
    }
    public static List<StaffPresence.Observation> history() {
        load();
        return presence.history(System.currentTimeMillis());
    }
    public static void clearHistory() {
        load();
        presence.clearHistory(System.currentTimeMillis());
        saveChanges();
    }
    public static void shutdown() {
        disconnect();
        if (writer!=null) writer.flush();
    }
}
