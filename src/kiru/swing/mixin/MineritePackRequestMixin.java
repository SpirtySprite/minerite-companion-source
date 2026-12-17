package kiru.swing.mixin;

import kiru.swing.MineritePack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ClientCommonPacketListenerImpl.class,remap=false)
public abstract class MineritePackRequestMixin {
    @Shadow @Final protected Minecraft minecraft;
    @Shadow @Final protected ServerData serverData;
    @Shadow @Final protected Connection connection;

    @Inject(method="handleResourcePackPush",at=@At("HEAD"),cancellable=true)
    private void companion$reuse(ClientboundResourcePackPushPacket request,CallbackInfo ci){
        if(minecraft.isSameThread()&&MineritePack.reuse(minecraft,serverData,request,connection::send))ci.cancel();
    }
}
