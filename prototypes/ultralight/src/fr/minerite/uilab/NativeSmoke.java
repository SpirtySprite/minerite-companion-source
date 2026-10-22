package fr.minerite.uilab;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.util.Base64;

public final class NativeSmoke {
    public static String html(Path root)throws Exception {
        return Files.readString(root.resolve("prototypes/ultralight/main-menu.html")).replace("{{FONT}}",Base64.getEncoder().encodeToString(Files.readAllBytes(root.resolve("assets/kiru/font/ui.ttf")))).replace("{{LOGO}}",Base64.getEncoder().encodeToString(Files.readAllBytes(root.resolve("assets/kiru/textures/ui/minerite.png")))).replace("{{VERSION}}","Minerite Companion · UI Lab");
    }
    public static void main(String[]args)throws Exception {
        Path root=Path.of(args[0]).toAbsolutePath();
        try(var view=new UltralightView(root.resolve("build/ultralight-prototype/sdk"),1920,1080,1.5,html(root))) {
            long until=System.nanoTime()+8_000_000_000L;int[] pixels=null;
            while(System.nanoTime()<until){var next=view.render();if(next!=null)pixels=next;if(view.evaluate("document.fonts.status==='loaded'&&document.readyState==='complete'").equals("true")&&pixels!=null)break;Thread.sleep(16);}
            if(pixels==null)throw new AssertionError("No rendered pixels");
            var image=new BufferedImage(1920,1080,BufferedImage.TYPE_INT_ARGB);image.setRGB(0,0,1920,1080,pixels,0,1920);ImageIO.write(image,"png",root.resolve("build/ultralight-prototype/native-menu.png").toFile());
            view.evaluate("document.querySelector('[data-action=modules]').click()");
            if(!view.evaluate("window.takeAction()").equals("modules")||!view.evaluate("window.takeAction()").isEmpty())throw new AssertionError("Action bridge failed");
            view.key(2,9,0);view.key(1,9,0);view.render();
            if(!view.evaluate("document.activeElement.dataset.action").equals("multiplayer"))throw new AssertionError("Keyboard focus failed");
            view.key(2,13,0);view.key(1,13,0);
            if(!view.evaluate("window.takeAction()").equals("multiplayer"))throw new AssertionError("Keyboard activation failed");
            view.resize(1280,720,1);view.render();
            if(!view.evaluate("window.innerWidth").equals("1280"))throw new AssertionError("Resize failed");
            System.out.println("ULTRALIGHT_NATIVE_SMOKE_PASSED pixels, fonts, command queue, keyboard focus; paints="+view.paints+" mean_paint_ms="+(view.renderNanos/1_000_000.0/view.paints));
        }
    }
}
