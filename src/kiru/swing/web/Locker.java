package kiru.swing.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Shared browsing state. Changing the highlighted item never writes the equipment profile. */
public final class Locker {
    public record Item(String id, String label, int group, boolean worn, String terms) {}
    private String selected = "";
    private int sort;
    private boolean wornOnly, help, isolated;
    private List<Item> visible = List.of();
    public String selected() { return selected; }
    public boolean isolated() { return isolated; }
    public boolean hasSelection() { return !selected.isEmpty(); }
    public boolean action(String id) {
        switch (id) {
            case "order" -> sort = (sort+1)%3;
            case "equipped" -> wornOnly = !wornOnly;
            case "help" -> help = !help;
            case "isolate" -> isolated = !isolated;
            default -> {
                if (!id.startsWith("try:")) return false;
                String value = id.substring(4);
                if (visible.stream().anyMatch(i -> i.id.equals(value))) selected = value;
            }
        }
        return true;
    }

    private static String folded(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    public JsonObject page(boolean studio,List<String> categories,List<Item> items,int group,String query) {
        var m = WebUi.page(studio?"studio":"wardrobe",studio?"Pioches":"Vestiaire","");
        m.addProperty("locker",true);
        m.addProperty("isolated",isolated);
        m.addProperty("helpOpen",help);
        m.addProperty("order",sort);
        m.addProperty("wornOnly",wornOnly);
        m.addProperty("query",query);
        m.addProperty("page",1);
        m.addProperty("scope",group+"-"+sort+"-"+wornOnly);
        int[] counts = new int[categories.size()];
        boolean[] equipped = new boolean[counts.length];
        String needle = folded(query.strip());
        var matches = new ArrayList<Item>();
        for (var item : items) {
            counts[0]++;
            counts[item.group]++;
            if(item.worn) equipped[0]=equipped[item.group]=true;
            if(group!=0 && item.group!=group || wornOnly && !item.worn) continue;
            if (!needle.isEmpty() && !folded(item.label+" "+categories.get(item.group)+" "+item.id+" "+item.terms).contains(needle)) continue;
            matches.add(item);
        }
        if (sort!=0) {
            Comparator<Item> byName = Comparator.comparing(item -> folded(item.label));
            matches.sort(sort==1?byName:byName.reversed());
        }
        visible = matches;
        if(matches.stream().noneMatch(i -> i.id.equals(selected))) selected = matches.isEmpty()?"":matches.getFirst().id;
        var nav = new JsonArray();
        for(int i=0;i<counts.length;i++) nav.add(WebUi.object("id","group:"+i,"label",categories.get(i),
            "count",counts[i],"selected",group==i,"worn",equipped[i]));
        m.add("navigation",nav);
        var cards = new JsonArray();
        for(var item:matches) {
            boolean active=item.id.equals(selected);
            if(active) {
                m.addProperty("chosen",item.label);
                m.addProperty("choice",item.id);
                m.addProperty("kindLabel",categories.get(item.group));
                m.addProperty("worn",item.worn);
            }
            cards.add(WebUi.object("id",item.id,"label",item.label,"selected",active,"worn",item.worn));
        }
        m.add("items",cards);
        return m;
    }

    public static void art(GuiGraphicsExtractor g,String id,int x,int y,int w,int h,boolean square) {
        int originalHeight=square?256:192;
        int dw=Math.min(w,h*256/originalHeight),dh=dw*originalHeight/256;
        var texture=Identifier.fromNamespaceAndPath("kiru","textures/gui/wardrobe/"+id+".png");
        g.blit(RenderPipelines.GUI_TEXTURED,texture,x+(w-dw)/2,y+(h-dh)/2,
            0,0,dw,dh,256,originalHeight,256,originalHeight);
    }
}
