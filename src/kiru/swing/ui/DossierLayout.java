package kiru.swing.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class DossierLayout {
    public record Source(int index,String text,int width,int height){}
    public record Row(int index,int x,int y,int width,int height,LoreSections.Kind kind){}
    public record Label(int x,int y){}
    public record Plan(int width,int height,List<Row> rows,List<Label> enchantLabels,int objectives,int completed,boolean showcase){}
    private static final Pattern ENCHANTMENT=Pattern.compile("[\\p{L}][\\p{L} ’'\\-]+?\\s+[IVXLCDM]{1,8}");
    private static final Pattern OBJECTIVE=Pattern.compile("^[✓✔✗✘✕✖×].*");
    public static boolean enchantment(String text){return ENCHANTMENT.matcher(clean(text)).matches();}
    private static String clean(String text){return text==null?"":text.replaceAll("§.","").strip();}
    public static Plan arrange(List<Source> source,int minimumWidth){
        if(source.isEmpty())return new Plan(Math.max(180,minimumWidth),32,List.of(),List.of(),0,0,false);
        boolean showcase=source.size()>2&&enchantment(source.get(1).text())&&enchantment(source.get(2).text());
        int width=Math.max(showcase?360:minimumWidth,(int)Math.ceil(source.getFirst().width()*1.25)+(showcase?40:108));
        for(int i=1;i<source.size();i++)width=Math.max(width,source.get(i).width()+36);
        var rows=new ArrayList<Row>();var labels=new ArrayList<Label>();int y=74,objectives=0,completed=0;
        rows.add(new Row(source.getFirst().index(),showcase?18:88,32,width-(showcase?36:104),source.getFirst().height(),LoreSections.Kind.HEADING));
        for(int i=1;i<source.size();){
            var line=source.get(i);String text=clean(line.text());
            if(enchantment(text)){
                int end=i+1;while(end<source.size()&&enchantment(source.get(end).text()))end++;
                if(end-i>=2){
                    boolean feature=showcase&&i==1;
                    labels.add(new Label(feature?154:18,feature?58:y));y=feature?77:y+17;
                    int column=feature?width-172:(width-46)/2;
                    for(int k=i;k<end;k++){
                        var entry=source.get(k);
                        rows.add(new Row(entry.index(),feature?154:18+(k-i)%2*(column+10),y+(feature?k-i:(k-i)/2)*16,column,14,LoreSections.Kind.ENCHANTMENT));
                    }
                    y=feature?Math.max(178,y+(end-i)*16+8):y+((end-i+1)/2)*16+8;i=end;continue;
                }
            }
            var kind=LoreSections.classify(text);
            if(kind==LoreSections.Kind.SEPARATOR){rows.add(new Row(line.index(),18,y,width-36,3,kind));y+=3;i++;continue;}
            int height=Math.max(12,line.height()+2);
            if(kind==LoreSections.Kind.STAT)height=Math.max(26,line.height()+12);
            if(kind==LoreSections.Kind.HEADING||kind==LoreSections.Kind.REQUIREMENT){y+=5;height+=4;}
            if(kind==LoreSections.Kind.ACTION){y+=5;height+=5;}
            rows.add(new Row(line.index(),18,y,width-36,height,kind));y+=height;
            if(OBJECTIVE.matcher(text).matches()){objectives++;if(text.startsWith("✓")||text.startsWith("✔"))completed++;}
            i++;
        }
        return new Plan(width,y+15,List.copyOf(rows),List.copyOf(labels),objectives,completed,showcase);
    }
    private DossierLayout(){}
}
