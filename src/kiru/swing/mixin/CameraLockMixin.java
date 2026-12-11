package kiru.swing.mixin;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value=Entity.class,remap=false)
public abstract class CameraLockMixin {
 @ModifyVariable(method="turn",at=@At("HEAD"),argsOnly=true,ordinal=0)
 private double kiru$lockYaw(double value){return (Object)this==Minecraft.getInstance().player?(kiru.swing.modules.MiningAutomation.controllingView()?0:kiru.swing.modules.CameraLock.mouse(true,value)):value;}
 @ModifyVariable(method="turn",at=@At("HEAD"),argsOnly=true,ordinal=1)
 private double kiru$lockPitch(double value){return (Object)this==Minecraft.getInstance().player?(kiru.swing.modules.MiningAutomation.controllingView()?0:kiru.swing.modules.CameraLock.mouse(false,value)):value;}
}
