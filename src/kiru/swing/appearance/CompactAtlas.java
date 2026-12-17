package kiru.swing.appearance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.renderer.texture.Stitcher;

/** First-fit shelves for oversized item sheets. Coordinates are the outer edges of the padded sprites. */
public final class CompactAtlas {
    public static final int SIZE=8192;

    public record Placement<T>(T sprite,int x,int y) {}
    private static final class Shelf {
        int x;
        final int y,height;
        Shelf(int y,int height){this.y=y;this.height=height;}
    }

    /** Return no placements unless we can fit the entire atlas, preserving every pixel and gutter. */
    public static <T extends Stitcher.Entry> List<Placement<T>> pack(List<T> sprites,int padding) {
        if(padding<0||padding>=SIZE/2)return List.of();
        var ordered=new ArrayList<>(sprites);
        ordered.sort(Comparator.comparingInt(Stitcher.Entry::height).thenComparingInt(Stitcher.Entry::width).reversed());
        var shelves=new ArrayList<Shelf>();
        var result=new ArrayList<Placement<T>>(sprites.size());
        int bottom=0;
        for(var sprite:ordered){
            if(sprite.width()<=0||sprite.width()>SIZE-2*padding||sprite.height()<=0||sprite.height()>SIZE-2*padding)return List.of();
            int w=sprite.width()+2*padding,h=sprite.height()+2*padding;
            Shelf row=null;
            for(var shelf:shelves) {
                if(h<=shelf.height&&shelf.x+w<=SIZE){row=shelf;break;}
            }
            if(row==null){
                if(bottom+h>SIZE)return List.of();
                row=new Shelf(bottom,h);
                shelves.add(row);
                bottom+=h;
            }
            result.add(new Placement<>(sprite,row.x,row.y));
            row.x+=w;
        }
        return result;
    }

    private CompactAtlas(){}
}
