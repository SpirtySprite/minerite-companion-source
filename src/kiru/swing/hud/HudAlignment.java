package kiru.swing.hud;
import java.util.*;
public final class HudAlignment {
    public record Box(double x,double y,double w,double h){}
    public record Snap(double x,double y,Double vertical,Double horizontal,Double gap,Double verticalGap){}
    public static Snap snap(Box moving,List<Box> others,double width,double height,double distance){
        double x=Math.clamp(moving.x,0,Math.max(0,width-moving.w)),y=Math.clamp(moving.y,0,Math.max(0,height-moving.h));
        Double vx=null,hy=null,gap=null,verticalGap=null;double bestX=distance+.001,bestY=distance+.001;
        var anchors=new ArrayList<Box>(others);anchors.add(new Box(0,0,width,height));
        for(var other:anchors){
            for(double target:new double[]{other.x,other.x+other.w/2,other.x+other.w})for(double offset:new double[]{0,moving.w/2,moving.w}){
                double next=target-offset,d=Math.abs(next-x);if(next>=0&&next<=width-moving.w&&d<bestX){bestX=d;vx=target;}
            }
            for(double target:new double[]{other.y,other.y+other.h/2,other.y+other.h})for(double offset:new double[]{0,moving.h/2,moving.h}){
                double next=target-offset,d=Math.abs(next-y);if(next>=0&&next<=height-moving.h&&d<bestY){bestY=d;hy=target;}
            }
        }
        
        if(vx!=null){double best=Double.MAX_VALUE,nextX=x;for(double off:new double[]{0,moving.w/2,moving.w})if(Math.abs(vx-off-x)<best){best=Math.abs(vx-off-x);nextX=vx-off;}x=nextX;}
        if(hy!=null){double best=Double.MAX_VALUE,nextY=y;for(double off:new double[]{0,moving.h/2,moving.h})if(Math.abs(hy-off-y)<best){best=Math.abs(hy-off-y);nextY=hy-off;}y=nextY;}
        for(var left:others)for(var right:others){
            if(left==right||left.x+left.w>moving.x||right.x<moving.x+moving.w)continue;
            if(left.y+left.h<=moving.y||left.y>=moving.y+moving.h||right.y+right.h<=moving.y||right.y>=moving.y+moving.h)continue;
            double target=(left.x+left.w+right.x-moving.w)/2,d=Math.abs(target-moving.x);
            if(d<=distance&&d<=bestX){x=target;vx=null;gap=(right.x-left.x-left.w-moving.w)/2;bestX=d;}
        }
        for(var above:others)for(var below:others){
            if(above==below||above.y+above.h>moving.y||below.y<moving.y+moving.h)continue;
            if(above.x+above.w<=moving.x||above.x>=moving.x+moving.w||below.x+below.w<=moving.x||below.x>=moving.x+moving.w)continue;
            double target=(above.y+above.h+below.y-moving.h)/2,d=Math.abs(target-moving.y);
            if(d<=distance&&d<=bestY){y=target;hy=null;verticalGap=(below.y-above.y-above.h-moving.h)/2;bestY=d;}
        }
        return new Snap(Math.clamp(x,0,Math.max(0,width-moving.w)),Math.clamp(y,0,Math.max(0,height-moving.h)),vx,hy,gap,verticalGap);
    }
    public static Box align(Box b,double width,double height,int mode){return switch(mode){
        case 0->new Box(8,b.y,b.w,b.h);case 1->new Box((width-b.w)/2,b.y,b.w,b.h);case 2->new Box(width-b.w-8,b.y,b.w,b.h);
        case 3->new Box(b.x,8,b.w,b.h);case 4->new Box(b.x,(height-b.h)/2,b.w,b.h);default->new Box(b.x,height-b.h-8,b.w,b.h);
    };}
}
