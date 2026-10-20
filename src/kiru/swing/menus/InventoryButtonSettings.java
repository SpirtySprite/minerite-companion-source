package kiru.swing.menus;

import java.util.*;
import kiru.swing.ui.SurfaceStyle;
import kiru.swing.ui.UiOptions;

 
public final class InventoryButtonSettings {
    public boolean enabled=true,snap=true;
    public int grid=4,active;
    public List<Profile> profiles=new ArrayList<>(List.of(defaultProfile()));
    public static final class Profile {
        public String name="Personnel";
        public List<Shortcut> buttons=new ArrayList<>();
        public Profile copy(String name){var result=new Profile();result.name=name;for(var b:buttons)result.buttons.add(b.copy());return result;}
    }
    public static final class Shortcut {
        public String label="Nouveau bouton",command="",icon="minecraft:paper",model="",modelData="",accent="";
        public int x=-42,y=0,size=24;
        public boolean enabled=true;
        public SurfaceStyle style=SurfaceStyle.SOLID;
        public UiOptions.Theme theme;
        public Shortcut copy(){var b=new Shortcut();b.label=label;b.command=command;b.icon=icon;b.model=model;b.modelData=modelData;b.accent=accent;b.x=x;b.y=y;b.size=size;b.enabled=enabled;b.style=style;b.theme=theme;return b;}
        public String clickCommand(int mouseButton,boolean carrying,boolean editing){return enabled&&mouseButton==0&&!carrying&&!editing?cleanCommand(command):"";}
        public void sanitize(){
            label=clean(label,48,"Bouton");command=cleanCommand(command);icon=identifier(icon,"minecraft:paper");model=identifier(model,"");
            accent=accent==null||accent.isBlank()?"":UiOptions.hex(accent,"D4D4D4");
            if(modelData==null||modelData.length()>8192)modelData="";
            x=Math.clamp(x,-4096,4096);y=Math.clamp(y,-4096,4096);size=Math.clamp(size,20,40);
            if(style==null||style==SurfaceStyle.INHERIT)style=SurfaceStyle.SOLID;
        }
    }
    public Profile profile(){return profiles.get(Math.clamp(active,0,profiles.size()-1));}
    public void sanitize(){
        grid=Math.clamp(grid,1,16);
        if(profiles==null)profiles=new ArrayList<>();profiles.removeIf(Objects::isNull);
        if(profiles.isEmpty())profiles.add(defaultProfile());
        if(profiles.size()>12)profiles=new ArrayList<>(profiles.subList(0,12));
        for(var p:profiles){p.name=clean(p.name,32,"Personnel");if(p.buttons==null)p.buttons=new ArrayList<>();p.buttons.removeIf(Objects::isNull);if(p.buttons.size()>32)p.buttons=new ArrayList<>(p.buttons.subList(0,32));p.buttons.forEach(Shortcut::sanitize);}
        active=Math.clamp(active,0,profiles.size()-1);
    }
    public static String cleanCommand(String value){
        if(value==null||value.codePoints().anyMatch(c->Character.isISOControl(c)||c==0xA7))return "";
        value=value.strip();while(value.startsWith("/"))value=value.substring(1);
        return value.length()>256?"":value.strip();
    }
    public static String identifier(String value,String fallback){return value!=null&&value.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")?value:fallback;}
    private static String clean(String value,int max,String fallback){if(value==null||value.isBlank())return fallback;return value.replaceAll("\\p{Cntrl}","").strip().substring(0,Math.min(max,value.replaceAll("\\p{Cntrl}","").strip().length()));}
    public static Profile defaultProfile(){
        var p=new Profile();p.name="Minerite";
        String[][] rows={{"Hôtel des ventes","ah","gold_ingot"},{"Vendre","sell","emerald"},{"Fabrication","craft","crafting_table"},{"Ender Chest","ec","ender_chest"},{"Améliorations","upgrades","anvil"},{"Prestiges","prestige","nether_star"}};
        for(int i=0;i<rows.length;i++){var b=new Shortcut();b.label=rows[i][0];b.command=rows[i][1];b.icon="minecraft:"+rows[i][2];b.y=i*28;p.buttons.add(b);}return p;
    }
}
