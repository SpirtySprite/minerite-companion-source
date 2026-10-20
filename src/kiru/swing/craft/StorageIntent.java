package kiru.swing.craft;

import java.util.Locale;

public final class StorageIntent {
    public enum Kind { NONE, ENDER, HELD_SHULKER }
    private Kind kind=Kind.NONE;
    private long expires;
    public void clear(){kind=Kind.NONE;expires=0;}
    public void request(Kind next,long now){kind=next;expires=now+10_000_000_000L;}
    public boolean matches(Kind expected,long now){return kind==expected&&kind!=Kind.NONE&&now<expires;}
    public void command(String command,boolean holdingShulker,long now){
        clear();String name=command.strip().toLowerCase(Locale.ROOT).replaceFirst("^/","").split("\\s+",2)[0];
        switch(name){case "ec","enderchest","echest"->request(Kind.ENDER,now);case "shulker","shulkers","sb"->{if(holdingShulker)request(Kind.HELD_SHULKER,now);}default->{}}
    }
}
