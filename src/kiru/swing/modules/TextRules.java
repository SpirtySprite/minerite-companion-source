package kiru.swing.modules;

import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringDecomposer;

/** Display substitutions. Never change the input component, translation, or server data. */
public final class TextRules {
    public record Rule(String find, String replacement, String asset, int look) {
        public Rule(String find,String replacement){this(find,replacement,null,0);}
        Rule resolve(){
            if(asset==null)return this;
            String code=PackGlyphs.resolve(find,asset);
            if(code==null)return null;
            int row=look<0?PackGlyphs.auto(asset):Math.clamp(look,0,PackGlyphs.LOOKS.size()-1);
            return new Rule(code,row==0?replacement:PackGlyphs.normalize(replacement),asset,row);
        }
    }
    public static final class Settings {
        public boolean enabled;
        public List<Rule> rules = new ArrayList<>();
        public void sanitize() {
            var clean = new LinkedHashMap<String,Rule>();
            if (rules != null) for (Rule r : rules) {
                if (r != null && r.find != null && !r.find.isBlank() && r.replacement != null
                        && r.find.length() <= 256 && r.replacement.length() <= 256) clean.put(r.find,r);
            }
            rules = new ArrayList<>(clean.values());
        }
    }

    private static volatile List<Rule> active = List.of();
    private static volatile Settings source;
    private static volatile boolean animated;
    public static boolean animated() { return animated; }
    public static void apply(Settings settings) {
        source=settings;
        active = settings.enabled ? settings.rules.stream()
                .map(Rule::resolve).filter(Objects::nonNull)
                .sorted(Comparator.comparingInt((Rule r) -> r.find.length()).reversed()).toList() : List.of();
        animated = active.stream().anyMatch(r -> r.replacement.matches("(?s).*[&§][zZ].*"));
    }
    static void refresh(){
        var s=source;
        if(s!=null && s.enabled && s.rules.stream().anyMatch(r->r.asset!=null))apply(s);
    }
    public static List<Rule> visible() {
        var rules = active;
        if (rules.isEmpty()) return rules;
        var mc = net.minecraft.client.Minecraft.getInstance();
        return mc != null && mc.gui != null && (mc.gui.screen() instanceof TextRulesScreen
                || mc.gui.screen() instanceof TextRulesScreen.Picker) ? List.of() : rules;
    }

    private static final ThreadLocal<Buffer> scratch = ThreadLocal.withInitial(Buffer::new);
    private static final class Buffer implements net.minecraft.util.FormattedCharSink {
        final StringBuilder text = new StringBuilder();
        Style[] styles = new Style[128];
        public boolean accept(int index, Style style, int cp) {
            int i = text.length();
            text.appendCodePoint(cp);
            if (text.length() > styles.length) styles = Arrays.copyOf(styles, styles.length*2);
            styles[i] = style;
            return true;
        }
        void clear() {
            Arrays.fill(styles,0,text.length(),null);
            text.setLength(0);
            if (styles.length > 8192) scratch.remove();
        }
    }
    private static final int[] spectrum = new int[240];
    static {
        for (int i=0;i<spectrum.length;i++) spectrum[i] = java.awt.Color.HSBtoRGB(i/240f,.82f,1f) & 0xffffff;
    }
    static int phase() { return (int)Math.floorMod(System.nanoTime()/12_500_000L,240L); }

    // Null means the original render path can run unchanged.
    public static FormattedCharSequence replace(Object input) {
        var rules = visible();
        if (rules.isEmpty() || input == null || input instanceof Rendered) return null;
        if (input instanceof String s && s.indexOf('§') < 0) {
            boolean match = false;
            for (var rule : rules) if (s.contains(rule.find)) { match = true; break; }
            if (!match) return null;
        }
        return replace(input,rules,phase());
    }

    static FormattedCharSequence replace(Object input,List<Rule> rules,int phase) {
        var b = scratch.get();
        try {
            if (input instanceof String s) StringDecomposer.iterateFormatted(s, Style.EMPTY,b);
            else if (input instanceof FormattedText t) StringDecomposer.iterateFormatted(t,Style.EMPTY,b);
            else ((FormattedCharSequence) input).accept(b);
            Rendered result = null;
            int cursor = 0;
            while (cursor < b.text.length()) {
                int start = b.text.length();
                Rule match = null;
                for (int i=0;i<rules.size();i++) {
                    var r = rules.get(i);
                    int at = b.text.indexOf(r.find,cursor);
                    if (at >= 0 && at < start) { start = at; match = r; }
                    if (start == cursor) break;
                }
                if (match == null) break;
                if (result == null) result = new Rendered();
                result.copy(b,cursor,start);
                result.insert(match,b.styles[start],phase);
                cursor = start + match.find.length();
            }
            if (result != null) result.copy(b,cursor,b.text.length());
            return result;
        } finally { b.clear(); }
    }

    private static final class Rendered implements FormattedCharSequence {
        private final Buffer out = new Buffer();
        void copy(Buffer b,int from,int end) {
            for (int i=from;i<end;) {
                int cp = b.text.codePointAt(i);
                out.accept(i,b.styles[i],cp);
                i += Character.charCount(cp);
            }
        }
        void insert(Rule rule,Style base,int phase) {
            String s=rule.replacement;
            int row=rule.look;
            boolean badge=row>0 && !s.isEmpty();
            if(badge)base=base.withColor(0xffffff).withBold(false).withItalic(false).withObfuscated(false);
            Style style = base;
            boolean rainbow = false, tinted=false, joined=false;
            Style font=badge?base.withFont(PackGlyphs.FONT):base;
            if(badge && row==1){
                out.accept(0,font,PackGlyphs.letter(1,PackGlyphs.LEFT));
                out.accept(0,font,PackGlyphs.TREE_JOIN);
            }
            int column=0;
            for (int i=0;i<s.length();) {
                int cp = s.codePointAt(i);
                i += Character.charCount(cp);
                if ((cp=='&' || cp=='§') && i<s.length()) {
                    char c = Character.toLowerCase(s.charAt(i));
                    if (c=='z') { rainbow = true; tinted=true; i++; continue; }
                    var fmt = ChatFormatting.getByCode(c);
                    if (fmt != null) {
                        if (fmt == ChatFormatting.RESET || "0123456789abcdef".indexOf(c)>=0) {
                            rainbow = false;
                            tinted=fmt!=ChatFormatting.RESET;
                        }
                        style = fmt == ChatFormatting.RESET ? base : style.applyLegacyFormat(fmt);
                        i++;
                        continue;
                    }
                    if (c==cp) i++;
                }
                Style paint=rainbow ? style.withColor(spectrum[phase]) : style;
                int letter=badge?PackGlyphs.ABC.indexOf(cp):-1;
                if(letter>=0){
                    if(joined)out.accept(0,font,PackGlyphs.JOIN);
                    int palette=row==1 && column%3==1?PackGlyphs.LOOKS.size():row;
                    out.accept(0,paint.withFont(PackGlyphs.FONT),PackGlyphs.letter(tinted?0:palette,letter));
                }else out.accept(0,paint,cp);
                joined=letter>=0;
                column++;
                phase = (phase+16)%240;
            }
            if(badge && row==1){
                out.accept(0,font,PackGlyphs.TREE_JOIN);
                out.accept(0,font,PackGlyphs.letter(1,PackGlyphs.RIGHT));
            }
        }
        public boolean accept(net.minecraft.util.FormattedCharSink sink) {
            for (int i=0;i<out.text.length();) {
                int cp = out.text.codePointAt(i);
                if (!sink.accept(i,out.styles[i],cp)) return false;
                i += Character.charCount(cp);
            }
            return true;
        }
    }
}
