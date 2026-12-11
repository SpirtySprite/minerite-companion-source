package kiru.swing.weapons;

import java.nio.file.Files;
import java.nio.file.Path;
import kiru.swing.cosmetics.CosmeticMesh;

public final class KnifeChecks {
    public static void main(String[] args)throws Exception{
        var player=new KnifePlayback();
        require(player.sample(50,false).clip().equals("vesper.opening"),"Equip must open the knife");
        require(player.sample(52,false).clip().equals("vesper.idle_open"),"Opening must settle into idle");
        require(player.sample(53,true).clip().equals("vesper.fan"),"Attack must start the fan");
        require(player.sample(53.5,true).seconds()>.4,"Holding attack must not restart motion every frame");
        player.fold(56);
        require(player.sample(58,false).clip().equals("vesper.idle_closed"),"Closing must stay closed");
        player.flourish(59);
        require(player.sample(59,false).clip().equals("vesper.opening"),"Inspecting a closed knife must open it");
        player.play("aerial",61);
        require(player.sample(62,false).clip().equals("vesper.aerial"),"Explicit animation missing");
        player.reset();require(player.sample(0,false).seconds()==0,"Re-equip must reset animation time");
        player.reset();player.play("inspect",2);require(player.sample(2,false).clip().equals("vesper.inspect"),"Explicit inspection must not be replaced by equip motion");
        var mesh=CosmeticMesh.read(Files.newInputStream(Path.of("assets/kiru/weapons/vesper/model.mesh")));
        for(String clip:new String[]{"idle_open","idle_closed","opening","closing","fan","aerial","inspect","showcase"}){
            String name="vesper."+clip;require(mesh.duration(name)>0,"Missing clip "+name);
            for(int i=0;i<=60;i++)for(float value:mesh.sample(name,mesh.duration(name)*i/60d,false))require(Float.isFinite(value),"Invalid animation transform");
        }
        require(Files.size(Path.of("assets/kiru/weapons/vesper/materials.png"))>100_000,"Missing galaxy material");
        System.out.println("KNIFE_CHECKS_PASSED equip, attack, inspection, folding, reset, all eight runtime clips and texture");
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
