package fr.minerite.uilab;
import java.nio.file.Path;
import kiru.swing.web.UltralightView;
public final class RuntimeCollisionSmoke {
    public static void main(String[] args){
        System.load(Path.of(args[0]).resolve("bin/UltralightCore.dll").toAbsolutePath().toString());
        try(var view=new UltralightView(Path.of(args[1]),640,360,1,"<html></html>")){throw new AssertionError("Different runtime was accepted");}
        catch(IllegalStateException expected){if(!expected.getMessage().contains("Another client already loaded"))throw expected;System.out.println("UI_RUNTIME_COLLISION_GUARD_PASSED");}
    }
    private RuntimeCollisionSmoke(){}
}
