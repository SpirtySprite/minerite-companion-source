package kiru.swing.mixin;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import kiru.swing.hud.ServerBossAccess;
import kiru.swing.hud.ServerCounters;
import kiru.swing.hud.ServerCounterRules;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value=BossHealthOverlay.class,remap=false)
public abstract class ServerCountersMixin implements ServerBossAccess {
    @Shadow @Final private Map<UUID,LerpingBossEvent> events;
    public Collection<LerpingBossEvent> companion$events(){return events.values();}
    @Redirect(method="extractRenderState",at=@At(value="INVOKE",target="Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<LerpingBossEvent> companion$replaceCounters(Map<UUID,LerpingBossEvent> source){
        if(!ServerCounters.enabled())return source.values();
        
        return source.values().stream().filter(e->ServerCounterRules.parse(e.getName().getString()).isEmpty()).toList();
    }
}
