package kiru.swing.mixin;
import java.util.List;
import kiru.swing.hud.ChatMotion;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value=ChatComponent.class,remap=false)
public abstract class ChatMotionMixin {
    @Unique private GuiMessage.Line companion$line;
    @Redirect(method="forEachLine",at=@At(value="INVOKE",target="Ljava/util/List;get(I)Ljava/lang/Object;"))
    private Object companion$line(List<?> lines,int index){Object line=lines.get(index);companion$line=(GuiMessage.Line)line;return line;}
    @ModifyVariable(method="forEachLine",at=@At("STORE"),ordinal=0)
    private float companion$alpha(float alpha){return alpha*ChatMotion.incoming(companion$line);}
}
