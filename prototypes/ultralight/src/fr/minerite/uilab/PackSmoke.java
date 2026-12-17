package fr.minerite.uilab;

import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;
import kiru.swing.MineritePack;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.resources.Identifier;

final class PackSmoke {
    private static boolean done;
    private static int ticks;
    static void initialize(){
        if(!Boolean.getBoolean("companion.uilab.disposable"))throw new AssertionError("Disposable profile required");
        kiru.swing.modules.ModuleSettings.data.setupVersion=1;
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(done||mc.gui.overlay()!=null)return;
            if(++ticks<20)return;
            done=true;
            try{
                var resource=mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("minerite","vector_test.txt")).orElseThrow();
                String hash=resource.sourcePackId().substring("vector/minerite/".length());
                var server=new ServerData("test","play.minerite.fr:25565",ServerData.Type.OTHER);
                server.setResourcePackStatus(ServerData.ServerPackStatus.ENABLED);
                var replies=new ArrayList<ServerboundResourcePackPacket>();
                String url="https://pack.minerite.fr/resourcepacks/"+hash+".zip";
                for(int i=0;i<2;i++){
                    var packet=new ClientboundResourcePackPushPacket(UUID.randomUUID(),url,hash,true,Optional.empty());
                    if(!MineritePack.reuse(mc,server,packet,replies::add)||replies.size()!=3||
                        replies.stream().anyMatch(reply->!reply.id().equals(packet.id()))||
                        replies.getLast().action()!=ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED)
                        throw new AssertionError("Wrong reuse "+replies);
                    replies.clear();
                }
                for(String changed:new String[]{"","1".repeat(40),"invalid"}){
                    if(MineritePack.reuse(mc,server,new ClientboundResourcePackPushPacket(UUID.randomUUID(),url,changed,true,Optional.empty()),replies::add))
                        throw new AssertionError("Wrong version accepted");
                }
                var packet=new ClientboundResourcePackPushPacket(UUID.randomUUID(),url,hash,true,Optional.empty());
                var other=new ServerData("other","minerite.fr.example.org",ServerData.Type.OTHER);
                if(MineritePack.reuse(mc,other,packet,replies::add))throw new AssertionError("Other server");
                var offsite=new ClientboundResourcePackPushPacket(UUID.randomUUID(),"https://example.org/resourcepacks/"+hash+".zip",hash,true,Optional.empty());
                if(MineritePack.reuse(mc,server,offsite,replies::add))throw new AssertionError("Other pack host");
                server.setResourcePackStatus(ServerData.ServerPackStatus.DISABLED);
                if(MineritePack.reuse(mc,server,packet,replies::add)||!replies.isEmpty())throw new AssertionError("Disabled");
                System.out.println("PACK_SMOKE_PASSED loaded at startup, reused twice, update and unrelated server passed through");
            }catch(Throwable failure){failure.printStackTrace();System.out.println("PACK_SMOKE_FAILED");}
            finally{mc.stop();}
        });
    }
}
