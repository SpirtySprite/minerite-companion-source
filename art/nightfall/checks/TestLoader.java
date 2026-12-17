import net.fabricmc.api.EnvType;
import net.fabricmc.loader.impl.launch.knot.Knot;
import java.nio.file.*;
import java.util.Arrays;

/** Exercise the actual Fabric transformations without starting Minecraft.main or opening a window. */
class TestLoader {
    public static void main(String[] args) throws Exception {
        try {
            var knot = new Knot(EnvType.CLIENT);
            var loader = knot.init(new String[]{"--version","26.2","--gameDir",Path.of(".").toAbsolutePath().toString()});
            knot.addToClassPath(Path.of(args[0]).toAbsolutePath());
            var probe = loader.loadClass("test.nightfall.LoadCheck");
            probe.getMethod("run",String[].class).invoke(null,(Object)Arrays.copyOfRange(args,1,args.length));
        } catch(Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }
}
