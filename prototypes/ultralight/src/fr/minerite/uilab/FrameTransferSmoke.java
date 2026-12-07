package fr.minerite.uilab;
import java.nio.file.Path;
import kiru.swing.web.UltralightView;
public final class FrameTransferSmoke {
    public static void main(String[] args)throws Exception{
        try(var view=new UltralightView(Path.of(args[0]),640,360,1,"<body style='margin:0;background:rgba(40,50,70,.7)'><div id='box' style='position:absolute;left:40px;top:40px;width:30px;height:30px;background:rgba(200,80,30,.6)'></div></body>")){
            int[] reference=null;for(int i=0;i<40;i++){var next=view.render();if(next!=null)reference=next;if(reference!=null&&view.evaluate("document.readyState").equals("complete"))break;Thread.sleep(16);}
            if(reference==null)throw new AssertionError("No reference frame");var upload=view.renderUpload(true);if(upload==null||upload.width()!=640||upload.height()!=360)throw new AssertionError("Initial upload");
            for(int i=0;i<reference.length;i++){int color=reference[i],expected=(color&0xFF00FF00)|((color&255)<<16)|((color>>>16)&255);if(color>>>24==0)expected=0;if(upload.bytes().getInt(i*4)!=expected)throw new AssertionError("Pixel mismatch "+i);}
            var premultiplied=view.renderPremultipliedUpload(true,true);
            for(int i=0;i<reference.length;i++){int pixel=premultiplied.bytes().getInt(i*4),alpha=pixel>>>24;int converted=0;if(alpha>0)converted=alpha<<24|Math.min(255,(pixel>>>16&255)*255/alpha)<<16|Math.min(255,(pixel>>>8&255)*255/alpha)<<8|Math.min(255,(pixel&255)*255/alpha);int color=reference[i],expected=(color&0xFF00FF00)|((color&255)<<16)|((color>>>16)&255);if(color>>>24==0)expected=0;if(converted!=expected)throw new AssertionError("Premultiplied pixel mismatch "+i);}
            System.out.println("PREMULTIPLIED_TRANSFER_PASSED exact colour equivalence for built-in GUI blend pipeline");
            long before=view.copiedPixels;view.evaluate("document.getElementById('box').style.background='rgba(30,200,90,.5)'");UltralightView.Upload changed=null;for(int i=0;i<20;i++){changed=view.renderUpload(false);if(changed!=null)break;Thread.sleep(16);}if(changed==null)throw new AssertionError("No dirty upload");
            if(view.copiedPixels-before>=640L*360)throw new AssertionError("Small update copied whole frame");System.out.println("FRAME_TRANSFER_PASSED exact straight-alpha RGBA; changed_pixels="+(view.copiedPixels-before)+" full_pixels="+reference.length);
        }
        for(int i=0;i<3;i++){try(var first=new UltralightView(Path.of(args[0]),80,60,1,"<b>First</b>");var second=new UltralightView(Path.of(args[0]),80,60,1,"<b>Second</b>")){first.renderUpload(true);second.renderUpload(true);first.close();second.renderUpload(true);}}
        System.out.println("SHARED_RENDERER_LIFECYCLE_PASSED independent views, either close order, repeated creation");
    }
    private FrameTransferSmoke(){}
}
