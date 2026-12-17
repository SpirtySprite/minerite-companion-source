package kiru.swing.hud;

import com.google.common.collect.MapMaker;
import kiru.swing.ui.ClientSkin;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import kiru.swing.modules.ModuleSettings;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.GuiMessage;

public final class ChatFeedRenderer {
    // Wrapping creates new Line objects. Do not retain old messages or hash styled components.
    private static final Map<GuiMessage.Line,Integer> widths=new MapMaker().weakKeys().makeMap();
    private static Font measuredFont;
    public static void invalidateWidths(){if(measuredFont!=null){widths.clear();measuredFont=null;}}
    private static int width(Font font,GuiMessage.Line line){
        if(measuredFont!=font){widths.clear();measuredFont=font;}
        var cached=widths.get(line);
        if(cached!=null)return cached;
        int value=font.width(line.content());
        widths.put(line,value);
        return value;
    }

    public static void draw(GuiGraphicsExtractor g,Font font,List<GuiMessage.Line> messages,int scroll,int limit,int lineHeight,int textWidth,float scale,int ticks,int mx,int my,boolean foreground){
        var settings=ModuleSettings.data.chatStyle;
        int count=Math.min(limit,messages.size()-scroll),occupied=0;
        if(!foreground && count<=0)return;
        boolean compact=!foreground&&settings.compactClosed;
        ArrayList<ChatFeedRules.Line> lines=null;
        for(int i=0;i<count;i++){
            var line=messages.get(i+scroll);
            float alpha=foreground?1:ChatVisualRules.fade(ticks-line.addedTime());
            if(alpha<=.00001f)continue;
            ChatMotion.observe(line,ticks);
            if(!foreground)alpha*=ChatMotion.incoming(line);
            if(alpha<=.00001f)continue;
            occupied=i+1;
            if(!settings.messageCards)continue;
            if(lines==null)lines=new ArrayList<>(count);
            // Preserve row indices even for out-of-order and partially faded messages.
            while(lines.size()<i)lines.add(new ChatFeedRules.Line(messages.get(scroll+lines.size()).parent(),0,0));
            lines.add(new ChatFeedRules.Line(line.parent(),compact?width(font,line):0,alpha));
        }
        if(!foreground&&occupied==0)return;
        int bottom=(int)Math.floor((g.guiHeight()-40)/scale),frameWidth=textWidth+32;
        int bodyHeight=Math.max(foreground?24:0,occupied*lineHeight),header=foreground&&settings.header?30:0,top=bottom-bodyHeight-header-7;
        g.pose().pushMatrix();try{
            g.pose().scale(scale,scale);
            if(foreground){
                float opening=ChatMotion.controls();
                UiTheme.panel(g,8,top,frameWidth,bodyHeight+header+11,(float)settings.opacity*opening);
                if(header>0){
                    String heading=kiru.swing.i18n.FrenchUI.text(frameWidth<220?"Chat":"Conversation");
                    kiru.swing.i18n.FrenchUI.draw(g,font,heading,20,top+11,UiTheme.alpha(UiTheme.TEXT,opening),false);
                    String status=kiru.swing.i18n.FrenchUI.text(scroll>0?"Browsing history":"Live chat");
                    var badge=ChatVisualRules.header(frameWidth,font.width(heading),(int)Math.ceil(font.width(status)*.75));
                    if(badge.visible()){
                        UiTheme.rounded(g,badge.x(),top+8,badge.width(),16,UiTheme.alpha(ClientSkin.RAISED,(float)settings.opacity*opening));
                        UiTheme.rounded(g,badge.x()+8,top+14,3,3,UiTheme.ACCENT);
                        UiTheme.title(g,font,status,badge.x()+17,top+13,.75f,UiTheme.alpha(UiTheme.MUTED,opening));
                    }
                    g.fill(20,top+31,frameWidth-4,top+32,UiTheme.alpha(UiTheme.LINE,(float)settings.opacity*opening));
                }
            }
            if(lines!=null)for(var card:ChatFeedRules.cards(lines,textWidth+24,compact)){
                int cy=card.top(bottom,lineHeight),ch=card.height(lineHeight);boolean hover=foreground&&settings.hoverHighlight&&mx/scale>=12&&mx/scale<12+card.width()&&my/scale>=cy&&my/scale<cy+ch;
                float alpha=card.alpha()*(float)settings.opacity;
                UiTheme.rounded(g,12,cy,card.width(),ch,UiTheme.alpha(hover?ClientSkin.RAISED:foreground?ClientSkin.PANEL:ClientSkin.CANVAS,alpha));
            }
            if(foreground&&occupied==0)UiTheme.title(g,font,"Messages appear here",20,bottom-16,.85f,UiTheme.MUTED);
        }finally{g.pose().popMatrix();}
    }
}
