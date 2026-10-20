package kiru.swing.ui;

import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;

 
public final class UiFontSampling {
    public static boolean smooth(Style style){
        if(!UiOptions.current.smoothText||!(style.getFont() instanceof FontDescription.Resource resource))return false;
        return resource.id().getNamespace().equals("kiru")&&(resource.id().getPath().equals("ui")||resource.id().getPath().equals("heading"));
    }
    private UiFontSampling(){}
}
