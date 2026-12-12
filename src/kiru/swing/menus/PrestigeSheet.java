package kiru.swing.menus;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import kiru.swing.hud.UiTheme;
import kiru.swing.ui.LoreSections;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.ui.ScrollChrome;
import kiru.swing.ui.SmoothScroll;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;

/** A readable view of the server's own prestige lore, including lines this client does not recognize. */
final class PrestigeSheet {
    private final SmoothScroll scroll=new SmoothScroll();
    private int measuredWidth=-1,columnDivider=-1,contentHeight;
    private record Rank(int slot,Item item,String name){}
    enum Section {
        ALL("Tout"),PRICE("Prix"),REQUIREMENTS("Conditions"),EFFECTS("Effets");
        final String label;
        Section(String label){this.label=label;}
    }
    interface Tab {void draw(Section section,int x,int y,int width,boolean active);}
    private static final class Place {
        final Rank rank;
        Section section=Section.ALL;
        final EnumMap<Section,Double> positions=new EnumMap<>(Section.class);
        Place(Rank rank){this.rank=rank;}
    }
    private final HashMap<Integer,Place> places=new HashMap<>();
    private record Preview(ItemLore lore,Component price){}
    private final HashMap<Integer,Preview> previews=new HashMap<>();
    private Place place=new Place(null);
    private Section measuredSection;
    private List<Section> sections=List.of(Section.ALL);
    private boolean restoring;
    private List<Component> measuredLore=List.of();
    private String headerStatus="";
    private net.minecraft.locale.Language language;
    private final List<Row> rows=new ArrayList<>();
    private record Row(FormattedCharSequence text,int x,int y,boolean heading,double progress,int checkColor,int width){}

    private void remember(){
        if(!restoring&&scroll.max()>0)place.positions.put(place.section,scroll.target()/scroll.max());
    }
    void select(Slot slot){
        Rank next=slot==null?null:new Rank(slot.index,slot.getItem().getItem(),slot.getItem().getHoverName().getString());
        if(java.util.Objects.equals(place.rank,next))return;
        remember();
        place=next==null?new Place(null):places.get(next.slot());
        if(place==null||!java.util.Objects.equals(place.rank,next)){
            place=new Place(next);
            places.put(next.slot(),place);
        }
        restoring=true;
    }
    void section(Section next){
        if(place.section==next||!sections.contains(next))return;
        kiru.swing.ui.MenuTransitions.contentChanged(net.minecraft.client.Minecraft.getInstance().gui.screen());
        remember();place.section=next;restoring=true;
    }
    boolean cycle(){
        if(place.rank==null||sections.size()<2)return false;
        section(sections.get((sections.indexOf(place.section)+1)%sections.size()));return true;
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
    private static Section group(String heading){
        if(changes(heading))return Section.EFFECTS;
        return switch(heading){
            case "conditions","requirements","prerequisites","prerequis" -> Section.REQUIREMENTS;
            case "prix","price","cout","cost" -> Section.PRICE;
            default -> null;
        };
    }
    private static Section inlineGroup(String field){
        int colon=field.indexOf(':');
        if(colon<0)colon=field.indexOf('：');
        return colon<=0?null:group(field.substring(0,colon).strip());
    }
    Component pricePreview(Slot slot){
        var lore=slot.getItem().getOrDefault(DataComponents.LORE,ItemLore.EMPTY);
        var cached=previews.get(slot.index);
        if(cached!=null&&cached.lore().equals(lore))return cached.price();
        boolean inPrice=false;
        Component price=null;
        for(var line:lore.lines()){
            String field=heading(line);
            if(field.isEmpty())continue;
            Section heading=group(field);
            if(heading!=null){inPrice=heading==Section.PRICE;continue;}
            if(inlineGroup(field)==Section.PRICE||inPrice){price=line;break;}
        }
        previews.put(slot.index,new Preview(lore,price));
        return price;
    }
    private static int checkColor(String text){
        String check=text.stripLeading();
        if(check.isEmpty())return 0;
        return switch(check.codePointAt(0)){
            case '✓','✔','✅' -> 0xff70cba6;
            case '✗','✘','✖','❌' -> 0xffefb37a;
            default -> 0;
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

    void draw(GuiGraphicsExtractor g,Font font,List<Component> lore,String status,int x,int y,int width,int height,int tabsY,Tab tab){
        var currentLanguage=net.minecraft.locale.Language.getInstance();
        if(restoring||measuredWidth!=width||measuredSection!=place.section||language!=currentLanguage||!headerStatus.equals(status)||!measuredLore.equals(lore)){
            remember();restoring=true;
            measuredWidth=width;language=currentLanguage;measuredLore=List.copyOf(lore);headerStatus=status;
            var groups=EnumSet.of(Section.ALL);
            for(var line:lore){
                String field=heading(line);
                var section=group(field);
                if(section==null)section=inlineGroup(field);
                if(section!=null)groups.add(section);
            }
            sections=List.copyOf(groups);
            if(!groups.contains(place.section))place.section=Section.ALL;
            measuredSection=place.section;
            if(!status.isEmpty()){
                var body=new ArrayList<>(lore);
                for(int i=body.size()-1;i>=0;i--)if(body.get(i).getString().equals(status)){body.remove(i);break;}
                lore=body;
            }
            if(place.section!=Section.ALL){
                var body=new ArrayList<Component>();
                Section current=null;
                for(var line:lore){
                    String field=heading(line);
                    Section heading=group(field);
                    Section inline=inlineGroup(field);
                    if(heading!=null)current=heading;
                    if((inline==null?current:inline)==place.section)body.add(line);
                }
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
        if(sections.size()>1){
            int left=x-12;
            for(var section:sections){
                int buttonWidth=Math.min((width-3*(sections.size()-1))/sections.size(),font.width(RpgSurfaces.clientComponent(Component.literal(section.label)))+16);
                tab.draw(section,left,tabsY,buttonWidth,section==place.section);left+=buttonWidth+3;
            }
        }
        double previousMax=scroll.max();
        if(previousMax!=Math.max(0,contentHeight-height))remember();
        scroll.range(contentHeight,height);
        if(restoring||scroll.max()!=previousMax){
            scroll.snap(place.positions.getOrDefault(place.section,0d)*scroll.max());
            restoring=false;
        }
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
            if(row.checkColor!=0){
                g.fill(rx,ry-1,rx+row.width,ry+font.lineHeight+2,UiTheme.alpha(row.checkColor,.08f));
                g.fill(rx,ry-1,rx+2,ry+font.lineHeight+2,row.checkColor);
                rx+=6;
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
            boolean heading=group(field)!=null;
            boolean playerRank=field.startsWith("ton prestige")||field.startsWith("votre prestige")||field.startsWith("your prestige")||field.startsWith("prestige actuel");
            double progress=playerRank?LoreSections.progress(field).orElse(-1):-1;
            if(heading&&y>0)y+=6;
            int mark=checkColor(line.getString());
            var wrapped=font.split(RpgSurfaces.clientComponent(line),width-(heading?7:mark!=0?6:0));
            for(int i=0;i<wrapped.size();i++){
                rows.add(new Row(wrapped.get(i),x,y,heading,i+1==wrapped.size()?progress:-1,mark,width));
                y+=font.lineHeight+4;
            }
            if(progress>=0)y+=6;
            if(heading)y+=2;
        }
        return y;
    }
}
