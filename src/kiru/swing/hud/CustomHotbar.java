package kiru.swing.hud;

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
        HotbarModels.begin(p.tickCount,lastPlayer!=p||lastFrame==0,mc.gui.overlay()!=null);
        if(lastPlayer!=p||lastFrame==0)selection=selected;
        selection=PlayUiGeometry.animate(selection,selected,(now-lastFrame)/1e9,s.hotbarAnimate);lastFrame=now;lastPlayer=p;
        g.pose().pushMatrix();drawing=true;
        try{
            g.pose().translate((g.guiWidth()-l.width()*scale)/2,y);g.pose().scale(scale,scale);
            int sx=(int)Math.round(l.start()+selection*l.step());
            HotbarPlate.submit(g,l,sx,off,s);
            for(int i=0;i<9;i++)draw.draw(g,l.slotX(i)+(l.slot()-16)/2,(l.slot()-16)/2,dt,p,p.getInventory().getItem(i),i+1);
            if(off){draw.draw(g,l.offhand()+(l.slot()-16)/2,(l.slot()-16)/2,dt,p,p.getOffhandItem(),10);}
            if(attack&&p.getAttackStrengthScale(0)<1){
                int ax=l.attack(),height=l.slot()-4;UiTheme.rounded(g,ax,2,4,height,UiTheme.alpha(UiTheme.LINE,.72f));
                int filled=(int)(height*p.getAttackStrengthScale(0));g.fill(ax,2+height-filled,ax+4,2+height,UiTheme.TEXT);
            }
        }finally{drawing=false;g.pose().popMatrix();}
        return true;
    }
}
