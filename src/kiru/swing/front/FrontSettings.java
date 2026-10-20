package kiru.swing.front;

import java.util.LinkedHashSet;
import java.util.Set;
import kiru.swing.modules.ModuleSettings;

public final class FrontSettings {
    public boolean enabled=true;
    public Set<String> favourites=new LinkedHashSet<>();
    public static FrontSettings get(){
        if(ModuleSettings.data.frontMenus==null)ModuleSettings.data.frontMenus=new FrontSettings();
        if(ModuleSettings.data.frontMenus.favourites==null)ModuleSettings.data.frontMenus.favourites=new LinkedHashSet<>();
        return ModuleSettings.data.frontMenus;
    }
    public static String address(String ip){
        String value=ip.strip().toLowerCase(java.util.Locale.ROOT);
        boolean explicitPort=value.indexOf(':')==value.lastIndexOf(':')||value.contains("]:");
        return explicitPort&&value.endsWith(":25565")?value.substring(0,value.length()-6):value;
    }
    public boolean favourite(String ip){return favourites.contains(address(ip));}
    public <T> java.util.List<T> favouritesFirst(java.util.List<T> servers,java.util.function.Function<T,String> address){
        return servers.stream().sorted(java.util.Comparator.comparingInt(s->favourite(address.apply(s))?0:1)).toList();
    }
    public void toggle(String ip){String key=address(ip);if(!favourites.remove(key))favourites.add(key);ModuleSettings.save();}
}
