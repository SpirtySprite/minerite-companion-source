package kiru.swing.modules.mining;

import java.util.TreeMap;
import kiru.swing.modules.mining.SweepRoute.Heading;

public final class AdaptiveMiningController {
    public enum Passage { OPEN, EDGE, UNLOADED }
    @FunctionalInterface public interface Probe { Passage check(Heading direction,double distance); }
    private static final int WALL = 2;
    private static final class Lane { int negative,positive; }
    private final TreeMap<Integer,Lane> lanes = new TreeMap<>();
    private Heading row,side,heading;
    private int origin,goal;
    private boolean shifting,returning;
    private final java.util.EnumSet<Heading> blockedSides=java.util.EnumSet.noneOf(Heading.class);
    private long rowNumber;

    public void start(float yaw){
        row=Heading.fromYaw(yaw);
        side=Heading.values()[(row.ordinal()+1)%4];
        heading=row;
        shifting=returning=false;
        blockedSides.clear();
        rowNumber=1;
        lanes.clear();
    }
    public Heading heading(){return heading;}
    public boolean shifting(){return shifting;}
    public double connectorCenter(){return goal+.5;}
    public long rowNumber(){return rowNumber;}

    /** A zero probe distance asks for normal movement clearance. */
    public boolean advance(double x,double z,int left,int right,Probe probe){
        double across=row.x==0?x:z;
        if(shifting){
            if(!returning){
                int planned=nextLane(side,left,right);
                if(planned!=goal){
                    if(planned==origin){
                        returning=true;
                        goal=origin;
                    }else goal=planned;
                    heading=(goal+.5-across)*(side.x+side.z)>=0?side:side.opposite();
                }
            }
            if((goal+.5-across)*(heading.x+heading.z)<=.13){
                shifting=false;
                if(returning){
                    returning=false;
                    blockedSides.add(side);
                    side=side.opposite();
                    heading=row;
                }else reverseRow();
                return true;
            }
            Passage ahead=probe.check(heading,0);
            if(ahead!=Passage.EDGE)return ahead==Passage.OPEN;
            if(returning)return false;
            returning=true;
            goal=origin;
            heading=(origin+.5-across)*(side.x+side.z)>=0?side:side.opposite();
            return true;
        }

        origin=(int)Math.floor(across);
        Lane here=lanes.computeIfAbsent(origin,ignored->new Lane());
        boolean positiveRight=row.x-row.z>0;
        here.positive=Math.max(here.positive,positiveRight?right:left);
        here.negative=Math.max(here.negative,positiveRight?left:right);
        Passage ahead=probe.check(row,0);
        if(ahead!=Passage.EDGE)return ahead==Passage.OPEN;
        for(int attempt=0;attempt<2;attempt++){
            Heading direction=attempt==0?side:side.opposite();
            if(blockedSides.contains(direction))continue;
            int next=nextLane(direction,left,right);
            if(next==origin)continue;
            Passage path=probe.check(direction,Math.abs(next+.5-across));
            if(path==Passage.UNLOADED)return false;
            if(path==Passage.EDGE)continue;

            side=direction;
            heading=direction;
            goal=next;
            shifting=true;
            return true;
        }
        if(probe.check(row.opposite(),0)!=Passage.OPEN)return false;
        reverseRow();
        return true;
    }
    private int nextLane(Heading direction,int left,int right){
        Lane here=lanes.get(origin);
        int sign=direction.x+direction.z;
        boolean towardRight=(sign>0)==(row.x-row.z>0);
        // Reversing the row puts the same tool-relative edge beside the separator.
        int near=towardRight?right:left;
        int far=towardRight?left:right;
        int stride=1+WALL+(sign>0?here.positive:here.negative)+near;
        Integer neighbor=sign>0?lanes.higherKey(origin):lanes.lowerKey(origin);
        int next=neighbor==null?origin+sign*stride:neighbor;
        if(Math.abs(next-origin)<stride)return origin;
        Integer beyond=sign>0?lanes.higherKey(next):lanes.lowerKey(next);
        if(beyond!=null){
            Lane other=lanes.get(beyond);
            if(Math.abs(beyond-next)<1+WALL+far+(sign>0?other.negative:other.positive))return origin;
        }
        return next;
    }
    private void reverseRow(){
        row=row.opposite();
        heading=row;
        blockedSides.clear();
        rowNumber++;
    }
}
