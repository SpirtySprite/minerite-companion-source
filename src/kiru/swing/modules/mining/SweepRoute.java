package kiru.swing.modules.mining;

public final class SweepRoute {
    public static final int GALLERY_LENGTH = 1000;
    public static final int GALLERY_SPACING = 5;

    public enum Heading {
        NORTH(0,-1,180),EAST(1,0,-90),SOUTH(0,1,0),WEST(-1,0,90);
        public final int x,z;public final float yaw;
        Heading(int x,int z,float yaw){this.x=x;this.z=z;this.yaw=yaw;}
        public Heading opposite(){return values()[(ordinal()+2)%4];}
        public static Heading fromYaw(float yaw){int index=Math.floorMod(Math.round(yaw/90),4);return switch(index){case 0->SOUTH;case 1->WEST;case 2->NORTH;default->EAST;};}
    }
    private final double min,max;
    private Heading row,heading;
    private int lateral;
    private boolean shifting;
    private double shiftGoal;
    private int turns;
    private boolean galleries;
    private double rowStart,rowEnd;
    public SweepRoute(double border,double margin,double x,double z,float yaw){
        if(!Double.isFinite(border)||!Double.isFinite(margin)||border<=margin+2||margin<1)throw new IllegalArgumentException("Invalid mine bounds");
        min=-border+margin;max=border-margin;
        if(!inside(x,z))throw new IllegalArgumentException("Start outside mining area");
        row=Heading.fromYaw(yaw);heading=row;
        lateral=(row.x==0?x:z)>0?-1:1;
    }
    public boolean inside(double x,double z){return Double.isFinite(x)&&Double.isFinite(z)&&x>=min&&x<=max&&z>=min&&z<=max;}
    public Heading heading(){return heading;}
    public boolean shifting(){return shifting;}
    public int turns(){return turns;}
    public boolean galleries(){return galleries;}

    public static SweepRoute galleries(double border,double margin,double x,double z,float yaw){
        var route=new SweepRoute(border,margin,x,z,yaw);
        route.galleries=true;
        route.rowStart=route.along(x,z);
        route.rowEnd=route.rowStart+route.direction()*GALLERY_LENGTH;
        // The next lane is to the right of the initial heading, including after reversals.
        route.lateral=route.row.x==0?-route.row.z:route.row.x;
        route.shiftGoal=route.side(x,z);
        if(!route.validGoal(route.rowEnd)||!route.validGoal(route.shiftGoal+route.lateral*GALLERY_SPACING)){
            throw new IllegalArgumentException("The first gallery and connector must fit inside the mine");
        }
        return route;
    }

    private double along(double x,double z){return row.x==0?z:x;}
    private double side(double x,double z){return row.x==0?x:z;}
    private int direction(){return row.x==0?row.z:row.x;}
    private boolean validGoal(double coordinate){return coordinate>=min+.4&&coordinate<=max-.4;}

    public double galleryRemaining(double x,double z){
        if(shifting)return (shiftGoal-side(x,z))*lateral;
        return (rowEnd-along(x,z))*direction();
    }
    public boolean advance(double x,double z,int spacing){
        return advance(x,z,spacing,.8);
    }
    public boolean advance(double x,double z,int spacing,double anticipation){
        if(!inside(x,z))return false;
        if(galleries)return advanceGallery(x,z);
        if(shifting){
            double coordinate=row.x==0?x:z;
            if((shiftGoal-coordinate)*lateral<=.2){shifting=false;row=row.opposite();heading=row;turns++;}
            return true;
        }
        double coordinate=row.x==0?z:x;
        int sign=row.x==0?row.z:row.x;
        double remaining=sign>0?max-coordinate:coordinate-min;
        if(remaining>Math.max(.8,anticipation))return true;
        return shift(x,z,spacing);
    }
    private boolean advanceGallery(double x,double z){
        if(galleryRemaining(x,z)>.15)return true;
        if(shifting){
            shifting=false;
            double reachedEnd=rowEnd;
            rowEnd=rowStart;
            rowStart=reachedEnd;
            row=row.opposite();
            heading=row;
        }else{
            double next=shiftGoal+lateral*GALLERY_SPACING;
            if(!validGoal(next))return false;
            shiftGoal=next;
            heading=row.x==0?(lateral>0?Heading.EAST:Heading.WEST):(lateral>0?Heading.SOUTH:Heading.NORTH);
            shifting=true;
        }
        turns++;
        return true;
    }
    public boolean avoidObstacle(double x,double z,int spacing){
        if(galleries||!inside(x,z))return false;
        if(shifting)lateral=-lateral;
        return shift(x,z,spacing);
    }
    public boolean avoidObstacle(double x,double z,int spacing,Heading preferred){
        if(galleries||!inside(x,z)||preferred==null)return false;
        if(preferred==row||preferred==row.opposite()){row=preferred;heading=preferred;shifting=false;turns++;return true;}
        lateral=row.x==0?preferred.x:preferred.z;
        return shift(x,z,spacing);
    }
    private boolean shift(double x,double z,int spacing){
        double side=row.x==0?x:z;
        double next=side+lateral*Math.clamp(spacing,1,9);
        if(next<min+.4||next>max-.4){lateral=-lateral;next=side+lateral*Math.clamp(spacing,1,9);}
        shiftGoal=Math.clamp(next,min+.4,max-.4);
        heading=row.x==0?(lateral>0?Heading.EAST:Heading.WEST):(lateral>0?Heading.SOUTH:Heading.NORTH);
        shifting=true;turns++;return true;
    }
}
