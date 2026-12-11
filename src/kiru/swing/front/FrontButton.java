package kiru.swing.front;

import kiru.swing.hud.UiTheme;
import kiru.swing.i18n.FrenchUI;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;


public final class FrontButton extends Button {
    private final AbstractButton original;
    private final boolean primary;
    private final String label,icon;
    private final boolean danger;
    private float hover;
    private long frame;
    public static String key(AbstractButton button){return button.getMessage().getContents() instanceof TranslatableContents t?t.getKey():"";}
    public static String label(AbstractButton button){
        return switch(key(button)){
            case "menu.multiplayer"->"Multijoueur";case "menu.singleplayer"->"Jouer en solo";case "menu.online"->"Minecraft Realms";
            case "menu.returnToGame"->"Reprendre la partie";case "menu.options"->"Options";case "menu.quit"->"Quitter le jeu";
            case "menu.disconnect"->"Se déconnecter";case "menu.returnToMenu"->"Quitter la partie";
            case "gui.advancements"->"Progrès";case "gui.stats"->"Statistiques";
            default->FrenchUI.text(button.getMessage().getString());
        };
    }
    public FrontButton(int x,int y,int w,int h,AbstractButton original,boolean primary){
        super(x,y,w,h,Component.literal(label(original)),b->{},DEFAULT_NARRATION);
        this.original=original;this.primary=primary;this.label=label(original);active=original.active;
        danger=java.util.Set.of("menu.quit","menu.disconnect","menu.returnToMenu").contains(key(original));
        icon=label.equals("Réglages de "+kiru.swing.ui.ClientBrand.name())?"settings":switch(key(original)){case "menu.multiplayer"->"nav_users";case "menu.online"->"nav_globe";case "menu.options"->"settings";case "menu.quit","menu.disconnect","menu.returnToMenu"->"nav_door";case "gui.stats"->"session";case "gui.advancements"->"objectives";case "menu.singleplayer"->"nav_user";default->"nav_grid";};
        setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(label)));
    }
    @Override public void onPress(InputWithModifiers event){if(original.active)original.onPress(event);}
    @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
        active=original.active;String label=label(original);
        if(!getMessage().getString().equals(label)){setMessage(Component.literal(label));setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(label)));}
        long now=System.nanoTime();double elapsed=frame==0?0:(now-frame)/1e9;frame=now;
        if((!kiru.swing.ui.UiOptions.current.animations||!kiru.swing.ui.UiOptions.current.controlAnimations))hover=isHoveredOrFocused()&&active?1:0;else hover+=(float)(((isHoveredOrFocused()&&active?1:0)-hover)*(1-Math.exp(-Math.min(.1,elapsed)*kiru.swing.ui.UiMotion.hoverRate())));
        int x=getX(),y=getY(),w=getWidth(),h=getHeight();
        int base=primary?UiTheme.mix(kiru.swing.ui.ClientSkin.RAISED,kiru.swing.ui.ClientSkin.LINE,hover):UiTheme.mix(kiru.swing.ui.ClientSkin.PANEL,kiru.swing.ui.ClientSkin.RAISED,hover);
        FrontTheme.surface(g,x,y,w,h,active?base:kiru.swing.ui.ClientSkin.CANVAS);
        if(primary)UiTheme.rounded(g,x+10,y+h-1,w-20,1,UiTheme.alpha(UiTheme.ACCENT,.25f+hover*.3f));
        int ink=!active?UiTheme.MUTED:danger?FrontTheme.RED:FrontTheme.TEXT;
        int iconSize=h>=24?13:10;
        int naturalWidth=FrontTheme.width(label,primary);
        boolean showIcon=w>=naturalWidth+iconSize+28;
        int iconSpace=showIcon?iconSize+8:0;
        float scale=Math.min(1,Math.max(1,w-16-iconSpace)/(float)Math.max(1,naturalWidth));
        int textWidth=Math.round(naturalWidth*scale);
        int start=x+(w-textWidth-iconSpace)/2;
        if(showIcon)UiTheme.icon(g,icon,start,y+(h-iconSize)/2,iconSize,primary?ink:FrontTheme.MUTED);
        FrontTheme.text(g,label,start+iconSpace,y+(h-Math.round(10*scale))/2,scale,ink,primary);
        if(isFocused())g.outline(x-2,y-2,w+4,h+4,UiTheme.ACCENT);
    }
}
