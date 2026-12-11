package kiru.swing.modules;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Bounded memory of this world's 24 days, including entities that have unloaded. */
public final class NoelSightings {
    public record Marker(NoelHolograms.Found found,boolean remembered) {}
    private final Map<Integer,Marker> markers=new LinkedHashMap<>();
    public void update(List<NoelHolograms.Found> headers,List<NoelHolograms.Found> codes){
        markers.replaceAll((day,marker)->new Marker(marker.found(),true));
        for(var header:headers){
            var old=markers.get(header.day());
            String code=old==null?"":old.found().code();
            markers.put(header.day(),new Marker(new NoelHolograms.Found(header.day(),code,header.x(),header.y(),header.z()),false));
        }
        for(var found:codes)markers.put(found.day(),new Marker(found,false));
    }
    public List<Marker> markers(){return List.copyOf(markers.values());}
    public void clear(){markers.clear();}
}
