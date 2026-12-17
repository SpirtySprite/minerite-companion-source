package kiru.swing.i18n;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;


public final class FrenchItemNames {
    private static ClientLanguage french;
    private static final java.util.Map<Component,Component> cache=new java.util.LinkedHashMap<>();
    public static void reset(){use(null);}
    public static synchronized void use(ClientLanguage language){french=language;cache.clear();}
    public static synchronized Component localize(Component original){
        if(cache.size()>1024)cache.clear();
        return cache.computeIfAbsent(original,FrenchItemNames::convert);
    }
    private static Component convert(Component original){
        if(french==null)french=ClientLanguage.loadFrom(Minecraft.getInstance().getResourceManager(),java.util.List.of("fr_fr"),false);
        MutableComponent result;
        if(original.getContents() instanceof TranslatableContents translated&&translated.getArgs().length==0&&french.has(translated.getKey()))
            result=Component.literal(french.getOrDefault(translated.getKey(),translated.getKey()));
        else if(original.getSiblings().isEmpty())result=Component.literal(FrenchUI.text(original.getString()));
        else result=MutableComponent.create(original.getContents());
        result.setStyle(original.getStyle());
        for(var sibling:original.getSiblings())result.append(convert(sibling));
        return result;
    }
    public static Component drop(kiru.swing.stats.SessionBook.Drop drop,Component original){
        return drop.model==null||drop.model.isBlank()||drop.model.equals(drop.item)?localize(original):original;
    }
}
