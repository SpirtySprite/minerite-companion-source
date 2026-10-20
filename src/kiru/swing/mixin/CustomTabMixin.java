package kiru.swing.mixin;

import java.util.List;
import java.util.Comparator;
import kiru.swing.hud.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=PlayerTabOverlay.class,remap=false)
public abstract class CustomTabMixin implements TabAccess {
    @Unique private static boolean companion$failed;
    @Shadow private Component header;
    @Shadow private Component footer;
    @Shadow @Final private static Comparator<PlayerInfo> PLAYER_COMPARATOR;
    public List<PlayerInfo> companion$players(){
        var connection=Minecraft.getInstance().getConnection();
        return connection==null?List.of():connection.getListedOnlinePlayers().stream().sorted(PLAYER_COMPARATOR).toList();
    }
    public Component companion$header(){return header;}
    public Component companion$footer(){return footer;}
    @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true)
    private void companion$tab(GuiGraphicsExtractor g,int width,Scoreboard scoreboard,Objective objective,CallbackInfo ci){
        if(companion$failed)return;
        try{if(CustomTab.draw(g,(TabAccess)this,objective))ci.cancel();}
        catch(RuntimeException|LinkageError failure){
            companion$failed=true;
            System.getLogger("MineriteCompanion").log(System.Logger.Level.WARNING,"Affichage Tab indisponible, retour à la liste Minecraft",failure);
        }
    }
}
