package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import kiru.swing.hud.ShortTextCache;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=GuiGraphicsExtractor.class,remap=false)
public abstract class GuiTextLayoutMixin {
    @Unique private static final ThreadLocal<ShortTextCache> vector$shortText=ThreadLocal.withInitial(ShortTextCache::new);

    // Only the plain String overload. Styled components and server text keep their own layout.
    @WrapOperation(method="text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V",require=0,
        at=@At(value="INVOKE",target="Lnet/minecraft/locale/Language;getVisualOrder(Lnet/minecraft/network/chat/FormattedText;)Lnet/minecraft/util/FormattedCharSequence;"))
    private FormattedCharSequence vector$visualOrder(Language language,FormattedText value,
            Operation<FormattedCharSequence> original,@Local(argsOnly=true) String raw) {
        if(raw.length()>64)return original.call(language,value);
        ShortTextCache cache=vector$shortText.get();
        FormattedCharSequence layout=cache.get(language,raw);
        if(layout==null) {
            layout=original.call(language,value);
            cache.put(language,raw,layout);
        }
        return layout;
    }

    @WrapOperation(method="itemCount",require=0,at=@At(value="INVOKE",target="Ljava/lang/String;valueOf(I)Ljava/lang/String;"))
    private String vector$count(int count,Operation<String> original) {
        return count>=0&&count<=99?ShortTextCache.count(count):original.call(count);
    }
}
