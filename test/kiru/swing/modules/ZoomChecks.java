package kiru.swing.modules;
public final class ZoomChecks {
    public static void main(String[] args){
        var s=new ZoomSettings();s.sanitize();
        for(int fps:new int[]{30,60,144,240}){
            var zoom=new ZoomModel();zoom.reset(0,s);double first=zoom.update(true,0,s);require(first==1,"Zoom jumped on press");
            for(int frame=1;frame<=fps;frame++)zoom.update(true,(long)(frame*1_000_000_000.0/fps),s);
            require(close(zoom.update(true,1_000_000_000L,s),4),"Frame rate changed the zoom factor");
            require(close(zoom.update(false,1_000_000_000L,s),4),"Release caused a discontinuity");
            require(close(zoom.update(false,1_200_000_000L,s),1),"Zoom did not return to normal");
        }
        var zoom=new ZoomModel();zoom.reset(0,s);zoom.update(true,0,s);double before=zoom.update(true,90_000_000,s);double released=zoom.update(false,90_000_000,s);
        require(close(before,released),"Interrupted transition snapped on release");
        zoom.update(true,180_000_000,s);zoom.update(true,400_000_000,s);zoom.scroll(2,s);
        require(close(zoom.update(true,400_000_000,s),4),"Wheel adjustment snapped instead of easing");
        require(close(zoom.update(true,600_000_000,s),5.76),"Wheel up did not increase magnification");
        for(int i=0;i<20;i++)zoom.scroll(10,s);zoom.update(true,600_000_000,s);require(close(zoom.update(true,800_000_000,s),16),"Maximum zoom not clamped");
        for(int i=0;i<40;i++)zoom.scroll(-10,s);zoom.update(true,800_000_000,s);require(close(zoom.update(true,1_000_000_000L,s),1.25),"Wheel zoomed beyond the minimum");
        zoom.reset(1_000_000_001L,s);require(zoom.update(false,1_000_000_001L,s)==1,"World/focus reset left zoom active");
        require(ZoomModel.fov(100,1)==100&&ZoomModel.fov(100,4)>0&&Math.abs(ZoomModel.fov(90,4)-28.0724869)<.00001,"Optical FOV or no-zoom identity incorrect");
        s.factor=Double.NaN;s.maximum=Double.POSITIVE_INFINITY;s.wheelStep=0;s.transitionMillis=-99;s.sanitize();
        require(s.factor==4&&s.maximum==16&&s.wheelStep==.05&&s.transitionMillis==0,"Invalid saved zoom options not sanitized");
        System.out.println("ZOOM_CHECKS_PASSED hold/release, interrupted reversal, four frame rates, wheel bounds, reset and optical FOV");
    }
    private static boolean close(double a,double b){return Math.abs(a-b)<.00001;}
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
