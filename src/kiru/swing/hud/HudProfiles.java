package kiru.swing.hud;

import java.util.ArrayList;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.web.WebUi;

/** The active profile lives in the editable HUD. Snapshot it only when switching. */
public final class HudProfiles {
    public static final class Entry {
        public String name;
        public HudEditHistory.Snapshot layout;
        public Entry(String name) { this.name=name; }
    }
    private static ArrayList<Entry> entries() {
        var data=ModuleSettings.data;
        if(data.hudProfiles==null)data.hudProfiles=new ArrayList<>();
        var list=data.hudProfiles;
        list.removeIf(e->e==null||e.name==null||e.name.isBlank());
        if(list.isEmpty())list.add(new Entry("Défaut"));
        data.activeHudProfile=Math.clamp(data.activeHudProfile,0,list.size()-1);
        return list;
    }
    public static void describe(com.google.gson.JsonObject model) {
        var profiles=new com.google.gson.JsonArray();
        var all=entries();
        for(int i=0;i<all.size();i++)profiles.add(WebUi.object("name",all.get(i).name,"active",i==ModuleSettings.data.activeHudProfile));
        model.add("hudProfiles",profiles);
    }
    public static boolean handle(String command,String value) {
        if(!command.startsWith("profile:"))return false;
        var list=entries();
        var data=ModuleSettings.data;
        var active=list.get(data.activeHudProfile);
        String name=value.strip().replaceAll("\\p{Cntrl}","").strip();
        if(command.equals("profile:new")){
            if(list.size()>=32||name.isEmpty()||name.length()>32)return true;
            active.layout=HudEditHistory.capture();
            list.add(new Entry(name));
            data.activeHudProfile=list.size()-1;
        }else{
            int index;
            try{index=Integer.parseInt(command.substring(command.lastIndexOf(':')+1));}
            catch(NumberFormatException ignored){return true;}
            if(index<0||index>=list.size())return true;
            var target=list.get(index);
            if(command.startsWith("profile:rename:")){
                if(name.isEmpty()||name.length()>32)return true;
                target.name=name;
            }else if(command.startsWith("profile:select:")&&index!=data.activeHudProfile){
                var layout=target.layout;
                if(layout==null||layout.rows()<3||layout.rows()>16)return true;
                for(var entry:layout.panels().entrySet()){
                    var p=entry.getValue();
                    if(!(p.scale()>=PanelLayout.MIN_SCALE&&p.scale()<=2.5&&p.x()>=0&&p.x()<=1&&p.y()>=0&&p.y()<=1&&p.opacity()>=0&&p.opacity()<=1))return true;
                }
                active.layout=HudEditHistory.capture();
                HudEditHistory.restore(layout);
                target.layout=null;
                data.activeHudProfile=index;
            }else return true;
        }
        ModuleSettings.save();
        return true;
    }
    private HudProfiles(){}
}
