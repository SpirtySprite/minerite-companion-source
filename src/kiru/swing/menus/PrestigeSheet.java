package kiru.swing.menus;

import java.util.ArrayList;
import java.util.List;
import kiru.swing.hud.UiTheme;
import kiru.swing.ui.LoreSections;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.ui.ScrollChrome;
import kiru.swing.ui.SmoothScroll;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A readable view of the server's own prestige lore, including lines this client does not recognize. */
final class PrestigeSheet {
    private final SmoothScroll scroll=new SmoothScroll();
    private int slot=-1,measuredWidth=-1,columnDivider=-1,contentHeight;
    private List<Component> measuredLore=List.of();
    private String headerStatus="";
    private net.minecraft.locale.Language language;
    private final List<Row> rows=new ArrayList<>();
    private record Row(FormattedCharSequence text,int x,int y,boolean heading,double progress){}

    void select(int next){
        if(slot!=next){slot=next;scroll.snap(0);}
    }
    void wheel(double amount){scroll.wheel(amount,14,System.nanoTime());}
    void edge(boolean end){scroll.target(end?scroll.max():0,System.nanoTime());}

    private static String heading(Component line){
        return MenuRules.normalize(line.getString()).replaceFirst("^[»›•·\\s]+","").replaceFirst("[:：]$","").strip();
    }
    private static boolean changes(String heading){
        return switch(heading){
            case "changements","changes","effets","effects","recompenses","rewards" -> true;
            default -> false;
        };
    }
    private static boolean headingLine(String heading){
        return changes(heading)||switch(heading){
            case "conditions","requirements","prerequisites","prerequis","prix","price","cout","cost" -> true;
            default -> false;
        };
    }

    record Status(Component text,boolean ready){}
    static Status status(List<Component> lore){
        for(int i=lore.size()-1;i>=0;i--){
            var line=lore.get(i);
            String key=heading(line).replaceFirst("[.!]$","");
            switch(key){
                case "il te manque encore quelque chose","conditions non remplies","requirements not met" -> {return new Status(line,false);}
                case "toutes les conditions sont remplies","conditions remplies","requirements met" -> {return new Status(line,true);}
            }
        }
        return null;
    }

    void draw(GuiGraphicsExtractor g,Font font,List<Component> lore,String status,int x,int y,int width,int height){
        var currentLanguage=net.minecraft.locale.Language.getInstance();
        if(measuredWidth!=width||language!=currentLanguage||!headerStatus.equals(status)||!measuredLore.equals(lore)){
            measuredWidth=width;language=currentLanguage;measuredLore=List.copyOf(lore);headerStatus=status;
            if(!status.isEmpty()){
                var body=new ArrayList<>(lore);
                for(int i=body.size()-1;i>=0;i--)if(body.get(i).getString().equals(status)){body.remove(i);break;}
                lore=body;
            }
            int split=lore.size();
            if(width>=450){
                for(int i=1;i<lore.size();i++)if(changes(heading(lore.get(i)))){split=i;break;}
            }
            boolean columns=split<lore.size();
            int columnWidth=columns?(width-25)/2:width-8;
            columnDivider=columns?columnWidth+6:-1;
            rows.clear();
            contentHeight=measure(rows,font,lore.subList(0,split),0,columnWidth);
            if(columns)contentHeight=Math.max(contentHeight,measure(rows,font,lore.subList(split,lore.size()),columnWidth+16,columnWidth));
        }
        scroll.range(contentHeight,height);
        int offset=(int)Math.round(ScrollChrome.step(scroll));
        g.enableScissor(x,y,x+width,y+height);
        if(columnDivider>=0)g.fill(x+columnDivider,y,x+columnDivider+1,y+Math.min(height,contentHeight),UiOptions.current.line());
        for(var row:rows){
            int ry=y+row.y-offset,rx=x+row.x;
            if(ry+16<=y||ry>=y+height)continue;
            if(row.heading){
                g.fill(rx,ry,rx+2,ry+10,UiOptions.current.accentColor());
                rx+=7;
            }
            g.text(font,row.text,rx,ry,row.heading?UiTheme.TEXT:UiTheme.MUTED,false);
            if(row.progress>=0){
                int track=Math.min(116,width-12),filled=(int)Math.round(track*row.progress);
                UiTheme.roundedRaw(g,rx,ry+12,track,3,UiOptions.current.line(),1);
                if(filled>0)UiTheme.roundedRaw(g,rx,ry+12,filled,3,UiOptions.current.accentColor(),1);
            }
        }
        g.disableScissor();
        ScrollChrome.draw(g,scroll,x+width-2,y,height);
    }
    private static int measure(List<Row> rows,Font font,List<Component> lines,int x,int width){
        int y=0;
        for(var line:lines){
            if(line.getString().isBlank()){if(y>0)y+=4;continue;}
            String field=heading(line);
            boolean heading=headingLine(field);
            boolean playerRank=field.startsWith("ton prestige")||field.startsWith("votre prestige")||field.startsWith("your prestige")||field.startsWith("prestige actuel");
            double progress=playerRank?LoreSections.progress(field).orElse(-1):-1;
            if(heading&&y>0)y+=6;
            var wrapped=font.split(RpgSurfaces.clientComponent(line),width-(heading?7:0));
            for(int i=0;i<wrapped.size();i++){
                rows.add(new Row(wrapped.get(i),x,y,heading,i+1==wrapped.size()?progress:-1));
                y+=font.lineHeight+4;
            }
            if(progress>=0)y+=6;
            if(heading)y+=2;
        }
        return y;
    }
}
