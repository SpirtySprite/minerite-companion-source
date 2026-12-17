package kiru.swing.modules;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.minecraft.client.CameraType;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import static kiru.swing.modules.MotionHistory.Action.*;

public final class CameraChecks {
    private static final CameraType BACK = CameraType.THIRD_PERSON_BACK;
    private static final CameraType FIRST = CameraType.FIRST_PERSON;
    private static final CameraType FRONT = CameraType.THIRD_PERSON_FRONT;

    public static void main(String[] args) {
        var old = new ModuleSettings.Data();
        require(!old.motionBlur.enabled && old.perspective.enabled, "startup defaults");
        var migrated = new com.google.gson.Gson().fromJson("{\"distance\":125}", PerspectiveSettings.class);
        require(migrated.passThroughBlocks && migrated.radius(4) == 5, "older perspective profile");
        var settings = new PerspectiveSettings();
        settings.distance = 10000;
        settings.sensitivity = -200;
        settings.sanitize();
        require(settings.distance == 150 && settings.sensitivity == 10, "perspective bounds");
        var s = new MotionBlurSettings();
        s.strength = 120;
        s.radius = -300;
        s.quality = 6;
        s.sanitize();
        require(s.strength == 100 && s.radius == 4 && s.pairs() == 6, "blur bounds");
        for (var start : CameraType.values()) orbit(start);
        for (boolean z01 : new boolean[]{true, false}) {
            for (boolean reversed : new boolean[]{true,false}) blur(z01, reversed);
        }
        classic();
        System.out.println("CAMERA_CHECKS_PASSED 3 initial views, orbit isolation, interruption, controls, classic history and directional blur, cuts, FOV, shutter and 4 depth conventions");
    }

    private static void orbit(CameraType start) {
        var orbit = new PerspectiveOrbit();
        var input = new PerspectiveSettings();
        Object owner = new Object(), world = new Object();
        require(orbit.update(true, true, owner, world, start, 8, 24) == BACK && orbit.active(), "enter");
        require(orbit.controls(owner,world,BACK) && !orbit.controls(owner,world,FRONT)
                && !orbit.controls(new Object(),world,BACK) && !orbit.controls(owner,new Object(),BACK),"main orbit only");
        near(orbit.yaw(), start == FRONT ? 188 : 8);
        near(orbit.pitch(), start == FRONT ? -24 : 24);
        orbit.move(10, -20, input);
        near(orbit.yaw(), start == FRONT ? 189.5f : 9.5f);
        near(orbit.pitch(), start == FRONT ? -27 : 21);
        input.invertY = true;
        input.sensitivity = 200;
        orbit.move(-10, -10, input);
        near(orbit.pitch(), start == FRONT ? -24 : 24);
        orbit.move(0, -10000, input);
        near(orbit.pitch(), 90);
        orbit.move(Double.NaN, 20, input);
        near(orbit.pitch(), 90);
        require(orbit.update(true,true,owner,world,BACK,-12,-12)==BACK && orbit.pitch()==90, "repeated press recentered");
        require(orbit.update(false,true,owner,world,BACK,0,0)==start && !orbit.active(), "release");
        require(!orbit.controls(owner,world,BACK),"camera still detached after release");
        for (int i=0; i<4; i++) {
            orbit.update(true,true,owner,world,start,0,0);
            var expected = i==3 ? FRONT : start;
            CameraType result = orbit.update(true,i!=0,i==1?new Object():owner,i==2?new Object():world,i==3?FRONT:BACK,0,0);
            require(result==expected && !orbit.active(), "menu, respawn, world or F5");
            require(orbit.update(true,true,owner,world,expected,0,0)==expected && !orbit.active(), "reopened while held");
            orbit.update(false,true,owner,world,expected,0,0);
        }
    }

    private static void blur(boolean z01, boolean reversed) {
        var settings = new MotionBlurSettings();
        settings.style = MotionBlurSettings.Style.DIRECTIONAL;
        var history = new MotionHistory();
        var buf = ByteBuffer.allocateDirect(MotionHistory.BYTES).order(ByteOrder.nativeOrder());
        var proj = new Matrix4f().perspective(1.2f,16f/9,reversed?500:.05f,reversed?.05f:500,z01);
        var old = new Matrix4f().rotateX(.1f).rotateY(-.04f);
        var current = new Matrix4f().rotateX(.07f).rotateY(.02f);
        double x = 29999900.0;
        long dt = 16_666_667L;
        require(history.advance(0,1920,1080,x,76,15,proj,old,z01,settings)==SKIP,"first frame");
        require(history.advance(dt,1920,1080,x,76,15,proj,old,z01,settings)==SKIP,"at rest");
        require(history.advance(2*dt,1920,1080,x+.0625,76,15,proj,current,z01,settings)==DIRECTIONAL,"moving");
        history.write(buf);
        near(buf.getFloat(72),.45f);
        near(buf.getFloat(76),18);
        near(buf.getFloat(92),4);
        var transform = new Matrix4f().set(0,buf);
        for (float distance : new float[]{.2f,1,7,30,125}) {
            Vector4f p = new Vector4f(.04f, .02f, -distance, 1);
            var now = new Matrix4f(proj).mul(current).transform(new Vector4f(p));
            now.div(now.w);
            float depth = z01 ? now.z : now.z*.5f+.5f;
            now.z = depth * buf.getFloat(80) + buf.getFloat(84);
            var then = new Matrix4f(proj).mul(old).transform(new Vector4f(p).add(.0625f,0,0,0));
            then.div(then.w);
            transform.transform(now);
            now.div(now.w);
            near(now.x,then.x);
            near(now.y,then.y);
        }
        var zoom = new Matrix4f(proj).m00(proj.m00()*2f);
        require(history.advance(3*dt,1920,1080,x+.0625,76,15,zoom,current,z01,settings)==SKIP,"zoom only");
        require(history.advance(3*dt+dt/2,1920,1080,x,76,15,zoom,current,z01,settings)==DIRECTIONAL,"fast frame");
        history.write(buf);
        near(buf.getFloat(72),.90f);
        settings.movement = false;
        require(history.advance(4*dt,1920,1080,x+.5,76,15,proj,current,z01,settings)==SKIP,"turn-only mode");
        require(history.advance(5*dt,1920,1080,x+40,76,15,proj,old,z01,settings)==SKIP,"teleport");
        require(history.advance(6*dt,1280,720,x+40,76,15,proj,current,z01,settings)==SKIP,"resize");
        require(history.advance(16*dt,1280,720,x+40,76,15,proj,old,z01,settings)==SKIP,"stalled frame");
        require(history.advance(17*dt,1280,720,x+40,76,15,proj,new Matrix4f().rotateY(3),z01,settings)==SKIP,"hard cut");
        history.reset();
        require(history.advance(18*dt,1280,720,x+40,76,15,proj,current,z01,settings)==SKIP,"resume");
        require(history.advance(19*dt,1280,720,x+40,76,15,new Matrix4f(),old,z01,settings)==SKIP,"unsupported projection");
    }

    private static void classic() {
        var s = new com.google.gson.Gson().fromJson("{\"enabled\":true,\"strength\":100,\"quality\":1,\"radius\":48}",MotionBlurSettings.class);
        s.sanitize();
        require(s.style==MotionBlurSettings.Style.CLASSIC && s.enabled && s.strength==100 && s.radius==48,"preserve saved settings");
        var h=new MotionHistory();
        var buf=ByteBuffer.allocateDirect(MotionHistory.BYTES).order(ByteOrder.nativeOrder());
        var p=new Matrix4f().perspective(1.1f,16f/9,500,.05f,true);
        var current=new Matrix4f();
        long dt=16_666_666L;
        require(h.advance(0,1920,1080,0,64,0,p,current,true,s)==SEED,"undefined first history");
        // Moving content with a fixed camera should still affect the entire scene.
        require(h.advance(dt,1920,1080,0,64,0,p,current,true,s)==BLEND,"world history");
        h.write(buf);
        float weight=buf.getFloat(0);
        require(weight>.55f && weight<.7f,"full strength");
        require(h.advance(dt+dt/2,1920,1080,0,64,0,p,current,true,s)==BLEND,"120 Hz");
        h.write(buf);
        near(buf.getFloat(0)*buf.getFloat(0),weight);
        require(h.advance(2*dt,1920,1080,15,64,0,p,current,true,s)==SEED,"teleport mixed frames");
        require(h.advance(3*dt,1280,720,15,64,0,p,current,true,s)==SEED,"resize mixed frames");
        require(h.advance(4*dt,1280,720,15,64,0,p,current.rotateY(2),true,s)==SEED,"camera cut");
        require(h.advance(5*dt,1280,720,15,64,0,p.m11(4),current,true,s)==SEED,"abrupt zoom");
        require(h.advance(15*dt,1280,720,15,64,0,p,current,true,s)==SEED,"long frame");
        s.movement=false;
        require(h.advance(16*dt,1280,720,16,64,0,p,current,true,s)==SEED,"turn only");
        require(h.advance(17*dt,1280,720,16,64,0,p,current.rotateY(.01f),true,s)==BLEND,"turning");
        s.style=MotionBlurSettings.Style.DIRECTIONAL;
        require(h.advance(18*dt,1280,720,16,64,0,p,current.rotateY(.01f),true,s)==SKIP,"changed to directional");
        s.style=MotionBlurSettings.Style.CLASSIC;
        require(h.advance(19*dt,1280,720,16,64,0,p,current.rotateY(.01f),true,s)==SEED,"stale directional frame");
        h.reset();
        require(h.advance(20*dt,1280,720,16,64,0,p,current.rotateY(.01f),true,s)==SEED,"pause");
        s.strength=0;
        require(h.advance(21*dt,1280,720,16,64,0,p,current.rotateY(.01f),true,s)==SKIP,"zero strength");
    }

    private static void near(float v,float expected) {
        require(Math.abs(v-expected)<.0001f,v+" vs "+expected);
    }
    private static void require(boolean valid,String message) {
        if(!valid) throw new AssertionError(message);
    }
}
