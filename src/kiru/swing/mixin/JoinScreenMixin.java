package kiru.swing.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import kiru.swing.modules.JoinScreenGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ClientPacketListener.class,remap=false)
public abstract class JoinScreenMixin {
    @Unique private boolean vector$joined;

    @Inject(method={"handleLogin","handleRespawn"},at=@At("RETURN"))
    private void vector$beginJoin(CallbackInfo ci) {
        var server=((ClientPacketListener)(Object)this).getServerData();
        JoinScreenGuard.ACTIVE.begin(server==null?null:server.ip);
        vector$joined=true;
    }

    // A mine selector may teleport the player within the same level. Its click is
    // no longer permission to show a sign at the destination.
    @Inject(method="handleMovePlayer",at=@At("RETURN"))
    private void vector$afterTeleport(CallbackInfo ci) {
        JoinScreenGuard.ACTIVE.resetInteractions();
    }

    // The tracker has already started loading and continues in ClientPacketListener.tick.
    // Keep only independent screens. Inventory and container screens belong to the old player.
    @Inject(method="startWaitingForNewLevel",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/gui/components/ChatComponent;preserveCurrentChatScreen()V"),cancellable=true)
    private void vector$keepWorldScreen(CallbackInfo ci) {
        if(!vector$joined||!JoinScreenGuard.ACTIVE.active())return;
        var mc=Minecraft.getInstance();
        var screen=mc.gui.screen();
        boolean local=screen instanceof ChatScreen || screen instanceof PauseScreen
            || screen instanceof kiru.swing.modules.HubScreen || screen instanceof kiru.swing.hud.SettingsScreen
            || screen instanceof kiru.swing.hud.HudEditor;
        if(vector$safeLocalScreen(mc,local))ci.cancel();
    }

    // Both hooks run after PacketUtils has dispatched to the client thread. Never replace
    // and reopen the current Screen: doing so loses typed chat, focus and scroll state.
    // Both versions resolve the same position here, before their different edit APIs.
    @Inject(method="handleOpenSignEditor",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/multiplayer/ClientLevel;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"),cancellable=true)
    private void vector$joinSign(CallbackInfo ci,@Local BlockPos position) {
        if(JoinScreenGuard.ACTIVE.ignoreSign(position.asLong(),System.nanoTime()))ci.cancel();
    }

    @Inject(method="handleContainerClose",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/player/LocalPlayer;clientSideCloseContainer()V"),cancellable=true)
    private void vector$keepLocalScreen(CallbackInfo ci) {
        if(!JoinScreenGuard.ACTIVE.active())return;
        var mc=Minecraft.getInstance();
        var screen=mc.gui.screen();
        if(screen==null)return;
        boolean local=screen instanceof ChatScreen || screen instanceof PauseScreen || screen instanceof InventoryScreen
            || screen.getClass().getName().startsWith("kiru.swing.")
            || screen.getClass().getName().startsWith("net.minecraft.client.gui.screens.options.");
        if(vector$safeLocalScreen(mc,local))ci.cancel();
    }

    @Unique private static boolean vector$safeLocalScreen(Minecraft mc,boolean local) {
        var player=mc.player;
        return player!=null && JoinScreenGuard.ACTIVE.keepScreen(local,player.containerMenu==player.inventoryMenu,
            !player.containerMenu.getCarried().isEmpty(),!player.inventoryMenu.getCraftSlots().isEmpty());
    }
}
