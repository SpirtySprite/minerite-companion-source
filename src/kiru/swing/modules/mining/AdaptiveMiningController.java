package kiru.swing.modules.mining;

import java.util.TreeMap;

public final class AdaptiveMiningController {
    public enum Heading {
        NORTH(0,-1,180),EAST(1,0,-90),SOUTH(0,1,0),WEST(-1,0,90);
        public final int x,z;public final float yaw;
        Heading(int x,int z,float yaw){this.x=x;this.z=z;this.yaw=yaw;}
        public Heading opposite(){return values()[(ordinal()+2)%4];}
        public static Heading fromYaw(float yaw){int index=Math.floorMod(Math.round(yaw/90),4);return switch(index){case 0->SOUTH;case 1->WEST;case 2->NORTH;default->EAST;};}
    }

    public enum Passage { OPEN, EDGE, UNLOADED }
    @FunctionalInterface public interface Probe { Passage check(Heading direction,double distance); }
    public enum Work { BLOCK, EMPTY, UNKNOWN }
    @FunctionalInterface public interface Survey { Work check(Heading direction,int lane); }
    private final Survey survey;
    public AdaptiveMiningController(Survey survey){this.survey=survey;}
    private int plannedLeft,plannedRight;
    private boolean keepHeading,exhausted;
    public static int horizon(double reach,int depth){
        return Math.clamp((int)Math.ceil(reach)+depth+2,12,32);
    }
    public boolean exhausted(){return exhausted;}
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
        shifting=returning=keepHeading=exhausted=false;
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
        exhausted=false;
        double across=row.x==0?x:z;
        if(shifting){
            if(!returning && (left!=plannedLeft || right!=plannedRight)){
                plannedLeft=left;plannedRight=right;keepHeading=false;
                int planned=nextLane(origin,side,left,right);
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
                }else if(keepHeading){
                    heading=row;
                    rowNumber++;
                    blockedSides.clear();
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
        if(ahead==Passage.UNLOADED)return false;
        if(ahead==Passage.OPEN){
            Work work=survey.check(row,origin);
            if(work==Work.BLOCK)return true;
            if(work==Work.UNKNOWN)return false;
        }

        // Try both adjacent lanes before crossing any more cleared rows.
        int first=origin,second=origin;
        boolean unknown=false;
        for(int hop=0;hop<3;hop++){
            for(int attempt=0;attempt<2;attempt++){
                Heading direction=attempt==0?side:side.opposite();
                int from=attempt==0?first:second;
                if(blockedSides.contains(direction) || hop>0 && from==origin)continue;
                int next=nextLane(from,direction,left,right);
                if(attempt==0)first=origin;else second=origin;
                if(next==from || Math.abs(next-origin)>32)continue;
                Passage path=probe.check(direction,Math.abs(next+.5-across));
                if(path==Passage.UNLOADED)unknown=true;
                if(path!=Passage.OPEN)continue;
                Work work=survey.check(row.opposite(),next);
                boolean same=false;
                if(work==Work.EMPTY && left==right){
                    work=survey.check(row,next);
                    same=true;
                }
                if(work==Work.UNKNOWN){unknown=true;continue;}
                if(work==Work.EMPTY){
                    if(attempt==0)first=next;else second=next;
                    continue;
                }
                side=heading=direction;
                goal=next;
                plannedLeft=left;plannedRight=right;
                keepHeading=same;
                shifting=true;
                return true;
            }
        }
        Passage reverse=probe.check(row.opposite(),0);
        if(reverse==Passage.OPEN){
            Work work=survey.check(row.opposite(),origin);
            if(work==Work.BLOCK){reverseRow();return true;}
            if(work==Work.UNKNOWN)unknown=true;
        }
        exhausted=!unknown && reverse!=Passage.UNLOADED;
        return false;
    }
    private int nextLane(int from,Heading direction,int left,int right){
        Lane here=lanes.get(from);
        int sign=direction.x+direction.z;
        boolean towardRight=(sign>0)==(row.x-row.z>0);
        // Reversing the row puts the same tool-relative edge beside the separator.
        int near=towardRight?right:left;
        int far=towardRight?left:right;
        int stride=1+WALL+(here==null?far:sign>0?here.positive:here.negative)+near;
        Integer neighbor=sign>0?lanes.higherKey(from):lanes.lowerKey(from);
        int next=neighbor==null?from+sign*stride:neighbor;
        if(Math.abs(next-from)<stride)return from;
        Integer beyond=sign>0?lanes.higherKey(next):lanes.lowerKey(next);
        if(beyond!=null){
            Lane other=lanes.get(beyond);
            if(Math.abs(beyond-next)<1+WALL+far+(sign>0?other.negative:other.positive))return from;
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
