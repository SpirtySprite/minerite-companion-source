package fr.minerite.uilab;

import com.mojang.math.Transformation;
import fr.minerite.companion.api.CompanionApi;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.modules.NoelCalendar;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import org.joml.Vector3f;

final class NoelSmoke {
    private static void label(ServerLevel world, String text, double x, double y, double z, float offset) {
        var label=new Display.TextDisplay(EntityTypes.TEXT_DISPLAY,world);
        label.setPos(x,y,z);
        label.setText(Component.literal(text));
        label.addTag("vector_noel_test");
        label.setTransformation(new Transformation(new Vector3f(0,offset,0),null,new Vector3f(.02f),null));
        world.addFreshEntity(label);
    }
    static void initialize(CompanionApi api) {
        ClientTickEvents.END_CLIENT_TICK.register(new ClientTickEvents.EndTick() {
            boolean opened,done;
            int age;
            public void onEndTick(net.minecraft.client.Minecraft mc) {
                if(done||mc.gui.overlay()!=null)return;
                try {
                    if(!opened){
                        if(!Boolean.getBoolean("companion.uilab.disposable"))throw new AssertionError("Disposable world required");
                        ModuleSettings.data.setupVersion=1;
                        if(!(mc.gui.screen() instanceof TitleScreen)){mc.gui.setScreen(new TitleScreen());return;}
                        opened=true;
                        TestWorld.open(api);
                    }
                    TestWorld.tick(api);
                    if(mc.level==null||mc.player==null)return;
                    if(++age==10){
                        mc.options.pauseOnLostFocus=false;
                        NoelCalendar.settings().calendars.remove(NoelCalendar.calendarKey());
                        var server=mc.getSingleplayerServer();
                        var pos=mc.player.position();
                        mc.player.setYRot(180); // Look away from the test holograms.
                        server.execute(()->{
                            var world=server.overworld();
                            var old=new java.util.ArrayList<net.minecraft.world.entity.Entity>();
                            for(var entity:world.getAllEntities())if(entity.entityTags().contains("vector_noel_test"))old.add(entity);
                            old.forEach(net.minecraft.world.entity.Entity::discard);
                            label(world,"ᴊᴏᴜʀ 22",pos.x,pos.y+2,pos.z+32,.2f);
                            label(world,"Givre-É7",pos.x,pos.y+2,pos.z+32,.195f);
                            label(world,"Jour 23 · Code : Neige-8",pos.x+4,pos.y+2,pos.z+32,0);
                        });
                    }
                    if(age>10 && "Givre-É7".equals(NoelCalendar.codes().get(22)) && "Neige-8".equals(NoelCalendar.codes().get(23))){
                        System.out.println("NOEL_TINY_SMOKE_PASSED miniature shared-anchor displays behind player at 32 blocks");
                        done=true; mc.stop();
                    } else if(age>200)throw new AssertionError("Missing tiny codes: "+NoelCalendar.codes());
                }catch(Throwable failure){failure.printStackTrace();System.out.println("NOEL_TINY_SMOKE_FAILED");done=true;mc.stop();}
            }
        });
    }
}
