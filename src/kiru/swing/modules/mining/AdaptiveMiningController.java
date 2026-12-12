package kiru.swing.modules.mining;

import java.util.function.Function;
import kiru.swing.modules.mining.SweepRoute.Heading;

/** A row ends at sensed terrain. The lateral heading stays fixed as successive rows reverse. */
public final class AdaptiveMiningController {
    public enum Passage { OPEN, EDGE, UNLOADED }
    private Heading row, side, heading;
    private double shiftGoal;
    private long rowNumber;
    private boolean shifting;

    public void start(float yaw) {
        row=Heading.fromYaw(yaw);
        side=Heading.values()[(row.ordinal()+1)%4];
        heading=row;
        shifting=false;
        rowNumber=1;
    }
    public Heading heading(){return heading;}
    public boolean shifting(){return shifting;}
    public long rowNumber(){return rowNumber;}

    /** False means hold position and observe again, including while a chunk loads. */
    public boolean advance(double x,double z,int width,Function<Heading,Passage> probe){
        double across=row.x==0?x:z;
        int sign=side.x+side.z;
        if(shifting&&(shiftGoal-across)*sign<=.13){
            reverseRow();
            return true;
        }
        Passage ahead=probe.apply(heading);
        if(ahead!=Passage.EDGE)return ahead==Passage.OPEN;
        if(shifting){
            // A partial-width last strip still gets a return pass.
            side=side.opposite();
            reverseRow();
            return true;
        }
        Passage adjacent=probe.apply(side);
        if(adjacent==Passage.UNLOADED)return false;
        if(adjacent==Passage.EDGE){
            Passage inward=probe.apply(side.opposite());
            if(inward==Passage.UNLOADED)return false;
            if(inward==Passage.EDGE){
                if(probe.apply(row.opposite())!=Passage.OPEN)return false;
                reverseRow();
                return true;
            }
            side=side.opposite();
        }
        shiftGoal=Math.floor(across)+.5+(side.x+side.z)*width;
        heading=side;
        shifting=true;
        return true;
    }
    private void reverseRow(){
        row=row.opposite();
        heading=row;
        shifting=false;
        rowNumber++;
    }
}
