package kiru.swing.modules;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Match original server names before any local display substitutions. */
public final class CrateKeys {
    public enum Kind {
        NOEL("Noël"), VOTE("Vote"), PETS("Pets"), PLUS("Pets Plus"), SKINS("Skins"), EVENTS("Events"),
        AUTOMNE("Automne"), BONBONS("Bonbons"), HALLOWEEN("Halloween"), TRANSCENDANT("Transcendant"),
        EPIQUE("Épique"), LEGENDAIRE("Légendaire"), MYTHIQUE("Mythique");
        public final String label;
        Kind(String label){this.label=label;}
    }
    private static final String SMALL="ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
    private static final Pattern FORMAT=Pattern.compile("(?i)§[a-f0-9klmnorx]|[\\p{M}\\p{Cf}]");
    private static final Pattern SPACE=Pattern.compile("[^a-z0-9+]+");
    private static final Pattern KEY=Pattern.compile("^(?:x?\\d+ )?(?:cles?|clefs?|keys?) (?:de |du |des |coffre )?(.+?)(?: x?\\d+)?$");
    private static final Pattern BOX=Pattern.compile("^(?:coffre|caisse|crate) (?:de |du |des )?(.+)$");
    private static final Map<String,Kind> names=Map.ofEntries(
        Map.entry("noel",Kind.NOEL),Map.entry("vote",Kind.VOTE),Map.entry("pets",Kind.PETS),
        Map.entry("pets plus",Kind.PLUS),Map.entry("pets+",Kind.PLUS),Map.entry("pets +",Kind.PLUS),
        Map.entry("skins",Kind.SKINS),Map.entry("skin",Kind.SKINS),Map.entry("events",Kind.EVENTS),
        Map.entry("event",Kind.EVENTS),Map.entry("automne",Kind.AUTOMNE),Map.entry("bonbons",Kind.BONBONS),
        Map.entry("halloween",Kind.HALLOWEEN),Map.entry("transcendant",Kind.TRANSCENDANT),
        Map.entry("epique",Kind.EPIQUE),Map.entry("legendaire",Kind.LEGENDAIRE),Map.entry("mythique",Kind.MYTHIQUE));

    static Kind parse(String raw,boolean key,Map<String,String> glyphs){
        if(raw.isBlank()||raw.length()>256)return null;
        String s=FORMAT.matcher(Normalizer.normalize(raw,Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
        var plain=new StringBuilder();
        for(int i=0;i<s.length();){
            int cp=s.codePointAt(i);i+=Character.charCount(cp);
            int small=SMALL.indexOf(cp);
            if(small>=0)plain.append((char)('a'+small));
            else if(cp<128)plain.append((char)cp);
            else {
                var file=glyphs.get(new String(Character.toChars(cp)));
                if(file!=null && (file.contains("/coffre")||file.contains("/rarities/"))){
                    String type=file.substring(file.lastIndexOf('/')+1).replaceFirst("^coffre","").replace("petsplus","pets plus");
                    if(!key && plain.toString().isBlank()) plain.append(" coffre ");
                    plain.append(' ').append(type).append(' ');
                }else plain.append(' ');
            }
        }
        String text=SPACE.matcher(plain).replaceAll(" ").strip();
        var match=(key?KEY:BOX).matcher(text);
        if(match.matches())return names.get(match.group(1));
        if(!key && (text.equals("events")||text.equals("event")||text.equals("noel")))return names.get(text);
        return null;
    }

    static final class Shortcut {
        private boolean held;
        boolean press(boolean clicked,boolean down){
            boolean fresh=clicked && !held;
            held=down;
            return fresh;
        }
    }

    static final class Startup {
        private int quiet;
        boolean ready(boolean busy){
            quiet=busy?0:quiet+1;
            return quiet>=3;
        }
    }

    static final class Timers {
        private final long[] until=new long[Kind.values().length];
        void start(int id,long now,int seconds){until[id]=now+seconds*1_000_000_000L;}
        boolean ready(int id,long now){return until[id]==0 || now-until[id]>=0;}
    }

    /** One outstanding request per type. Only observed inventory decreases count. */
    static final class Batch {
        final int[] remaining, before, deadline;
        int cursor, used, failed;
        Batch(int[] counts){
            remaining=counts.clone();
            deadline=new int[counts.length];
            before=new int[counts.length];
        }
        void sent(int id,int count,int tick,int animationSeconds){
            before[id]=count;
            deadline[id]=tick+animationSeconds*20+60;
            cursor=(id+1)%remaining.length;
        }
        void observe(int[] counts,int tick){
            for(int i=0;i<remaining.length;i++){
                if(deadline[i]>0 && counts[i]<before[i]){
                    used++;
                    remaining[i]--;
                    deadline[i]=0;
                }else if(deadline[i]>0 && tick>=deadline[i]){
                    deadline[i]=-1;
                    failed++;
                }
                remaining[i]=Math.min(remaining[i],counts[i]);
            }
        }
        boolean pending(){for(int time:deadline)if(time>0)return true;return false;}
        int left(){int sum=0;for(int n:remaining)sum+=n;return sum;}
        int next(int available){
            for(int j=0;j<remaining.length;j++){
                int i=(cursor+j)%remaining.length;
                if(remaining[i]>0 && deadline[i]==0 && (available&(1<<i))!=0)return i;
            }
            return -1;
        }
    }
    private CrateKeys(){}
}
