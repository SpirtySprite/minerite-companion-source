package kiru.swing.menus;

import java.util.*;


public final class AuctionPages<T> {
    private final Map<Integer,List<T>> pages=new LinkedHashMap<>();
    private int current,total=1,expected;
    private long deadline,nextRequest;
    private boolean stopped;
    public boolean accept(int page,int count,List<T> entries,long now){
        if(page<1||count<page||count>4096)return false;

        if(expected!=0&&page==current)return false;
        if(expected!=0&&page!=expected){stopped=true;expected=0;return false;}
        current=page;total=count;pages.keySet().removeIf(p->p>total);
        pages.put(page,List.copyOf(entries));expected=0;nextRequest=now+150_000_000L;
        return true;
    }
    public int direction(int destination,long now){
        if(expected!=0){if(now>deadline){expected=0;stopped=true;}return 0;}
        if(current==0||stopped||now<nextRequest)return 0;
        if(destination<0||destination>total){stopped=true;return 0;}
        if(destination==0){
            destination=pages.containsKey(1)?0:1;
            if(destination==0)for(int p=1;p<=total;p++)if(!pages.containsKey(p)){destination=p;break;}
        }
        return destination==0?0:Integer.compare(destination,current);
    }
    public void requested(int direction,long now){expected=current+direction;deadline=now+4_000_000_000L;}
    public void unavailable(){stopped=true;}
    public void interact(long now){nextRequest=Math.max(nextRequest,now+400_000_000L);}
    public void resume(){stopped=false;}
    public boolean waiting(){return expected!=0;}
    public boolean stopped(){return stopped;}
    public int current(){return current;}
    public int total(){return total;}
    public int loaded(){return pages.size();}
    public List<T> entries(){return pages.values().stream().flatMap(List::stream).toList();}
}
