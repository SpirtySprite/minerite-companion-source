package kiru.swing.front;

import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

public final class FrontIconButton extends Button {
    private final String icon;
    private final AbstractButton original;
    public FrontIconButton(int x,int y,int size,String icon,String label,Runnable action){this(x,y,size,icon,Button.builder(Component.literal(label),b->action.run()).build());}
    public FrontIconButton(int x,int y,int size,String icon,AbstractButton original){
        super(x,y,size,size,Component.literal(FrontButton.label(original)),b->{},DEFAULT_NARRATION);
        this.original=original;this.icon=icon;active=original.active;
        setTooltip(Tooltip.create(getMessage()));
    }
    @Override public void onPress(InputWithModifiers event){if(original.active)original.onPress(event);}
    @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
        active=original.active;float hover=kiru.swing.ui.UiMotion.value(this,"hover",isHoveredOrFocused()&&active?1:0);
        UiTheme.rounded(g,getX(),getY(),getWidth(),getHeight(),UiTheme.mix(kiru.swing.ui.ClientSkin.PANEL,kiru.swing.ui.ClientSkin.RAISED,hover));
        int size=Math.min(15,getWidth()-12);UiTheme.icon(g,icon,getX()+(getWidth()-size)/2,getY()+(getHeight()-size)/2,size,active?UiTheme.mix(FrontTheme.MUTED,FrontTheme.TEXT,hover):kiru.swing.ui.ClientSkin.DISABLED);
        if(isFocused())g.outline(getX()-2,getY()-2,getWidth()+4,getHeight()+4,FrontTheme.MUTED);
    }
}
