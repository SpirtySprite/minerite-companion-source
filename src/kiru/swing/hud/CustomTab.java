package kiru.swing.hud;

import kiru.swing.ui.ClientSkin;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

public final class CustomTab {
    public record Entry(String uuid,String account,Component display,PlayerInfo player){}
    public static TabAccess access(){return (TabAccess)Minecraft.getInstance().gui.hud.getTabList();}
    public static List<Entry> entries(TabAccess access){
        var overlay=Minecraft.getInstance().gui.hud.getTabList();
        return access.companion$players().stream().map(p->new Entry(p.getProfile().id().toString(),p.getProfile().name(),overlay.getNameForDisplay(p),p)).toList();
    }
    public static boolean draw(GuiGraphicsExtractor g,TabAccess access,Objective objective){
        if(!kiru.swing.modules.RemoteModules.allowed("tab")||!PlayUiSettings.get().tab)return false;
        var mc=Minecraft.getInstance();if(mc.gui.screen()!=null)return true;
        var players=entries(access);var s=PlayUiSettings.get();
        int head=s.tabHeader&&access.companion$header()!=null?29:0,foot=s.tabFooter&&access.companion$footer()!=null?26:0;
        var l=PlayUiGeometry.tab(g.guiWidth(),g.guiHeight(),players.size(),58+head,28+foot);
        UiTheme.panel(g,l.x(),l.y(),l.width(),l.height(),(float)s.tabOpacity);
        UiTheme.title(g,mc.font,"Joueurs",l.x()+14,l.y()+12,.9f,UiTheme.TEXT);

        UiTheme.title(g,mc.font,players.size()+" joueurs",l.x()+14,l.y()+30,.7f,UiTheme.MUTED);
        if(head>0)serverText(g,access.companion$header(),l.x()+14,l.y()+45,l.width()-28,25);
        int visible=Math.min(players.size(),l.capacity());
        for(int i=0;i<visible;i++)row(g,players.get(i),l.rowX(i),l.rowY(i),l.rowWidth(),false,objective);
        int fy=l.y()+l.height()-l.footer();
        UiTheme.title(g,mc.font,players.size()>visible?visible+" / "+players.size()+" affichés":"Liste du serveur",l.x()+14,fy+9,.65f,UiTheme.MUTED);
        if(foot>0)serverText(g,access.companion$footer(),l.x()+14,fy+25,l.width()-28,24);
        return true;
    }
    public static void row(GuiGraphicsExtractor g,Entry e,int x,int y,int width,boolean hovered,Objective objective){
        var mc=Minecraft.getInstance();var s=PlayUiSettings.get();
        UiTheme.rounded(g,x,y,width,23,UiTheme.alpha(hovered?ClientSkin.RAISED:ClientSkin.PANEL,(float)s.tabOpacity));
        if(e.player()!=null)PlayerFaceExtractor.extractRenderState(g,e.player().getSkin(),x+5,y+4,15);
        else {UiTheme.rounded(g,x+5,y+4,15,15,ClientSkin.RAISED);UiTheme.title(g,mc.font,"?",x+10,y+8,.7f,UiTheme.MUTED);}
        String ping=e.player()==null?"Hors ligne":s.tabPing?(e.player().getLatency()<0?"·":e.player().getLatency()+" ms"):"";
        int reserve=Math.max(22,(int)(mc.font.width(ping)*.55)+8),nameWidth=width-34-reserve;
        g.enableScissor(x+27,y+1,x+28+nameWidth,y+22);
        try{styled(g,e.display(),x+28,y+8,nameWidth,.8f);}finally{g.disableScissor();}
        UiTheme.title(g,mc.font,ping,x+width-6-(int)(mc.font.width(ping)*.55),y+9,.55f,UiTheme.MUTED);
        if(objective!=null&&e.player()!=null){
            var score=mc.level.getScoreboard().getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly(e.account()),objective);
            if(score!=null)UiTheme.title(g,mc.font,Integer.toString(score.value()),x+width-30,y+16,.45f,UiTheme.MUTED);
        }
    }
    public static void styled(GuiGraphicsExtractor g,Component text,int x,int y,int width,float max){
        if(width<1)return;var font=Minecraft.getInstance().font;float scale=Math.min(max,width/(float)Math.max(1,font.width(text)));
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);g.text(font,text,0,0,UiTheme.TEXT,false);g.pose().popMatrix();
    }
    private static void serverText(GuiGraphicsExtractor g,Component text,int x,int y,int width,int height){
        g.enableScissor(x,y,x+width,y+height);try{
            var font=Minecraft.getInstance().font;int line=0;
            for(var part:font.split(text,(int)(width/.65f))){if(line>=2)break;g.pose().pushMatrix();g.pose().translate(x,y+line*10);g.pose().scale(.65f,.65f);g.text(font,part,0,0,UiTheme.MUTED,false);g.pose().popMatrix();line++;}
        }finally{g.disableScissor();}
    }
}
