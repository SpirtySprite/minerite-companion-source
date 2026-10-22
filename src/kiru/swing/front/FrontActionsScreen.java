package kiru.swing.front;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;


public final class FrontActionsScreen extends Screen {
    private final Screen parent;
    private final List<AbstractButton> actions;
    private FrontGeometry.Menu layout;
    public FrontActionsScreen(Screen parent,List<AbstractButton> actions){super(Component.literal("Autres options"));this.parent=parent;this.actions=List.copyOf(actions);}
    @Override protected void init(){
        layout=FrontGeometry.menu(width,height,actions.size()+1);
        var back=net.minecraft.client.gui.components.Button.builder(Component.literal("Retour"),b->onClose()).build();
        addRenderableWidget(new FrontButton(layout.buttonX(0),layout.buttonY(0),layout.buttonWidth(0),layout.buttonHeight(0),back,true));
        for(int i=0;i<actions.size();i++)addRenderableWidget(new FrontButton(layout.buttonX(i+1),layout.buttonY(i+1),layout.buttonWidth(i+1),layout.buttonHeight(i+1),actions.get(i),false));
        kiru.swing.web.WebUi.attach(this,()->{var model=kiru.swing.web.WebUi.page("settings","Autres options","Les options de Minecraft");var rows=new com.google.gson.JsonArray();for(int i=0;i<actions.size();i++){var button=actions.get(i);String label=FrontButton.label(button);if(label.startsWith("Copyright"))continue;rows.add(kiru.swing.web.WebUi.object("id","native:"+i,"type","action","label",label,"help","","value","Ouvrir","disabled",!button.active));}model.add("rows",rows);model.addProperty("section","Minecraft");var footer=new com.google.gson.JsonArray();footer.add(kiru.swing.web.WebUi.object("id","back","label","Retour"));model.add("footer",footer);return model;},(id,value)->{if(id.equals("back")){onClose();return;}if(id.startsWith("native:")){int index=Integer.parseInt(id.substring(7));if(index>=0&&index<actions.size()&&actions.get(index).active)actions.get(index).onPress(new net.minecraft.client.input.MouseButtonEvent(0,0,new net.minecraft.client.input.MouseButtonInfo(0,0)));}});
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){FrontTheme.background(g,minecraft.level!=null);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){FrontTheme.text(g,"Autres options",layout.x()+12,layout.y()+12,1.2f,FrontTheme.TEXT,true);super.extractRenderState(g,mx,my,dt);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return minecraft.level!=null;}
}
