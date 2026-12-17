package kiru.swing.mixin;

import kiru.swing.modules.TextRules;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=Font.class, remap=false)
public abstract class TextRulesMixin {
    @ModifyVariable(method={"prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;",
            "prepare8xTextOutline","width(Lnet/minecraft/util/FormattedCharSequence;)I"},at=@At("HEAD"),argsOnly=true,ordinal=0)
    private FormattedCharSequence vector$display(FormattedCharSequence text) {
        var replaced = TextRules.replace(text);
        return replaced == null ? text : replaced;
    }
    @Inject(method="prepareText(Ljava/lang/String;FFIZI)Lnet/minecraft/client/gui/Font$PreparedText;",at=@At("HEAD"),cancellable=true)
    private void vector$plain(String s,float x,float y,int color,boolean shadow,int background,CallbackInfoReturnable<Font.PreparedText> ci) {
        var replaced = TextRules.replace(s);
        if (replaced != null) ci.setReturnValue(((Font)(Object)this).prepareText(replaced,x,y,color,shadow,false,background));
    }
    @Inject(method="width(Ljava/lang/String;)I",at=@At("HEAD"),cancellable=true)
    private void vector$stringWidth(String s,CallbackInfoReturnable<Integer> ci) {
        var replaced = TextRules.replace(s);
        if (replaced != null) ci.setReturnValue(((Font)(Object)this).width(replaced));
    }
    @Inject(method="width(Lnet/minecraft/network/chat/FormattedText;)I",at=@At("HEAD"),cancellable=true)
    private void vector$componentWidth(FormattedText s,CallbackInfoReturnable<Integer> ci) {
        var replaced = TextRules.replace(s);
        if (replaced != null) ci.setReturnValue(((Font)(Object)this).width(replaced));
    }
}
