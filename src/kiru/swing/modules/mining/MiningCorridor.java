package kiru.swing.modules.mining;

public final class MiningCorridor {
    public static boolean contains(double x,double z,double targetX,double targetZ,float yaw){
        if(Math.floor(x)==Math.floor(targetX)&&Math.floor(z)==Math.floor(targetZ))return false;
        double angle=Math.toRadians(yaw),dx=-Math.sin(angle),dz=Math.cos(angle),offsetX=targetX-x,offsetZ=targetZ-z;
        return offsetX*dx+offsetZ*dz>=.2&&Math.abs(offsetX*dz-offsetZ*dx)<=.8;
    }
    public static double aimHeight(double eyeY,int blockY){return Math.clamp(eyeY,blockY+.05,blockY+.95);}
    private MiningCorridor(){}
}
