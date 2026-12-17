package kiru.swing.modules;

import java.util.*;
import net.minecraft.network.chat.Component;
import java.util.regex.*;

final class RadarBook {
    record Find(String name,String rarity,int count,int color,String raw,Component styled){}
    record Scan(int x,int z,long time,String header,List<Find> items){
        int total(){return items.stream().mapToInt(Find::count).sum();}
    }
    private static final Pattern HEADER=Pattern.compile("^\\[Radar] Chunk (-?\\d{1,7}),\\s*(-?\\d{1,7})\\s*:\\s*(\\d{1,2}) type.*",Pattern.CASE_INSENSITIVE);
    private static final Pattern ITEM=Pattern.compile("^-\\s*(.+?)\\s*▸\\s*(\\S.*?)\\s*[x×](\\d{1,7})$");
    private static final String[] LABELS={"Légendaire","Ultime","Antique","Mythique","Ancestral","Primordial","Astral","Céleste","Divin","Spectral","Pulsar","Void"};
    private static final int[] COLORS={0xfff1de42,0xffffa52d,0xffffdd9b,0xffdc64ff,0xffff608e,0xff88e4ff,0xff809bff,0xff50f5ff,0xffffa5cd};
    private final Map<Long,Scan> scans=new LinkedHashMap<>();
    private final List<Find> pending=new ArrayList<>();
    private int x,z,left;
    private long start;
    private String title;
    private static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
    Scan get(int x,int z){return scans.get(key(x,z));}
    java.util.function.Consumer<Scan> onScan;
    Collection<Scan> all(){return scans.values();}
    void restore(Scan scan){
        if(scans.size()<2048)scans.putIfAbsent(key(scan.x(),scan.z()),scan);
    }
    void clear(){scans.clear();left=0;pending.clear();}
    void receive(String message,long now){receive(message,now,null);}
    void receive(String message,long now,Component styled){
        for(String line:message.split("\\R")){
            String s=line.replaceAll("§.","").strip();
            var header=HEADER.matcher(s);
            if(header.matches()){
                title=s;
                x=Integer.parseInt(header.group(1));z=Integer.parseInt(header.group(2));
                left=Integer.parseInt(header.group(3));start=now;pending.clear();
                if(left==0)commit();
            }else if(left>0 && now-start<3000){
                var item=ITEM.matcher(s);
                if(!item.matches())continue;
                String label=item.group(2).strip();
                int tier=label.codePointAt(0)-0xa590;
                if(tier>=0 && tier<LABELS.length && label.length()==1)label=LABELS[tier];
                else {
                    tier=-1;
                    label=switch(label){
                        case "ꖊ"->"Commun";case "ꖋ"->"Peu commun";case "ꖌ"->"Rare";case "ꖍ"->"Super rare";
                        case "ꖎ"->"Épique";case "ꖏ"->"Élite";case "ꘂ"->"Transcendant";case "ꘔ"->"Noël";
                        case "ꗪ"->"Automne";case "ꗛ"->"Halloween";default->label;
                    };
                }
                pending.add(new Find(item.group(1),label,Integer.parseInt(item.group(3)),tier>=0&&tier<COLORS.length?COLORS[tier]:0xffabceff,s,styled!=null && line.equals(message)?styled.copy():null));
                if(--left==0)commit();
            }
        }
    }
    private void commit(){
        long k=key(x,z);
        scans.remove(k);
        scans.put(k,new Scan(x,z,start,title,List.copyOf(pending)));
        if(scans.size()>2048)scans.remove(scans.keySet().iterator().next());
        if(onScan!=null)onScan.accept(scans.get(k));
    }
}
