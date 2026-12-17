package kiru.swing;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.zip.ZipFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;

public final class MineritePack {
    static final String PREFIX="vector/minerite/";
    private static final System.Logger LOG=System.getLogger("Vector/MineritePack");
    private MineritePack(){}

    private static boolean official(String url){
        try {
            var uri=URI.create(url);
            return "https".equalsIgnoreCase(uri.getScheme())&&"pack.minerite.fr".equalsIgnoreCase(uri.getHost())
                &&(uri.getPort()==-1||uri.getPort()==443)&&uri.getUserInfo()==null&&uri.getPath().startsWith("/resourcepacks/");
        }catch(IllegalArgumentException ex){return false;}
    }

    // Minecraft records successful downloads in chronological order. Ignore partial/failed entries.
    static Path latest(Path downloads) throws IOException {
        var index=downloads.resolve("log.json");
        if(!Files.isRegularFile(index,LinkOption.NOFOLLOW_LINKS)||Files.size(index)>16*1024*1024)return null;
        Path candidate=null;
        try(var reader=Files.newBufferedReader(index)){
            for(String line;(line=reader.readLine())!=null;){
                try{
                    var entry=JsonParser.parseString(line).getAsJsonObject();
                    if(!entry.has("file")||!official(entry.get("url").getAsString()))continue;
                    var hash=entry.get("hash").getAsString().toLowerCase(Locale.ROOT);
                    if(!hash.matches("[0-9a-f]{40}"))continue;
                    var id=UUID.fromString(entry.get("id").getAsString());
                    var parent=downloads.resolve(id.toString());
                    var path=parent.resolve(hash);
                    if(Files.isDirectory(parent,LinkOption.NOFOLLOW_LINKS)&&Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)
                            &&Files.size(path)==entry.getAsJsonObject("file").get("size").getAsLong())candidate=path;
                }catch(RuntimeException malformed){ /* Not a completed download record. */ }
            }
        }
        if(candidate==null||Files.size(candidate)>250L*1024*1024)return null;
        try(var stream=new DigestInputStream(Files.newInputStream(candidate),MessageDigest.getInstance("SHA-1"))){
            stream.transferTo(java.io.OutputStream.nullOutputStream());
            if(!HexFormat.of().formatHex(stream.getMessageDigest().digest()).equals(candidate.getFileName().toString()))return null;
        }catch(NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}
        try(var zip=new ZipFile(candidate.toFile())){
            if(zip.getEntry("pack.mcmeta")==null||zip.stream().noneMatch(e->e.getName().startsWith("assets/minerite/")&&!e.isDirectory()))return null;
        }
        return candidate;
    }

    public static void preload(Path downloads,Consumer<Pack> output){
        if(Boolean.getBoolean("vector.disableMineritePreload"))return;
        Pack pack;
        try{
            var file=latest(downloads);
            if(file==null)return;
            var info=new PackLocationInfo(PREFIX+file.getFileName(),Component.literal("Minerite"),PackSource.BUILT_IN,Optional.empty());
            pack=Pack.readMetaAndCreate(info,new FilePackResources.FileResourcesSupplier(file),PackType.CLIENT_RESOURCES,
                new PackSelectionConfig(true,Pack.Position.TOP,true));
            if(pack==null||!pack.getCompatibility().isCompatible())return;
        }catch(IOException|RuntimeException ex){
            LOG.log(System.Logger.Level.WARNING,"Minerite cache unavailable, using normal server pack handling",ex);
            return;
        }
        output.accept(pack);
    }

    public static boolean reuse(Minecraft mc,ServerData server,ClientboundResourcePackPushPacket request,
                                Consumer<ServerboundResourcePackPacket> reply){
        if(server==null||server.getResourcePackStatus()==ServerData.ServerPackStatus.DISABLED
                ||!official(request.url())||!request.hash().matches("(?i)[0-9a-f]{40}"))return false;
        String host=server.ip.toLowerCase(Locale.ROOT).split(":",2)[0];
        if(!host.equals("minerite.fr")&&!host.endsWith(".minerite.fr"))return false;
        String wanted=PREFIX+request.hash().toLowerCase(Locale.ROOT);
        // Only acknowledge the exact pack currently mounted by the live resource manager.
        if(mc.getResourceManager().listPacks().noneMatch(pack->wanted.equals(pack.packId())))return false;
        for(var action:new ServerboundResourcePackPacket.Action[]{
                ServerboundResourcePackPacket.Action.ACCEPTED,ServerboundResourcePackPacket.Action.DOWNLOADED,
                ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED})
            reply.accept(new ServerboundResourcePackPacket(request.id(),action));
        LOG.log(System.Logger.Level.INFO,"Reused active Minerite resources "+request.hash());
        return true;
    }
}
