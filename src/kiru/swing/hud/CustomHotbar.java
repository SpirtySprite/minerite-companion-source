package kiru.swing.hud;

import kiru.swing.ui.UiOptions;
import kiru.swing.ui.ClientSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class CustomHotbar {
    @FunctionalInterface public interface SlotDraw {void draw(GuiGraphicsExtractor g,int x,int y,DeltaTracker dt,Player player,ItemStack item,int seed);}
    public static boolean drawing;
    private static double selection=Double.NaN;
    private static long lastFrame;
    private static Player lastPlayer;
    public static boolean draw(GuiGraphicsExtractor g,DeltaTracker dt,SlotDraw draw){
        var mc=Minecraft.getInstance();var s=PlayUiSettings.get();
        if(HudLayout.settings.pvpOverlay||!kiru.swing.modules.RemoteModules.allowed("hotbar")||!s.hotbar||!(mc.getCameraEntity() instanceof Player p)){lastFrame=0;return false;}
        boolean off=s.hotbarOffhand&&!p.getOffhandItem().isEmpty();
        boolean left=p.getMainArm().getOpposite()==net.minecraft.world.entity.HumanoidArm.LEFT;
        boolean attack=mc.options.attackIndicator().get()==net.minecraft.client.AttackIndicatorStatus.HOTBAR;
        var l=PlayUiGeometry.hotbar(s.hotbarSize,s.hotbarGap,off,left,attack);
        float scale=Math.min(1,(g.guiWidth()-12f)/l.width());int y=g.guiHeight()-l.height()-2;
        long now=System.nanoTime();int selected=p.getInventory().getSelectedSlot();
        if(lastPlayer!=p||lastFrame==0)selection=selected;
        selection=PlayUiGeometry.animate(selection,selected,(now-lastFrame)/1e9,s.hotbarAnimate);lastFrame=now;lastPlayer=p;
        g.pose().pushMatrix();drawing=true;
        try{
            g.pose().translate((g.guiWidth()-l.width()*scale)/2,y);g.pose().scale(scale,scale);
            for(int i=0;i<9;i++)background(g,l.slotX(i),0,l.slot(),s);
            int sx=(int)Math.round(l.start()+selection*l.step());
            shape(g,sx,0,l.slot(),l.slot(),UiTheme.alpha(UiTheme.ACCENT,(float)Math.max(.35,s.hotbarOpacity)),s.hotbarRounded);
            shape(g,sx+1,1,l.slot()-2,l.slot()-2,UiTheme.alpha(ClientSkin.RAISED,(float)Math.max(.28,s.hotbarOpacity)),s.hotbarRounded);
            for(int i=0;i<9;i++)draw.draw(g,l.slotX(i)+(l.slot()-16)/2,(l.slot()-16)/2,dt,p,p.getInventory().getItem(i),i+1);
            if(off){background(g,l.offhand(),0,l.slot(),s);draw.draw(g,l.offhand()+(l.slot()-16)/2,(l.slot()-16)/2,dt,p,p.getOffhandItem(),10);}
            if(attack&&p.getAttackStrengthScale(0)<1){
                int ax=l.attack(),height=l.slot()-4;UiTheme.rounded(g,ax,2,4,height,UiTheme.alpha(UiTheme.LINE,.72f));
                int filled=(int)(height*p.getAttackStrengthScale(0));g.fill(ax,2+height-filled,ax+4,2+height,UiTheme.TEXT);
            }
        }finally{drawing=false;g.pose().popMatrix();}
        return true;
    }
    private static void background(GuiGraphicsExtractor g,int x,int y,int size,PlayUiSettings s){
        shape(g,x,y,size,size,UiTheme.alpha(UiTheme.LINE,(float)s.hotbarOpacity),s.hotbarRounded);
        shape(g,x+1,y+1,size-2,size-2,UiTheme.alpha(ClientSkin.CANVAS,(float)s.hotbarOpacity),s.hotbarRounded);
    }
    private static void shape(GuiGraphicsExtractor g,int x,int y,int w,int h,int color,boolean rounded){
        if(rounded)UiTheme.rounded(g,x,y,w,h,color);else g.fill(x,y,x+w,y+h,UiOptions.current.tint(color));
    }
}
