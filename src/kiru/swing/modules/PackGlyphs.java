package kiru.swing.modules;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public final class PackGlyphs {
    public record Entry(String symbol,String asset) {
        String code(){return "U+"+Integer.toHexString(symbol.codePointAt(0)).toUpperCase(Locale.ROOT);}
        String name(){return asset.substring(asset.lastIndexOf('/')+1).replace('_',' ').toUpperCase(Locale.ROOT);}
    }
    // Order matches the rows produced by design/BadgeFont.java.
    static final List<String> LOOKS=List.of("minecraft","noel","commun","peu_commun","rare","super_rare","epique",
            "elite","legendaire","ultime","antique","mythique","ancestral","primordial","astral","celeste",
            "divin","spectral","pulsar","void","transcendant","automne","halloween");
    static final String ABC="ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 _-+.!?/:#[]<>&'*=()";
    static final FontDescription FONT=new FontDescription.Resource(Identifier.parse("kiru:badges"));
    static final int LEFT=ABC.length(), RIGHT=LEFT+1;
    static final int JOIN=0xeffe, TREE_JOIN=0xeffd;
    static int letter(int row,int index){return 0xe000+row*64+index;}
    static String normalize(String s) {
        return Normalizer.normalize(s.toUpperCase(Locale.ROOT),Normalizer.Form.NFD)
                .replaceAll("\\p{M}+","").replace("Œ","OE").replace("Æ","AE").replace('’','\'');
    }
    static int auto(String asset) {
        if(asset==null)return 0;
        var stem=asset.substring(asset.lastIndexOf('/')+1);
        if(stem.contains("_badge_")) stem=stem.substring(stem.indexOf("_badge_")+7);
        if(stem.startsWith("bar_") && stem.lastIndexOf('_')>4) stem=stem.substring(4,stem.lastIndexOf('_'));
        return Math.max(0,LOOKS.indexOf(stem));
    }
    private static volatile Map<String,String> current=Map.of();
    private static class Fallback {
        static final Map<String,String> names=read();
        static Map<String,String> read(){
            var result=new LinkedHashMap<String,String>();
            try(var in=PackGlyphs.class.getResourceAsStream("/assets/kiru/minerite-glyphs.json")){
                JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject()
                        .entrySet().forEach(e->result.put(e.getKey(),e.getValue().getAsString()));
            }catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
            return Map.copyOf(result);
        }
    }
    static Map<String,String> entries(){return current.isEmpty()?Fallback.names:current;}
    public static String webAtlas(){
        return Web.atlas;
    }
    private static class Web {
        static final String atlas=load();
        static String load(){
            try(var in=PackGlyphs.class.getResourceAsStream("/assets/kiru/textures/font/badges.png")){
                return new com.google.gson.Gson().toJson(Map.of("abc",ABC,"height",LOOKS.size()+1,
                        "png",Base64.getEncoder().encodeToString(in.readAllBytes())));
            }catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
        }
    }
    static String resolve(String original,String asset){
        if(asset.equals(entries().get(original)))return original;
        String found=null;
        for(var e:entries().entrySet())if(e.getValue().equals(asset)){
            if(found!=null)return null;
            found=e.getKey();
        }
        return found;
    }
    public static Map<String,String> read(ResourceManager resources) {
        var result=new LinkedHashMap<String,String>();
        for(String namespace:List.of("minecraft","nameplates")){
            var id=Identifier.fromNamespaceAndPath(namespace,"font/default.json");
            for(var resource:resources.getResourceStack(id))try(var reader=resource.openAsReader()){
                var providers=JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("providers");
                if(providers==null)continue;
                for(var element:providers){
                    var provider=element.getAsJsonObject();
                    if(!provider.has("file")||!provider.has("chars"))continue;
                    String file=provider.get("file").getAsString();
                    if(!(file.startsWith("minerite:")||file.startsWith("cuboide:")||file.startsWith("nameplates:")
                            ||file.startsWith("required/")||file.startsWith("colorwave_studios_manager/")))continue;
                    var rows=provider.getAsJsonArray("chars");
                    if(rows.size()!=1)continue;
                    String c=rows.get(0).getAsString();
                    if(c.codePointCount(0,c.length())==1 && c.codePointAt(0)>127)
                        result.put(c,file.endsWith(".png")?file.substring(0,file.length()-4):file);
                }
            } catch(java.io.IOException|RuntimeException ignored) {}
        }
        return Map.copyOf(result);
    }
    public static void publish(Map<String,String> names){
        current=names;
        TextRules.refresh();
    }
}
