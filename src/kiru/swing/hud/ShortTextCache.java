package kiru.swing.hud;

import net.minecraft.locale.Language;
import net.minecraft.util.FormattedCharSequence;

/** Bounded direct-mapped cache for frequently drawn short labels. Font metrics and glyphs are never cached. */
public final class ShortTextCache {
    private static final String[] COUNTS=new String[100];
    static {for(int i=0;i<COUNTS.length;i++)COUNTS[i]=Integer.toString(i);}
    private final String[] keys=new String[512];
    private final FormattedCharSequence[] layouts=new FormattedCharSequence[keys.length];
    private Language owner;

    public static String count(int n){return COUNTS[n];}

    private int index(String value){
        int hash=value.hashCode();
        return (hash^(hash>>>16))&(keys.length-1);
    }

    public FormattedCharSequence get(Language language,String value) {
        int i=index(value);
        return owner==language&&value.equals(keys[i])?layouts[i]:null;
    }

    public void put(Language language,String value,FormattedCharSequence layout) {
        if(language!=owner) {
            java.util.Arrays.fill(keys,null);
            java.util.Arrays.fill(layouts,null);
            owner=language;
        }
        int i=index(value);
        keys[i]=value;
        layouts[i]=layout;
    }
}
