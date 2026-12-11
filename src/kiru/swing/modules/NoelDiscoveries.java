package kiru.swing.modules;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;

/** Record each code immediately, and announce new days one at a time. */
public final class NoelDiscoveries {
    private final ArrayDeque<NoelHolograms.Found> pending=new ArrayDeque<>();
    public boolean record(Map<Integer,String> stored,List<NoelHolograms.Found> detected){
        boolean changed=false;
        for(var found:detected){
            if(found.code().isBlank())continue;
            String previous=stored.put(found.day(),found.code());
            if(!found.code().equals(previous))changed=true;
            if(previous==null||previous.isBlank())pending.addLast(found);
        }
        return changed;
    }
    public NoelHolograms.Found poll(){return pending.pollFirst();}
    public void clear(){pending.clear();}
}
