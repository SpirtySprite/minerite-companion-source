package fr.minerite.uilab;
import java.nio.file.Path;
public final class AnimationRateSmoke {
 public static void main(String[] args)throws Exception{
  try(var view=new kiru.swing.web.UltralightView(Path.of(args[0]),320,80,1,"<style>@keyframes slide{from{transform:translateX(0)}to{transform:translateX(240px)}}#box{position:absolute;width:16px;height:16px;background:white;animation:slide 1s linear infinite}</style><div id='box'></div>")){
   for(int i=0;i<30;i++){view.renderUpload(false);Thread.sleep(3);}
   long start=System.nanoTime();int frames=0,changes=0;String last="";
   while(System.nanoTime()-start<1_000_000_000L){view.renderUpload(false);String value=view.evaluate("getComputedStyle(document.getElementById('box')).transform");if(!value.equals(last)){changes++;last=value;}frames++;Thread.sleep(1);}
   System.out.println("ANIMATION_RATE_MEASURED samples="+frames+" changed_animation_frames="+changes+" duration_seconds="+(System.nanoTime()-start)/1e9);
   if(changes<=65)throw new AssertionError("Animation remained limited to approximately 60 Hz");
  }
 }
}
