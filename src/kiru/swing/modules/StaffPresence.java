package kiru.swing.modules;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/** All times are milliseconds. Elapsed time drives requests, wall time labels observations. */
public final class StaffPresence {
    public static final List<String> NAMES = List.of("Circowl", "WG_Jason", "PsyKoZonTop", "rnagol", "Yxo_0");
    private static final Pattern USERNAME=Pattern.compile("[a-zA-Z0-9_]{3,16}");
    public enum Addition { ADDED, DUPLICATE, INVALID }
    public enum Source { UNKNOWN, ROSTER, SUGGESTED }
    public record Observation(String name, Source source, boolean spectator, long first, long last) {}
    record Request(int id, int index, String name, String input) {
        boolean matches(int start, int length, String text) {
            if (name.equalsIgnoreCase(text)) return true;
            // Some Brigadier providers return just the suffix to append to the typed prefix.
            return start >= 5 && start <= input.length() && length == input.length()-start
                    && text.length() <= name.length()
                    && name.equalsIgnoreCase(input.substring(5, start) + text);
        }
    }

    private static final long TIMEOUT = 5_000L;
    private static final int LIMIT = 100;
    private static final long RETENTION = 7L * 24 * 60 * 60 * 1000;
    private List<String> names=List.of();
    private final TreeMap<String,Integer> indices=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private Observation[] current;
    private long[] due, expires;
    private final ArrayDeque<Observation> history = new ArrayDeque<>();
    private Request pending;
    private long deadline, nextRequest=Long.MIN_VALUE;
    private int sequence, cursor;
    private boolean changed;

    public StaffPresence() { this(List.of()); }
    StaffPresence(List<String> extras) {
        var all=new ArrayList<>(NAMES);
        all.addAll(cleanExtras(extras));
        configure(all);
    }
    static List<String> cleanExtras(List<String> extras) {
        if (extras==null || extras.isEmpty()) return List.of();
        var unique=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        unique.addAll(NAMES);
        var valid=new ArrayList<String>();
        for (String text:extras) {
            if (text==null) continue;
            String name=text.strip();
            if (USERNAME.matcher(name).matches() && unique.add(name)) valid.add(name);
        }
        return List.copyOf(valid);
    }
    List<String> names() { return names; }
    List<String> extras() { return names.subList(NAMES.size(),names.size()); }
    Addition add(String text) {
        String name=text==null?"":text.strip();
        if (!USERNAME.matcher(name).matches()) return Addition.INVALID;
        if (index(name)>=0) return Addition.DUPLICATE;
        var all=new ArrayList<>(names);
        all.add(name);
        configure(all);
        return Addition.ADDED;
    }
    boolean remove(String name) {
        int i=index(name);
        if (i<NAMES.size()) return false;
        update(i,Source.UNKNOWN,false,0);
        var all=new ArrayList<>(names);
        all.remove(i);
        configure(all);
        return true;
    }
    // Keep sessions and cooldowns by identity. A reply for an old row must never reach its successor.
    private void configure(List<String> all) {
        var next=new Observation[all.size()];
        long[] nextDue=new long[all.size()], nextExpiry=new long[all.size()];
        for (int i=0;i<all.size();i++) {
            String name=all.get(i);
            int previous=index(name);
            if (previous>=0) {
                next[i]=current[previous];
                nextDue[i]=due[previous];
                nextExpiry[i]=expires[previous];
            } else {
                long last=0;
                for (var item:history) if (name.equalsIgnoreCase(item.name())) last=Math.max(last,item.last());
                next[i]=new Observation(name,Source.UNKNOWN,false,0,last);
                nextDue[i]=Long.MIN_VALUE;
            }
        }
        String resume=names.isEmpty()?null:names.get(cursor);
        names=List.copyOf(all);
        indices.clear();
        for (int i=0;i<names.size();i++) indices.put(names.get(i),i);
        current=next;
        due=nextDue;
        expires=nextExpiry;
        cursor=Math.max(0,index(resume));
        pending=null;
    }
    static boolean minerite(String address) {
        if (address == null) return false;
        int port = address.indexOf(':');
        String host = (port < 0 ? address : address.substring(0,port)).toLowerCase(Locale.ROOT);
        if (host.endsWith(".")) host=host.substring(0,host.length()-1);
        return host.equals("minerite.fr") || host.endsWith(".minerite.fr");
    }
    int index(String name) {
        return name==null?-1:indices.getOrDefault(name,-1);
    }
    private Observation unknown(int index, long last) {
        return new Observation(names.get(index),Source.UNKNOWN,false,0,last);
    }
    public Observation get(int i) { return current[i]; }
    boolean takeChanges() { boolean dirty=changed; changed=false; return dirty; }

    private void update(int i, Source source, boolean spectator, long wall) {
        Observation before=current[i];
        if (before.source()==source && before.spectator()==spectator) {
            if (source!=Source.UNKNOWN && before.last()!=wall)
                current[i]=new Observation(before.name(),source,spectator,before.first(),Math.max(wall,before.last()));
            return;
        }
        if (before.source()!=Source.UNKNOWN) {
            history.addFirst(before);
            while (history.size()>LIMIT) history.removeLast();
            changed=true;
        }
        current[i]=source==Source.UNKNOWN ? unknown(i,before.last())
                : new Observation(names.get(i),source,spectator,wall,wall);
    }
    void roster(int i, boolean present, boolean spectator, long wall) {
        if (present) {
            if (pending!=null && pending.index()==i) pending=null;
            update(i,Source.ROSTER,spectator,wall);
        } else if (current[i].source()==Source.ROSTER) {
            update(i,Source.UNKNOWN,false,wall);
            due[i]=Long.MIN_VALUE;
        }
    }

    void reset() {
        for (int i=0;i<current.length;i++) {
            update(i,Source.UNKNOWN,false,0);
            due[i]=Long.MIN_VALUE;
        }
        cursor=0;
        pending=null;
        nextRequest=Long.MIN_VALUE;
    }
    void stopSuggestions() {
        pending=null;
        for (int i=0; i<current.length; i++) {
            if (current[i].source()==Source.SUGGESTED) update(i,Source.UNKNOWN,false,0);
            due[i]=Long.MIN_VALUE;
        }
    }
    // Share the original five-account budget across the list. Never catch up in bursts.
    Request poll(long now, int intervalSeconds, boolean canAsk) {
        if (pending!=null && now>=deadline) pending=null;
        int absent=0;
        for (int i=0;i<current.length;i++) {
            if (current[i].source()==Source.SUGGESTED && now>=expires[i]) update(i,Source.UNKNOWN,false,0);
            if (current[i].source()!=Source.ROSTER) absent++;
        }
        if (!canAsk || pending!=null || now<nextRequest) return null;
        long interval=Math.clamp(intervalSeconds,30,120)*1000L;
        long spacing=interval/NAMES.size();
        for (int n=0;n<current.length;n++) {
            int i=(cursor+n)%current.length;
            if (current[i].source()==Source.ROSTER || now<due[i]) continue;
            cursor=(i+1)%current.length;
            nextRequest=now+spacing;
            due[i]=now+Math.max(interval,absent*spacing);
            deadline=now+TIMEOUT;
            // Vanilla numbers chat completions from zero. Keep our IDs separate across reconnects.
            int id=0x56000000 | (++sequence & 0x00ffffff);
            String name=names.get(i);
            pending=new Request(id,i,name,"/msg "+name.substring(0,3));
            return pending;
        }
        return null;
    }
    Request pending(int id, long now) {
        return pending!=null && pending.id()==id && now<deadline ? pending : null;
    }
    void reply(int id, boolean found, long now, long wall) {
        var request=pending(id,now);
        if (request==null) return;
        pending=null;
        int i=request.index();
        if (current[i].source()==Source.ROSTER) return;
        expires[i]=due[i]+TIMEOUT;
        update(i,found?Source.SUGGESTED:Source.UNKNOWN,false,wall);
    }

    void restore(List<Observation> items,long wall) {
        for (var item:items) {
            if (history.size()>=LIMIT) break;
            if (item==null || item.source()==null || item.source()==Source.UNKNOWN || item.first()<=0
                    || item.first()>item.last() || item.last()>wall || item.last()<wall-RETENTION) continue;
            int i=index(item.name());
            if (item.name()==null || !USERNAME.matcher(item.name()).matches()) continue;
            // Removing a player stops future tracking. Existing history follows the normal retention policy.
            history.addLast(new Observation(i<0?item.name():names.get(i),item.source(),item.spectator()&&item.source()==Source.ROSTER,item.first(),item.last()));
            if (i>=0 && current[i].last()<item.last()) current[i]=unknown(i,item.last());
        }
    }
    public List<Observation> history(long wall) {
        var records=new ArrayList<Observation>();
        for (var item:history) if (item.last()>=wall-RETENTION) records.add(item);
        return records;
    }
    void clearHistory(long wall) {
        history.clear();
        for (int i=0;i<current.length;i++) {
            var o=current[i];
            current[i]=o.source()==Source.ROSTER?new Observation(o.name(),Source.ROSTER,o.spectator(),wall,wall):unknown(i,0);
        }
        changed=true;
    }
}
