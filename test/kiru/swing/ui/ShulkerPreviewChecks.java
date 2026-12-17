package kiru.swing.ui;

public final class ShulkerPreviewChecks {
    public static void main(String[] args){
        int layouts=0;
        for(int sw:new int[]{240,320,427,640,960,1920})for(int sh:new int[]{180,240,360,540})for(int mx:new int[]{0,sw/2,sw})for(int my:new int[]{0,sh/2,sh}){
            var b=ShulkerPreviewGeometry.fit(sw,sh,mx,my);
            require(b.x()>=6&&b.y()>=6&&b.x()+b.width()<=sw-6&&b.y()+b.height()<=sh-6,"Preview escaped screen");
            for(int i=0;i<27;i++)require(b.slot(b.slotX(i)+b.cell()/2.0,b.slotY(i)+b.cell()/2.0)==i,"Preview slot mapping lost a sparse slot");
            require(b.slot(b.x(),b.y())==-1&&b.slot(b.x()+b.width(),b.y()+b.height())==-1,"Header or footer became an item");
            require(b.clampX(-100)>=b.x()&&b.clampX(sw+100)<b.x()+b.width()&&b.clampY(-100)>=b.y()&&b.clampY(sh+100)<b.y()+b.height(),"Mouse confinement left preview");layouts++;
        }
        var state=new HoldPreviewSession();Object owner=new Object(),other=new Object();
        require(state.open(owner,100,75,400,300)&&state.active(owner)&&!state.active(other),"Preview did not retain its screen owner");
        require(!state.open(other,0,0,400,300),"Another screen stole cursor capture");
        var point=state.original(800,600);require(point.x()==200&&point.y()==150,"Return point did not follow window/GUI scale changes");
        point=state.release(owner,400,300,true);require(point.x()==100&&point.y()==75&&!state.active(),"Shift release did not restore original position and end capture");
        require(state.release(owner,400,300,true)==null,"Release returned a stale cursor point");
        state.open(owner,10,20,400,300);require(state.release(other,400,300,true)==null&&!state.active(),"Screen replacement restored cursor into a different menu");
        state.open(owner,10,20,400,300);state.dismiss();state.release(owner,400,300,true);
        require(HoldPreviewSession.trigger(com.mojang.blaze3d.platform.InputConstants.KEY_LCONTROL)
            &&HoldPreviewSession.trigger(com.mojang.blaze3d.platform.InputConstants.KEY_RCONTROL),"Both Ctrl keys should inspect a shulker");
        require(!HoldPreviewSession.trigger(com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT)
            &&!HoldPreviewSession.trigger(com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT),"Shift must remain available for quick move");
        require(!state.open(owner,10,20,400,300),"Escape reopened the preview before Ctrl was released");state.modifierReleased();require(state.open(owner,10,20,400,300),"Preview stayed blocked after Ctrl release");
        require(state.release(owner,400,300,false)==null&&!state.active(),"Focus loss retained cursor capture");
        System.out.println("SHULKER_PREVIEW_CHECKS_PASSED "+layouts+" layouts, 27-slot hover mapping, confinement, cursor restoration, resize, focus loss and screen replacement");
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
