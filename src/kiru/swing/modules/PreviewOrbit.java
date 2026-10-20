package kiru.swing.modules;
 
public final class PreviewOrbit {
    public float yaw=-25,pitch=8,zoom=1;
    private float shownYaw=yaw,shownPitch=pitch,shownZoom=zoom;private long last;
    public record View(float yaw,float pitch,float zoom){}
    public View view(long now,boolean smooth){
        double dt=last==0?0:Math.clamp((now-last)/1e9,0,.1);last=now;
        float blend=smooth?(float)(1-Math.exp(-dt*22)):1;
        shownYaw+=(float)ViewTarget.wrapYaw(yaw-shownYaw)*blend;shownPitch+=(pitch-shownPitch)*blend;shownZoom+=(zoom-shownZoom)*blend;
        return new View(shownYaw,shownPitch,shownZoom);
    }
    public void drag(double dx,double dy){yaw=(float)ViewTarget.wrapYaw(yaw+dx*.7);pitch=(float)Math.clamp(pitch+dy*.5,-65,65);}
    public void scroll(double steps){zoom=(float)Math.clamp(zoom*Math.pow(1.12,steps),.55,2.5);}
    public void reset(){yaw=-25;pitch=8;zoom=1;}
}
