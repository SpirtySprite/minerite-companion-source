package kiru.swing.web;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import kiru.swing.front.FrontButton;

public final class FrontWeb {
    public static void attach(Screen screen,boolean pause,List<AbstractButton> main,List<AbstractButton> more,AbstractButton options,AbstractButton exit){
        var buttons=new ArrayList<>(main);if(options!=null)buttons.add(options);if(exit!=null)buttons.add(exit);
        WebUi.attach(screen,()->{var model=WebUi.page(pause?"pause":"home",pause?"Un instant de pause.":"Une nouvelle session commence.",pause?"Retrouvez votre partie quand vous le souhaitez.":"Vos modules, votre interface, votre façon de jouer.");model.addProperty("username",Minecraft.getInstance().getUser().getName());var actions=new com.google.gson.JsonArray();for(int i=0;i<main.size();i++){var b=buttons.get(i);actions.add(WebUi.object("id","native:"+i,"label",FrontButton.label(b),"disabled",!b.active,"primary",i==0));}model.add("actions",actions);var footer=new com.google.gson.JsonArray();for(String[] item:new String[][]{{"modules","Modules"},{"clicker","Mine de poche"},{"wiki","Wiki Minerite"},{"settings","Personnaliser"},{"wardrobe","Garde-robe"}})footer.add(WebUi.object("id",item[0],"label",item[1]));if(options!=null)footer.add(WebUi.object("id","native:"+buttons.indexOf(options),"label","Options"));footer.add(WebUi.object("id","more","label","Autres options"));if(exit!=null)footer.add(WebUi.object("id","native:"+buttons.indexOf(exit),"label",FrontButton.label(exit)));model.add("footer",footer);return model;},(id,value)->{
            var client=Minecraft.getInstance();if(id.startsWith("native:")){int index=Integer.parseInt(id.substring(7));if(index>=0&&index<buttons.size()&&buttons.get(index).active)buttons.get(index).onPress(new net.minecraft.client.input.MouseButtonEvent(0,0,new net.minecraft.client.input.MouseButtonInfo(0,0)));return;}
            switch(id){case "clicker"->kiru.swing.clicker.ClickerRuntime.open(screen);case "more"->client.gui.setScreen(new kiru.swing.front.FrontActionsScreen(screen,more));case "modules"->client.gui.setScreen(new kiru.swing.modules.HubScreen());case "wiki"->kiru.swing.wiki.WikiBrowserScreen.open(screen);case "settings"->client.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(screen));case "wardrobe"->client.gui.setScreen(new kiru.swing.modules.CosmeticsScreen());default->{}}
        });
    }
    private FrontWeb(){}
}
