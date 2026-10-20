package kiru.swing.hud;
import java.util.ArrayList;
import java.util.List;
 
public final class ChatFeedRules {
    public record Line(Object parent,int width,float alpha){}
    public record Card(int first,int last,int width,float alpha){
        public int top(int bottom,int lineHeight){return bottom-(last+1)*lineHeight+1;}
        public int height(int lineHeight){return (last-first+1)*lineHeight-2;}
    }
    public static List<Card> cards(List<Line> lines,int maximumWidth,boolean compact){
        var cards=new ArrayList<Card>();int i=0;
        while(i<lines.size()){
            int first=i,last=i,width=0;float alpha=0;Object parent=lines.get(i).parent();
            do{var line=lines.get(i);width=Math.max(width,line.width());alpha=Math.max(alpha,line.alpha());last=i++;}while(i<lines.size()&&lines.get(i).parent()==parent);
            if(alpha>.00001f)cards.add(new Card(first,last,compact?Math.min(maximumWidth,Math.max(Math.min(80,maximumWidth),width+24)):maximumWidth,alpha));
        }
        return cards;
    }
}
