package kiru.swing.hud;
import java.util.List;
import java.util.ArrayList;
import kiru.swing.modules.ModuleSettings;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.GuiMessage;

public final class ChatFeedRenderer {
    public static void draw(GuiGraphicsExtractor g,Font font,List<GuiMessage.Line> messages,int scroll,int limit,int lineHeight,int textWidth,float scale,int ticks,int mx,int my,boolean foreground){
        var settings=ModuleSettings.data.chatStyle;var lines=new ArrayList<ChatFeedRules.Line>();int occupied=0;
        for(int i=0;i<Math.min(limit,messages.size()-scroll);i++){
            var line=messages.get(i+scroll);ChatMotion.observe(line,ticks);float alpha=foreground?1:ChatVisualRules.fade(ticks-line.addedTime())*ChatMotion.incoming(line);
            lines.add(new ChatFeedRules.Line(line.parent(),font.width(line.content()),alpha));if(alpha>.00001f)occupied=i+1;
        }
        if(!foreground&&occupied==0)return;
        int bottom=(int)Math.floor((g.guiHeight()-40)/scale),frameWidth=textWidth+32;
        int bodyHeight=Math.max(foreground?24:0,occupied*lineHeight),header=foreground&&settings.header?30:0,top=bottom-bodyHeight-header-7;
        g.pose().pushMatrix();try{
            g.pose().scale(scale,scale);
            if(foreground){
                float opening=ChatMotion.controls();
                UiTheme.rounded(g,8,top+2,frameWidth,bodyHeight+header+12,UiTheme.alpha(0x60000000,(float)settings.opacity*opening));
                UiTheme.rounded(g,8,top,frameWidth,bodyHeight+header+11,UiTheme.alpha(0xFF121212,(float)settings.opacity*opening));
                if(header>0){
                    String heading=kiru.swing.i18n.FrenchUI.text(frameWidth<220?"Chat":"Conversation");
                    kiru.swing.i18n.FrenchUI.draw(g,font,heading,20,top+11,UiTheme.alpha(UiTheme.TEXT,opening),false);
                    String status=kiru.swing.i18n.FrenchUI.text(scroll>0?"Browsing history":"Live chat");
                    var badge=ChatVisualRules.header(frameWidth,font.width(heading),(int)Math.ceil(font.width(status)*.75));
                    if(badge.visible()){
                        UiTheme.rounded(g,badge.x(),top+8,badge.width(),16,UiTheme.alpha(0xFF292929,(float)settings.opacity*opening));
                        UiTheme.rounded(g,badge.x()+8,top+14,3,3,UiTheme.ACCENT);
                        UiTheme.title(g,font,status,badge.x()+17,top+13,.75f,UiTheme.alpha(UiTheme.MUTED,opening));
                    }
                    g.fill(20,top+31,frameWidth-4,top+32,UiTheme.alpha(UiTheme.LINE,(float)settings.opacity*opening));
                }
            }
            var cards=ChatFeedRules.cards(lines,textWidth+24,!foreground&&settings.compactClosed);
            if(settings.messageCards)for(var card:cards){
                int cy=card.top(bottom,lineHeight),ch=card.height(lineHeight);boolean hover=foreground&&settings.hoverHighlight&&mx/scale>=12&&mx/scale<12+card.width()&&my/scale>=cy&&my/scale<cy+ch;
                float alpha=card.alpha()*(float)settings.opacity;
                UiTheme.rounded(g,12,cy,card.width(),ch,UiTheme.alpha(hover?0xFF303030:foreground?0xFF202020:0xFF181818,alpha));
            }
            if(foreground&&occupied==0)UiTheme.title(g,font,"Messages appear here",20,bottom-16,.85f,UiTheme.MUTED);
        }finally{g.pose().popMatrix();}
    }
}
