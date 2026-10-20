package kiru.swing.menus;

import com.google.gson.Gson;
import java.util.*;
import kiru.swing.ui.*;
import static kiru.swing.menus.InventoryButtonGeometry.Box;

public final class InventoryButtonChecks {
    public static void main(String[] args){
        var gson=new Gson();var settings=gson.fromJson("{}",InventoryButtonSettings.class);settings.sanitize();
        require(settings.enabled&&settings.profile().buttons.size()==6,"Old configs lost shortcut defaults");
        var button=settings.profile().buttons.getFirst();button.command=" /ah search primordial ";button.icon="minecraft:paper";button.model="nexo:primordial_ingot";button.modelData="{\"floats\":[17.0]}";button.style=SurfaceStyle.GLASS;button.theme=UiOptions.Theme.AMETHYST;button.accent="AA55FF";button.x=98;button.y=-49;
        var duplicate=settings.profile().copy("Autre profil");duplicate.buttons.getFirst().x=500;
        require(button.x==98,"Profiles share mutable button positions");
        settings.profiles.add(duplicate);settings.active=1;
        var restored=gson.fromJson(gson.toJson(settings),InventoryButtonSettings.class);restored.sanitize();
        var original=restored.profiles.getFirst().buttons.getFirst();
        require(restored.active==1&&original.model.equals("nexo:primordial_ingot")&&original.modelData.contains("17.0")&&original.theme==UiOptions.Theme.AMETHYST&&original.style==SurfaceStyle.GLASS&&original.x==98&&original.y==-49&&original.accent.equals("AA55FF"),"Button appearance, position or active profile did not persist");
        require(original.clickCommand(0,false,false).equals("ah search primordial"),"Command arguments were not preserved");
        require(original.clickCommand(1,false,false).isEmpty()&&original.clickCommand(0,true,false).isEmpty()&&original.clickCommand(0,false,true).isEmpty(),"Right click, carried item or editor can execute a command");
        original.enabled=false;require(original.clickCommand(0,false,false).isEmpty(),"Hidden button executes a command");
        for(String value:Arrays.asList(null,"/","sell\nspawn","sell\rspawn","a\tb","\u00a7ah","x".repeat(257)))require(InventoryButtonSettings.cleanCommand(value).isEmpty(),"Malformed command retained");
        settings.active=999;settings.grid=0;button.size=999;button.style=null;button.accent="bad";settings.sanitize();
        require(settings.active==1&&settings.grid==1&&button.size==40&&button.style==SurfaceStyle.SOLID&&button.accent.equals("D4D4D4"),"Malformed shortcut settings were not bounded");
        settings.profiles=null;settings.sanitize();require(settings.profiles.size()==1,"Missing profiles did not recover");
        int layouts=0;
        for(int sw:new int[]{320,427,640,960,1280})for(int sh:new int[]{240,360,540,720})for(boolean sidebar:new boolean[]{false,true}){
            int left=(sw-176)/2,top=(sh-166)/2;
            var blocked=new ArrayList<Box>();blocked.add(new Box(left-12,top-33,200,208));if(sidebar)blocked.add(new Box(sw-86,6,80,sh-12));
            int shown=0;
            for(var b:InventoryButtonSettings.defaultProfile().buttons){
                var box=InventoryButtonGeometry.place(sw,sh,left,top,b,blocked);if(box==null)continue;
                require(box.x()>=4&&box.y()>=4&&box.x()+box.w()<=sw-4&&box.y()+box.h()<=sh-4,"Shortcut left viewport");
                require(blocked.stream().noneMatch(box::overlaps),"Shortcut covers slots, recipe controls or another button");blocked.add(box);shown++;
            }
            require(shown>0,"No shortcuts found available space");layouts++;
        }
        var edge=new InventoryButtonSettings.Shortcut();edge.x=-100;edge.y=-100;
        var below=InventoryButtonGeometry.place(320,240,24,37,edge,List.of(new Box(0,0,320,212)));
        require(below!=null&&below.y()>=212,"Narrow available edge strip was missed");
        require(InventoryButtonGeometry.snap(14,4)==16&&InventoryButtonGeometry.snap(-14,4)==-12,"Grid snapping inconsistent");
        System.out.println("INVENTORY_BUTTON_CHECKS_PASSED profiles, independent themes/styles, custom model data, click-only commands, grid and "+layouts+" collision-free layouts");
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
