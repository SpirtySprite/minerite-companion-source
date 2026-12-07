package kiru.swing.ui;

import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;


public final class UiFontSampling {
    public static boolean smooth(Style style){
        if(!(style.getFont() instanceof FontDescription.Resource resource))return false;
        if(resource.id().getNamespace().equals("kiru")&&resource.id().getPath().equals("dossier"))return true;
        if(!UiOptions.current.smoothText)return false;
        return resource.id().getNamespace().equals("kiru")&&(resource.id().getPath().equals("ui")||resource.id().getPath().equals("heading"));
    }
    private UiFontSampling(){}
}
