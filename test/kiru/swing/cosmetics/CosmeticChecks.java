package kiru.swing.cosmetics;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import com.google.gson.Gson;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class CosmeticChecks {
    public static void main(String[] args)throws Exception{
        var braise=read("braise");var wings=read("nocturne");var aureole=read("aureole");
        require(braise.clips.size()==4&&wings.clips.size()==5,"Built-in animation clips missing");
        require(braise.parts.size()==20&&wings.parts.size()==7,"Cosmetic mesh batching regressed");
        coverage(braise,"braise","braise_painted.png");coverage(wings,"nocturne","nocturne_feathers.png");
        coverage(aureole,"aureole","aureole_materials.png");
        require(aureole.clips.size()==5&&aureole.parts.size()==9,"Aureole meshes or animations missing");
        var matrices=aureole.matrices(aureole.sample("aureole.open_idle",0,false));
        var minimum=new org.joml.Vector3f(Float.POSITIVE_INFINITY);var maximum=new org.joml.Vector3f(Float.NEGATIVE_INFINITY);
        for(var part:aureole.parts)for(int i=0;i<part.vertices().length;i+=8){
            var p=new org.joml.Vector3f(part.vertices()[i],part.vertices()[i+1],part.vertices()[i+2]);matrices[part.node()].transformPosition(p);minimum.min(p);maximum.max(p);
        }
        require(maximum.x-minimum.x>2&&maximum.x-minimum.x<4&&maximum.y-minimum.y>2&&maximum.y-minimum.y<3&&maximum.z-minimum.z<1,"Aureole exported in incorrect units");
        near(aureole.sample("aureole.folded_idle",0,false),aureole.sample("aureole.unfurl",0,false),.0001f,"Aureole unfold start mismatch");
        near(aureole.sample("aureole.open_idle",0,false),aureole.sample("aureole.unfurl",10,false),.0001f,"Aureole unfold end mismatch");
        near(aureole.sample("aureole.folded_idle",0,false),aureole.sample("aureole.fold",10,false),.0001f,"Aureole fold end mismatch");
        near(aureole.sample("aureole.open_idle",0,true),aureole.sample("aureole.open_idle",6,true),.0001f,"Aureole idle loop mismatch");
        var raven = articulatedWings("vitrail");
        var abyssal = articulatedWings("abyssal");
        var seraph = articulatedWings("seraph");
        for (String family : new String[]{"hanami", "elytrae", "polar", "umbra", "glacier"}) {
            if (!family.equals("glacier")) articulatedWings(family + "_wings");
            toolRig(family + "_pickaxe");
            authored(family + "_companion", "idle", "sleep", "curious", "stretch");
            authored(family + "_waist", "idle", "walk");
        }
        aetherWings();
        var ice = articulatedWings("glacier_wings");
        checkVertices(ice,ice.sample("glacier_wings.open_idle",.73,true),true);
        checkVertices(braise,braise.rest,false);
        require(ice.parts.stream().allMatch(CosmeticMesh.Part::quads) && ice.parts.stream().anyMatch(CosmeticMesh.Part::emissive),
            "Éclat polaire lost its illuminated quads");
        near(ice.sample("glacier_wings.fold", 0, false),ice.sample("glacier_wings.open_idle", 0, false),.0001f,"Fold start");
        near(ice.sample("glacier_wings.fold", 3, false),ice.sample("glacier_wings.folded_idle", 0, false),.0001f,"Fold end");
        var orrery = authored("orrery", "idle", "walk");
        var pelagia = authored("pelagia", "idle");
        authored("lantern_belt", "idle", "walk");
        authored("ember_fox", "idle");
        for (var slot : CosmeticSettings.Slot.values()) {
            for (var id : slot.styles) authored(id, "idle");
        }
        for(var mesh:new CosmeticMesh[]{braise,wings,aureole,raven,abyssal,seraph,orrery,pelagia}){
            int[] position=new int[mesh.parents.length];for(int i=0;i<mesh.order.length;i++)position[mesh.order[i]]=i;
            for(int i=0;i<mesh.parents.length;i++)if(mesh.parents[i]>=0)require(position[mesh.parents[i]]<position[i],"Parent evaluated after child");
            for(var entry:mesh.clips.entrySet())for(int step=0;step<=100;step++){
                var pose=mesh.sample(entry.getKey(),entry.getValue().duration()*step/100,false);
                for(var matrix:mesh.matrices(pose))require(matrix.isFinite(),"Non-finite animated transform");
            }
        }
        near(wings.sample("nocturne.folded_idle",0,false),wings.sample("nocturne.unfurl",0,false),.0001f,"Unfurl starts in the wrong pose");
        near(wings.sample("nocturne.open_idle",0,false),wings.sample("nocturne.unfurl",10,false),.0001f,"Unfurl does not finish open");
        near(wings.sample("nocturne.folded_idle",0,false),wings.sample("nocturne.fold",10,false),.0001f,"Fold does not finish closed");
        near(wings.sample("nocturne.open_idle",0,true),wings.sample("nocturne.open_idle",6,true),.0001f,"Idle loop jumps");
        var animator=new CosmeticAnimator(wings);
        var prior=animator.sample("nocturne.folded_idle",0,1,true);
        near(prior,animator.sample("nocturne.open_idle",0,1,false),.0001f,"Clip change snaps before blending");
        near(wings.sample("nocturne.open_idle",0,false),animator.sample("nocturne.open_idle",0,1.2,false),.0001f,"Clip blend never finishes");
        var settings=new CosmeticSettings();settings.wings=null;settings.wingStyle=null;settings.size=Double.NaN;settings.sanitize();
        require(settings.wingStyle.equals("aureole"),"Aureole migration default missing");
        require(settings.wings.equals("auto")&&settings.size==1&&!settings.braise&&!settings.nocturne,"Invalid settings or unsafe migration defaults");
        wardrobeSettings();
        catalog();
        wingMotion();
        byte[] data=Files.readAllBytes(path("braise"));
        reject(Arrays.copyOf(data,20));
        var bad=data.clone();bad[0]=0;reject(bad);
        bad=data.clone();ByteBuffer.wrap(bad).putInt(8,Integer.MAX_VALUE);reject(bad);
        bad=data.clone();ByteBuffer.wrap(bad).putInt(12,0);reject(bad);
        bad=data.clone();ByteBuffer.wrap(bad).putFloat(16,Float.NaN);reject(bad);
        System.out.println("COSMETICS_CHECKS_PASSED bundled meshes, animated transforms, transitions, loops, migration and malformed resources");
    }

    private static CosmeticMesh articulatedWings(String id) throws IOException {
        var mesh = authored(id, "folded_idle", "open_idle", "unfurl", "flourish");
        String unfold = id + ".unfurl";
        var start = mesh.sample(unfold, 0, false);
        var end = mesh.sample(unfold, mesh.duration(unfold), false);
        require(maxDisplacement(mesh, mesh.sample(id + ".folded_idle", 0, false), start) < .01f,
            "Folded idle does not meet the unfurl clip: " + id);
        require(maxDisplacement(mesh, mesh.sample(id + ".open_idle", 0, false), end) < .01f,
            "Open idle does not meet the unfurl clip: " + id);
        require(maxDisplacement(mesh, start, end) > .25f, "Wings do not visibly unfold: " + id);
        String signature = id + ".flourish";
        require(maxDisplacement(mesh, end, mesh.sample(signature, 0, false)) < .01f
            && maxDisplacement(mesh, end, mesh.sample(signature, mesh.duration(signature), false)) < .01f,
            "Signature does not start and finish in the open pose: " + id);
        return mesh;
    }

    private static void aetherWings() throws IOException {
        var settings = new CosmeticSettings();
        require(!settings.spreadWings(false, false) && settings.spreadWings(true, false),
            "The original wings should still rest folded");
        var items = CosmeticCatalog.matching(CosmeticCatalog.Category.WINGS, "");
        int index = 0;
        for (String id : new String[]{"vespera_wings", "alcyon_wings", "iolite_wings"}) {
            var item = items.get(index++);
            require(item.id().equals(id), "Missing new wing in first wardrobe row: " + id);
            item.wear(settings, true);
            settings.wings = "auto";
            require(settings.spreadWings(false, false) && !settings.spreadWings(false, true)
                    && settings.spreadWings(true, true), "Auto deployment for " + id);
            settings.wings = "folded";
            require(!settings.spreadWings(true, false), "Forced fold for " + id);
            settings.wings = "open";
            require(settings.spreadWings(false, true), "Forced spread for " + id);

            var mesh = articulatedWings(id);
            require(mesh.parts.stream().allMatch(CosmeticMesh.Part::quads)
                    && mesh.parts.stream().anyMatch(CosmeticMesh.Part::emissive), "Missing light or quads for " + id);
            checkVertices(mesh, mesh.sample(id + ".open_idle", .73, true), true);
            String fold = id + ".fold";
            require(mesh.duration(fold) > 0, "Missing fold animation for " + id);
            near(mesh.sample(fold, 0, false), mesh.sample(id + ".open_idle", 0, false), .0001f, id + " fold start");
            near(mesh.sample(fold, mesh.duration(fold), false), mesh.sample(id + ".folded_idle", 0, false),
                 .0001f, id + " fold end");
        }
    }

    private static void wingMotion() {
        var motion = new WingMotion();
        motion.select("vitrail", 0);
        require(!motion.takeoff(true, true, false, 0), "Spawn started a signature");
        require(motion.takeoff(true, false, false, .3), "Upward takeoff was missed");
        require(!motion.takeoff(true, false, false, .2), "Airborne state retriggered takeoff");
        require(motion.trigger(0, 2, 4, true), "Folded signature did not start");
        motion.advance(1, false, 2);
        require(motion.deployment() == .5 && motion.pose(1, 2).clip().equals("unfurl"), "Skipped unfolding");
        motion.advance(3, false, 2);
        var pose = motion.pose(3, 2);
        require(pose.clip().equals("flourish") && !pose.loop() && pose.seconds() == 1, "Wrong signature time");
        require(!motion.trigger(3, 2, 4, false), "Overlapping signature restarted");
        motion.advance(7, false, 2);
        require(motion.deployment() == .5 && motion.signatureFraction(7) < 0, "Signature did not return to folded");
        motion.advance(8, false, 2);
        require(motion.deployment() == 0 && !motion.trigger(8, 2, 4, true), "Automatic cooldown failed");
        require(motion.trigger(8, 2, 4, false), "Manual replay was blocked by the automatic cooldown");
        motion.advance(8.5, false, 2);
        motion.select("abyssal", 8.5);
        require(!motion.busy(8.5), "Changing wings did not cancel the old signature");
        motion.advance(12, true, 2);
        require(motion.trigger(12, 2, 2.4, false), "Already open signature did not start");
        motion.advance(20, true, 2);
        require(motion.pose(20, 2).clip().equals("open_idle") && motion.deployment() == 1,
            "Open wings failed to finish a one-shot between renders");
        motion.takeoff(true, false, false, 0);
        require(motion.takeoff(true, false, true, -.2), "Entering glide failed to trigger");
        require(!motion.takeoff(true, false, true, -.2), "Continuing glide retriggered");
        motion.takeoff(false, true, false, 0);
        require(!motion.takeoff(true, false, true, 0), "Leaving a GUI caused a false takeoff");
        motion.takeoff(true, true, false, 0);
        require(!motion.takeoff(true, false, false, -.1), "Walking off an edge triggered a jump");
        motion.select("nocturne", 20);
        require(!motion.trigger(20, 2, 0, false), "A legacy style played a missing signature");
    }

    private static void toolRig(String id) throws IOException {
        var root = "/assets/kiru/pickaxes/" + id + "/";
        var mesh = CosmeticMesh.read(CosmeticChecks.class.getResourceAsStream(root+"model.mesh"));
        var clip = id + ".idle";
        var length = mesh.duration(clip);
        require(length>0 && mesh.parts.stream().anyMatch(CosmeticMesh.Part::emissive), "Tool lighting or animation missing " + id);
        var start=mesh.sample(clip,0,false);
        require(maxDisplacement(mesh,start,mesh.sample(clip,length,false))<.001f, "Tool loop jumps " + id);
        require(maxDisplacement(mesh,start,mesh.sample(clip,length*.31,false))>.005f, "Tool has no animation " + id);
        for(int i=0;i<32;i++) {
            var frame = mesh.sample(clip,i*length/32.0,false);
            near(Arrays.copyOfRange(start,0,10),Arrays.copyOfRange(frame,0,10),.00001f,"Hand pivot drift " + id);
        }
        try(var png=CosmeticChecks.class.getResourceAsStream(root+"materials.png")){
            require(png!=null && javax.imageio.ImageIO.read(png)!=null,"Tool atlas " + id);
        }
        require(CosmeticChecks.class.getResource("/assets/kiru/textures/gui/wardrobe/"+id+".png")!=null, "Tool portrait " + id);
        require(CosmeticChecks.class.getResource("/assets/kiru_library/items/skins/"+id+".json")!=null, "Tool item " + id);
    }

    private static CosmeticMesh authored(String id, String... clips) throws IOException {
        var asset = CosmeticAsset.load(id);
        var mesh = asset.mesh();
        try (var texture = CosmeticChecks.class.getResourceAsStream("/assets/kiru/" + asset.texture().getPath())) {
            require(texture != null && javax.imageio.ImageIO.read(texture) != null, "Missing or unreadable texture for " + id);
        }
        for (String clip : clips) {
            String name = id + "." + clip;
            float duration = mesh.duration(name);
            require(duration > 0, "Missing animation " + name);
            var start = mesh.sample(name, 0, false);
            float movement = 0;
            for (float fraction : new float[]{.19f, .43f, .71f}) {
                movement = Math.max(movement, maxDisplacement(mesh, start, mesh.sample(name, duration * fraction, false)));
            }
            require(movement > .005f, "Animation leaves rendered geometry stationary: " + name);
            if (!clip.equals("unfurl")) {
                require(maxDisplacement(mesh, start, mesh.sample(name, duration, false)) < .01f,
                    "Loop has a visible seam: " + name);
            }
        }
        return mesh;
    }

    private static float maxDisplacement(CosmeticMesh mesh, float[] from, float[] to) {
        Matrix4f[] first = mesh.matrices(from), second = mesh.matrices(to);
        var a = new Vector3f();
        var b = new Vector3f();
        float furthest = 0;
        for (var part : mesh.parts) {
            var vertices = part.vertices();
            for (int i = 0; i < vertices.length; i += 8) {
                first[part.node()].transformPosition(a.set(vertices[i], vertices[i + 1], vertices[i + 2]));
                second[part.node()].transformPosition(b.set(vertices[i], vertices[i + 1], vertices[i + 2]));
                furthest = Math.max(furthest, a.distance(b));
            }
        }
        return furthest;
    }

    private static void catalog() throws IOException {
        var saved = new CosmeticSettings();
        var gson = new Gson();
        var all = CosmeticCatalog.PIECES;
        require(all.stream().map(CosmeticCatalog.Piece::id).distinct().count() == all.size(), "Duplicate catalog entry");
        for (var item : all) {
            var category = item.category();
            require(CosmeticCatalog.matching(category, "").contains(item), "Missing from category: " + item.id());
            String savedBefore = gson.toJson(saved);
            require(item.id().equals(CosmeticCatalog.previewId(category, saved, item)), "Wrong preview item");
            require(savedBefore.equals(gson.toJson(saved)), "Trying on an item changed equipment");
            var others = new java.util.HashMap<CosmeticCatalog.Category, String>();
            for (var slot : CosmeticCatalog.Category.values()) if (slot != category) others.put(slot, slot.worn(saved));
            item.wear(saved, true);
            require(item.worn(saved), "Equip failed: " + item.id());
            for (var entry : others.entrySet())
                require(java.util.Objects.equals(entry.getValue(), entry.getKey().worn(saved)), "Unrelated slot changed");
            var resource = "/assets/kiru/textures/gui/wardrobe/" + item.id() + ".png";
            try (var input = CosmeticChecks.class.getResourceAsStream(resource)) {
                require(input != null, "Missing catalog thumbnail " + resource);
                var img = javax.imageio.ImageIO.read(input);
                require(img != null && img.getWidth() == 256 && img.getHeight() == 192,
                    "Invalid catalog thumbnail " + resource);
            }
        }
        require(CosmeticCatalog.matching(CosmeticCatalog.Category.ALL, "sErapHin").stream()
            .anyMatch(p -> p.id().equals("seraph")), "Accent-insensitive catalog search failed");
        for (var item : all) {
            if (item.worn(saved)) { item.wear(saved, false); require(!item.worn(saved), "Remove failed: " + item.id()); }
        }
    }

    private static void wardrobeSettings() {
        var gson = new Gson();
        var legacy = gson.fromJson("""
            {"braise":true,"nocturne":true,"wingStyle":"nocturne","wings":"folded","size":0.8}
            """, CosmeticSettings.class);
        legacy.sanitize();
        require(legacy.braise && legacy.nocturne && !legacy.orrery && legacy.companionStyle.equals("braise")
            && legacy.wingStyle.equals("nocturne") && legacy.wings.equals("folded") && legacy.size == .8,
            "Existing equipment changed when loading the new wardrobe");
        var current = new CosmeticSettings();
        current.nextCompanion();
        current.nextBelt();
        for (var slot : CosmeticSettings.Slot.values()) current.nextAccessory(slot);
        var savedAccessories = gson.fromJson(gson.toJson(current), CosmeticSettings.class);
        savedAccessories.sanitize();
        require(savedAccessories.accessories.equals(current.accessories) && savedAccessories.accessories.size() == 4
            && savedAccessories.beltStyle.equals("lantern_belt") && savedAccessories.orrery, "Accessory slots did not persist");
        for (var slot : CosmeticSettings.Slot.values()) {
            for (int i = 0; i < slot.styles.size(); i++) savedAccessories.nextAccessory(slot);
            require(savedAccessories.equipped(slot) == null, "Accessory cannot be removed: " + slot.key);
        }
        for (var style : CosmeticSettings.WingStyle.values()) {
            current.equipWing(style);
            var persisted = gson.fromJson(gson.toJson(current), CosmeticSettings.class);
            persisted.sanitize();
            require(persisted.nocturne && persisted.braise && persisted.orrery && persisted.currentWing() == style
                && persisted.companionStyle.equals("pelagia"), "Saved outfit lost style " + style.id);
            persisted.stepWing(1);
            require(persisted.currentWing() != style, "Preview did not advance");
            persisted.stepWing(-1);
            require(persisted.currentWing() == style, "Preview did not return to selected style");
        }
    }

    /** Check the batched path against the original two-step bone + player transforms. */
    private static void checkVertices(CosmeticMesh mesh,float[] transforms,boolean reverse){
        var pose=new com.mojang.blaze3d.vertex.PoseStack.Pose();
        pose.translate(.32f,-.5f,-3.2f);
        pose.rotate(new org.joml.Quaternionf().rotateXYZ(.4f,-.16f,.31f));
        pose.scale(.8f,reverse?-.93f:.93f,1.1f);
        var bones=mesh.matrices(transforms);
        int[] cursor={0,0};
        var consumer=com.mojang.blaze3d.vertex.VertexConsumer.class;
        var sink=(com.mojang.blaze3d.vertex.VertexConsumer)java.lang.reflect.Proxy.newProxyInstance(
            consumer.getClassLoader(),new Class<?>[]{consumer},(instance,method,args)->{
                require(method.getName().equals("addVertex")&&args.length==11,"Unexpected vertex layout");
                var part=mesh.parts.get(cursor[0]);
                int stride=part.quads()?4:3;
                int face=cursor[1]/4,corner=Math.min(stride-1,cursor[1]%4);
                int k=part.indices()[face*stride+(reverse?stride-1-corner:corner)]*8;
                var data=part.vertices();
                var bone=bones[part.node()];
                var expected=bone.transformPosition(new Vector3f(data[k],data[k+1],data[k+2]));
                pose.pose().transformPosition(expected);
                var normal=new org.joml.Matrix3f(bone).invert().transpose().transform(
                    new Vector3f(data[k+3],data[k+4],data[k+5])).normalize();
                pose.transformNormal(normal,normal);
                require(expected.distance((float)args[0],(float)args[1],(float)args[2])<.0001f,"Skinned position");
                require(normal.distance((float)args[8],(float)args[9],(float)args[10])<.0001f,"Skinned normal");
                require((int)args[3]==-1&&(float)args[4]==data[k+6]&&(float)args[5]==data[k+7],"Vertex color or UV");
                require((int)args[6]==17&&(int)args[7]==(part.emissive()?0xf000f0:37),"Light or overlay");
                if(++cursor[1]==part.indices().length/stride*4){cursor[0]++;cursor[1]=0;}
                return null;
            });
        mesh.emit(bones,pose,sink,37,17,reverse);
        require(cursor[0]==mesh.parts.size()&&cursor[1]==0,"Dropped geometry");
    }

    private static Path path(String id){return Path.of("assets/kiru/cosmetics",id,"model.mesh");}
    private static CosmeticMesh read(String id)throws IOException{return CosmeticMesh.read(Files.newInputStream(path(id)));}
    private static void near(float[] a,float[] b,float epsilon,String message){require(a.length==b.length,message);for(int i=0;i<a.length;i++)require(Math.abs(a[i]-b[i])<=epsilon,message+" at "+i+" "+a[i]+" / "+b[i]);}
    private static void reject(byte[] bytes)throws Exception{try{CosmeticMesh.read(new ByteArrayInputStream(bytes));throw new AssertionError("Corrupt cosmetic accepted");}catch(IOException expected){}}
    private static void coverage(CosmeticMesh mesh,String id,String texture)throws IOException{
        var image=javax.imageio.ImageIO.read(Path.of("assets/kiru/cosmetics",id,texture).toFile());int opaque=0,total=0;
        for(var part:mesh.parts)for(int i=0;i<part.indices().length;i+=3){
            float u=0,v=0;for(int j=0;j<3;j++){int offset=part.indices()[i+j]*8;u+=part.vertices()[offset+6]/3;v+=part.vertices()[offset+7]/3;}
            int x=Math.clamp((int)(u*image.getWidth()),0,image.getWidth()-1),y=Math.clamp((int)(v*image.getHeight()),0,image.getHeight()-1);
            if(image.getRGB(x,y)>>>24>240)opaque++;total++;
        }
        require(opaque>total*.99,"Texture mapping samples transparent space: "+id+" "+opaque+" / "+total);
    }
    private static void require(boolean valid,String message){if(!valid)throw new AssertionError(message);}
}
