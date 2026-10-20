package kiru.swing.i18n;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

 
public final class FrenchUI {
    private static final Map<String,String> COPY=load();
    private record Rule(java.util.regex.Pattern pattern,String replacement){}
    private static final String[][] PATTERN_TEXT={
            {"^(\\d+) saved sessions$","$1 sessions enregistrées"},{"^(\\d+) drops$","$1 objets obtenus"},
            {"^(\\d+) models available$","$1 modèles disponibles"},{"^(\\d+) selected$","$1 sélectionnés"},
            {"^(\\d+) blocks since find$","$1 blocs depuis la dernière trouvaille"},
            {"^Server page (.+)$","Page du serveur : $1"},{"^Item stack: (.+)$","Pile d’objets : $1"},
            {"^Quantity: (.+)$","Quantité : $1"},{"^Shortcut: (.+)$","Raccourci : $1"},
            {"^Current binding: (.+)$","Touche actuelle : $1"},{"^Conflict: (.+)$","Conflit avec : $1"},
            {"^Still needed: (.+)$","Il manque : $1"},{"^To craft: (.+)$","À fabriquer : $1"},
            {"^Visible rows: (.+)$","Lignes visibles : $1"},{"^Unit price: (.+)$","Prix unitaire : $1"},
            {"^Unit price (.+)$","Prix unitaire : $1"},{"^(\\d+) items  ·  F6 original$","$1 objets  ·  F6 : menu d’origine"}
    };
    private static final java.util.List<Rule> RULES=java.util.Arrays.stream(PATTERN_TEXT).map(p->new Rule(java.util.regex.Pattern.compile(p[0]),p[1])).toList();
    private static final String[][] FRAGMENTS={
            {" saved sessions"," sessions enregistrées"},{" blocks since find"," blocs depuis la dernière trouvaille"},
            {" observed block removals"," blocs détruits observés"},{" models available"," modèles disponibles"},
            {" fragment items"," fragments"},{" unscanned boxes"," boîtes non relevées"},
            {" items / Click for drops"," objets · cliquez pour les détails"},{" blocks / edits apply together"," blocs · les modifications s’appliquent ensemble"},
            {" / Added to live and cached counts; zero removes"," / Ajouté au total ; zéro pour retirer l’ajout"},
            {" / Edit block and icon"," / Modifier le bloc et l’icône"},{" / Inventory "," / Inventaire "},
            {" / Storage "," / Stockages "},{" / Manual "," / Ajout manuel "},{" / Enter "," / Saisir "},
            {" models / "," modèles / "},{" ores / "," minerais / "},{" selected"," sélectionnés"},
            {" imported"," importés"},{" since start"," depuis le début"},{" degrees"," degrés"},
            {" switches walking and sprinting"," alterne entre marche et sprint"},{" to toggle"," pour activer ou désactiver"},
            {" enabled"," activés"},{" blocks"," blocs"}
    };
    private static final Map<String,String> UPPER=upper();
    private static Map<String,String> upper(){var result=new LinkedHashMap<String,String>();COPY.forEach((k,v)->result.put(k.toUpperCase(java.util.Locale.ROOT),v.toUpperCase(java.util.Locale.FRANCE)));return Map.copyOf(result);}
    private static final java.util.List<Map.Entry<String,String>> PREFIXES=COPY.entrySet().stream().filter(e->e.getKey().endsWith(" ")).sorted(java.util.Comparator.comparingInt((Map.Entry<String,String> e)->e.getKey().length()).reversed()).toList();
    private static final Map<String,String> CACHE=java.util.Collections.synchronizedMap(new LinkedHashMap<String,String>(256,.75f,true){@Override protected boolean removeEldestEntry(Map.Entry<String,String> e){return size()>2048;}});

    private static Map<String,String> load(){
        var result=new LinkedHashMap<String,String>();
        try{
            String data;try(var stream=FrenchUI.class.getResourceAsStream("/assets/kiru/lang/companion_fr.tsv")){
                data=stream!=null?new String(stream.readAllBytes(),StandardCharsets.UTF_8):Files.readString(Path.of("assets/kiru/lang/companion_fr.tsv"));
            }
            for(String line:data.split("\\R")){int tab=line.indexOf('\t');if(tab>0)result.put(line.substring(0,tab),line.substring(tab+1));}
        }catch(Exception failure){System.getLogger("MineriteCompanion").log(System.Logger.Level.WARNING,"Le fichier de traduction est introuvable",failure);}
        return Map.copyOf(result);
    }
    public static String text(String value){
        if(value==null)return "";
        String exact=COPY.get(value);if(exact!=null)return exact;
        String cached=CACHE.get(value);if(cached!=null)return cached;
        String translated=translate(value);CACHE.put(value,translated);return translated;
    }
    private static String translate(String value){
        if(value==null)return "";
        String translated=COPY.get(value);if(translated!=null)return translated;
        String stripped=value.strip();translated=COPY.get(stripped);
        if(translated!=null)return value.substring(0,value.indexOf(stripped))+translated+value.substring(value.indexOf(stripped)+stripped.length());
        translated=UPPER.get(value);if(translated!=null)return translated;
        for(var prefix:PREFIXES)if(value.startsWith(prefix.getKey()))return prefix.getValue()+text(value.substring(prefix.getKey().length()));
        for(var rule:RULES){var match=rule.pattern().matcher(value);if(match.matches())return match.replaceFirst(rule.replacement());}

        String composed=value;
        for(var fragment:FRAGMENTS)composed=composed.replace(fragment[0],fragment[1]);
        if(!composed.equals(value))return composed.replace("Kiru","Minerite Companion");
        if(value.contains(" / ")||value.contains(" · ")){
            String[] parts=value.split("(?<= / )|(?= / )|(?<= · )|(?= · )");var result=new StringBuilder();
            for(String part:parts)result.append(COPY.getOrDefault(part,part));
            if(!result.toString().equals(value))return result.toString();
        }
        return value.replace("Kiru Mining Companion","Minerite Companion").replace("Kiru","Minerite Companion").replace("KIRU","MINERITE");
    }
    public static MutableComponent component(String value){return Component.literal(text(value));}
    public static void menu(GuiGraphicsExtractor g,Font font,String value,int x,int y,int colour,boolean shadow){g.text(font,kiru.swing.front.FrontTheme.type(text(value),false),x,y,colour,shadow);}
    public static void menu(GuiGraphicsExtractor g,Font font,Component value,int x,int y,int colour,boolean shadow){draw(g,font,value,x,y,colour,shadow);}
    public static void menu(GuiGraphicsExtractor g,Font font,FormattedCharSequence value,int x,int y,int colour,boolean shadow){draw(g,font,value,x,y,colour,shadow);}
    public static String trim(Font font,String value,int width){return font.plainSubstrByWidth(text(value),width);}
    public static String trim(Font font,String value,int width,boolean reverse){return font.plainSubstrByWidth(text(value),width,reverse);}
    public static void draw(GuiGraphicsExtractor g,Font font,String value,int x,int y,int colour,boolean shadow){g.text(font,text(value),x,y,colour,shadow||kiru.swing.hud.HudLayout.textOnly());}
    public static void draw(GuiGraphicsExtractor g,Font font,Component value,int x,int y,int colour,boolean shadow){g.text(font,value,x,y,colour,shadow||kiru.swing.ui.UiOptions.current.light()||kiru.swing.hud.HudLayout.textOnly());}
    public static void draw(GuiGraphicsExtractor g,Font font,FormattedCharSequence value,int x,int y,int colour,boolean shadow){g.text(font,value,x,y,colour,shadow||kiru.swing.ui.UiOptions.current.light()||kiru.swing.hud.HudLayout.textOnly());}
}
