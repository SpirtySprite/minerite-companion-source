package kiru.swing.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = CommandSuggestions.class, remap = false)
public interface CommandSuggestionsAccessor {
    @Accessor("font") Font kiru$font();
    @Accessor("input") EditBox kiru$input();
    @Accessor("screen") Screen kiru$screen();
    @Accessor("suggestionLineLimit") int kiru$lineLimit();
}
