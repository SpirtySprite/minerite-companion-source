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
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){FrontTheme.background(g,minecraft.level!=null);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){FrontTheme.text(g,"Autres options",layout.x()+12,layout.y()+12,1.2f,FrontTheme.TEXT,true);super.extractRenderState(g,mx,my,dt);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return minecraft.level!=null;}
}
