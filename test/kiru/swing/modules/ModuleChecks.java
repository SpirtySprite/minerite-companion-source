package kiru.swing.modules;

import com.google.gson.Gson;

public final class ModuleChecks {
    public static void main(String[] args) {
        require(ModuleCatalog.ORDER.size()==32 && ModuleCatalog.ORDER.stream().distinct().count()==32,"Module navigation lost or duplicated an entry");
        require(ModuleCatalog.matches("eclat pioche","Atelier de pioches","Éclat, taille et animation"),"French search must ignore accents and match multiple terms");
        require(!ModuleCatalog.matches("pioche solde","Atelier de pioches","Modèles et animations"),"Search accepted an unrelated module");
        for(String id:ModuleCatalog.ORDER)require(java.util.Arrays.asList(ModuleCatalog.CATEGORIES).contains(ModuleCatalog.category(id)),"Module has no public category: "+id);
        require(ModuleCatalog.category("counters").equals("Affichage") && ModuleCatalog.category("servermenus").equals("Interfaces"),"Navigation does not group related tasks");
        var overlay=new BlockOverlaySettings();overlay.borderHex="#12abEF";overlay.fillHex="bad";overlay.lineWidth=99;overlay.fillOpacity=Double.NaN;overlay.rainbowSeconds=0;overlay.sanitize();
        require(overlay.borderHex.equals("12ABEF")&&overlay.fillHex.equals("91BCFF")&&overlay.lineWidth==8&&overlay.fillOpacity==.2&&overlay.rainbowSeconds==1,"Invalid overlay settings not sanitized");
        overlay.borderHex="FF0000";overlay.borderOpacity=.5;overlay.fillOpacity=0;overlay.colourMode=BlockOverlaySettings.ColourMode.STATIC;
        require(BlockOverlayColours.colour(overlay,false,0,0,0,0)==0x80FF0000,"Overlay hex/alpha mismatch");
        require(BlockOverlayColours.colour(overlay,true,0,0,0,0)>>>24==0,"Transparent fill still has alpha");
        overlay.colourMode=BlockOverlaySettings.ColourMode.CHROMA;overlay.rainbowSeconds=6;
        int start=BlockOverlayColours.colour(overlay,false,0,0,0,0),end=BlockOverlayColours.colour(overlay,false,6,0,0,0);
        require(start==end&&start!=BlockOverlayColours.colour(overlay,false,3,0,0,0),"Chroma cycle does not wrap smoothly");
        require(start==BlockOverlayColours.colour(overlay,false,0,1,1,1),"Chroma unexpectedly varies across the shape");
        overlay.colourMode=BlockOverlaySettings.ColourMode.RAINBOW;
        require(start!=BlockOverlayColours.colour(overlay,false,0,1,1,1),"Rainbow does not vary across the shape");
        overlay.pulse=true;overlay.pulseMinimum=.4;overlay.pulseSeconds=2;
        require((BlockOverlayColours.colour(overlay,false,0,0,0,0)>>>24)==51&&(BlockOverlayColours.colour(overlay,false,1,0,0,0)>>>24)==128,"Pulse opacity endpoints incorrect");
        var overlayCopy=new Gson().fromJson(new Gson().toJson(overlay),BlockOverlaySettings.class);
        require(overlayCopy.pulse&&overlayCopy.colourMode==BlockOverlaySettings.ColourMode.RAINBOW&&overlayCopy.borderHex.equals("FF0000"),"Overlay preferences not retained");
        require(new Gson().fromJson("{}",ModuleSettings.Data.class).blockOverlay!=null,"Old module configs lost overlay defaults");
        var orbit=new PreviewOrbit();
        for(int i=0;i<200;i++){orbit.drag(17,19);orbit.scroll(1);}
        require(orbit.yaw>=-180&&orbit.yaw<=180&&orbit.pitch==65&&orbit.zoom==2.5f,"Preview orbit escaped bounds");
        orbit.scroll(-1000);orbit.drag(-100000,-10000);
        require(orbit.zoom==.55f&&orbit.pitch==-65&&Float.isFinite(orbit.yaw),"Preview zoom or rotation overflow");
        orbit.reset();require(orbit.yaw==-25&&orbit.pitch==8&&orbit.zoom==1,"Preview reset changed");
        var auto = new AutoMiningState();
        auto.start(true); auto.tick(true, true);
        require(auto.active && !auto.sprint, "Held Shift changed mode on activation");
        auto.tick(true, false); auto.tick(true, true);
        require(auto.sprint, "Shift tap did not enable sprint");
        auto.tick(true, true); auto.tick(true, true);
        require(auto.sprint, "Held Shift repeatedly toggled sprint");
        auto.tick(true, false); auto.tick(true, true);
        require(!auto.sprint, "Second Shift tap did not restore walking");
        auto.tick(false, true);
        require(!auto.active && !auto.sprint, "Blocked input did not stop automation");
        auto.start(false); auto.stop(); auto.tick(true, true);
        require(!auto.active && !auto.sprint, "Stopped session restarted from Shift");
        auto.start(false);auto.synchronizeShift(true);auto.tick(true,true);
        require(!auto.sprint,"Shift held in a menu toggled sprint after closing");
        require(!new CameraLockSettings().enabled,"Camera lock unexpectedly enabled by default");
        var lock=new CameraLockSettings();lock.target=null;lock.sanitize();require(lock.target!=null,"Camera lock target migration failed");
        var oldPreferences = new Gson().fromJson("{}", ModuleSettings.Data.class);
        require(oldPreferences.autoMiningEnabled && oldPreferences.viewAnglesEnabled, "New switches disabled existing shortcuts during migration");
        oldPreferences.autoMiningEnabled = false; oldPreferences.viewAnglesEnabled = false;
        var savedPreferences = new Gson().fromJson(new Gson().toJson(oldPreferences), ModuleSettings.Data.class);
        require(!savedPreferences.autoMiningEnabled && !savedPreferences.viewAnglesEnabled, "Module switch states did not persist");
        var options = new ModuleSettings.AutoMiningSettings();
        var chat = new ModuleSettings.ChatStyle(); chat.opacity = Double.NaN; chat.lineHeight = 999; chat.sanitize();
        require(chat.opacity == .85 && chat.lineHeight == 16 && chat.enabled, "Chat preferences allowed invalid values");
        options.applyAngles = true; options.target.configured = true; options.target.yaw = 42; options.target.pitch = 18;
        var roundTrip = new Gson().fromJson(new Gson().toJson(options), ModuleSettings.AutoMiningSettings.class);
        require(roundTrip.forward && roundTrip.mine && roundTrip.applyAngles && roundTrip.target.yaw == 42 && roundTrip.target.pitch == 18, "Automation settings lost on save");
        require(ViewTarget.wrapYaw(270) == -90 && ViewTarget.wrapYaw(-450) == -90 && ViewTarget.wrapYaw(720) == 0, "Yaw wrapping failed");
        var view = new ViewTarget(); view.configured = true; view.yaw = 450; view.pitch = 150; view.sanitize();
        require(view.yaw == 90 && view.pitch == 90 && view.configured, "View target normalization failed");
        view.pitch = -150; view.sanitize(); require(view.pitch == -90, "Upward pitch limit failed");
        var savedView = new Gson().fromJson(new Gson().toJson(view), ViewTarget.class);
        require(savedView.configured && savedView.yaw == 90 && savedView.pitch == -90, "Saved view target lost angles");
        view.yaw = Double.NaN; view.sanitize(); require(!view.configured, "Invalid view target allowed");
        require(RarityRules.color("fragment_common") != 0, "Common not matched");
        require(RarityRules.color("peu_commun_pickaxe") != RarityRules.color("commun_pickaxe"), "Uncommon mistaken for common");
        require(RarityRules.color("super_rare_ore") != RarityRules.color("rare_ore"), "Super rare mistaken for rare");
        require(RarityRules.color("Mythique") == RarityRules.color("Mythical"), "French rarity not recognized");
        require(RarityRules.color("ÉPIQUE") == RarityRules.color("Epic"), "Accents not normalized");
        require(RarityRules.color("20_eternal") != 0 && RarityRules.color("primordial_pickaxe") != 0, "Late tiers missing");
        require(RarityRules.color("commonwealth") == 0 && RarityRules.color("ordinary stone") == 0, "Partial/unknown rarity falsely matched");
        for (int i = 0; i < 8; i++) {
            double angle = Math.toRadians(i * 45 - 90);
            require(WheelRules.sector(Math.cos(angle) * 80, Math.sin(angle) * 80, 120) == i, "Wheel sector rotated incorrectly");
        }
        require(WheelRules.sector(0, 0, 120) == -1 && WheelRules.sector(500, 500, 120) == -1, "Wheel cancel area failed");
        require(WheelRules.command(" /spawn ").equals("spawn"), "Command normalization failed");
        require(WheelRules.command("/warp mine").equals("warp mine"), "Command arguments lost");
        require(WheelRules.command("/spawn\nsell").isEmpty(), "Multiline command accepted");
        require(WheelRules.command("x".repeat(257)).isEmpty() && WheelRules.command(null).isEmpty(), "Invalid command accepted");
        var profile = new ModuleSettings.Appearance();
        profile.size = 100; profile.x = -100; profile.y = Double.NaN; profile.swing = Double.POSITIVE_INFINITY; profile.style = "unknown";
        profile.sanitize();
        require(profile.size == 1.6 && profile.x == -.6 && profile.y == 0 && profile.swing == 1 && profile.style.equals("Existing"), "Appearance limits failed");
        require(new Gson().fromJson("{}", ModuleSettings.Appearance.class).glint, "Old appearance preferences lost default glint");
        profile.glint = false;
        profile.model = "kiru_library:astrea/20_eternal";
        var restored = new Gson().fromJson(new Gson().toJson(profile), ModuleSettings.Appearance.class);
        require(restored.model.equals(profile.model) && restored.size == profile.size && !restored.glint, "Preset round trip lost settings");
        var studio=new ModuleSettings.Data();studio.appearance.model="model:a";studio.appearance.yaw=22.5;
        studio.appearance.thirdPerson.x=.1;studio.appearance.thirdPerson.roll=-35;
        studio.selectModel("model:b");studio.appearance.yaw=-70;studio.appearance.thirdPerson.x=.3;
        studio.appearance.glint=false;studio.appearance.authoredAnimation=false;studio.rememberAppearance();
        studio.selectModel("model:a");
        require(studio.appearance.yaw==22.5&&studio.appearance.thirdPerson.x==.1&&studio.appearance.glint,"Model A's settings were overwritten by model B");
        studio=new Gson().fromJson(new Gson().toJson(studio),ModuleSettings.Data.class);studio.selectModel("model:b");
        require(studio.appearance.yaw==-70&&studio.appearance.thirdPerson.x==.3&&!studio.appearance.glint&&!studio.appearance.authoredAnimation,"Per-model poses or toggles lost after persistence");
        studio.perModelAppearance=false;studio.appearance.yaw=41;studio.selectModel("model:a");
        require(studio.appearance.yaw==41,"Shared settings unexpectedly restored a per-model profile");
        var poseSettings=new ModuleSettings.Appearance();poseSettings.x=.1;poseSettings.pitch=10;poseSettings.yaw=30;poseSettings.roll=15;poseSettings.size=.8;poseSettings.stretchY=1.5;
        var right=PickaxePose.of(poseSettings,false,1);var leftPose=PickaxePose.of(poseSettings,false,-1);
        require(right.x()==-leftPose.x()&&right.pitch()==leftPose.pitch()&&right.yaw()==-leftPose.yaw()&&right.roll()==-leftPose.roll(),"Left-hand pose mirroring failed");
        require(Math.abs(right.scaleY()-1.2)<.000001&&right.scaleX()==.8,"Non-uniform scaling failed");
        poseSettings.thirdPerson.x=.4;poseSettings.thirdPerson.size=1.2;
        var third=PickaxePose.of(poseSettings,true,1);
        require(third.x()==.4&&third.scaleX()==1.2&&third.pitch()==0,"Third person inherited first-person offsets");
        poseSettings.mirrorLeftHand=false;require(PickaxePose.of(poseSettings,false,-1).equals(right),"Mirror toggle ignored");
        var legacy=new Gson().fromJson("{\"size\":0.75,\"x\":0.06}",ModuleSettings.Appearance.class);legacy.sanitize();
        require(legacy.size==.75&&legacy.x==.06&&legacy.thirdPerson.size==1&&legacy.stretchX==1&&legacy.authoredAnimation,"Old hand settings were not migrated neutrally");
        poseSettings.pitch=Double.NaN;poseSettings.thirdPerson.y=Double.POSITIVE_INFINITY;poseSettings.stretchX=-20;poseSettings.swingPitch=99;poseSettings.sanitize();
        require(poseSettings.pitch==0&&poseSettings.thirdPerson.y==0&&poseSettings.stretchX==.2&&poseSettings.swingPitch==3,"Extended studio limits failed");
        for (String style : new String[]{"Existing", "Chop", "Sweep", "Snap", "Vanilla", "Still"}) {
            for (int i = 0; i <= 1000; i++) {
                var motion = SwingProfiles.sample(style, i / 1000.0, 1, 1);
                require(Double.isFinite(motion.pitch()) && Double.isFinite(motion.x()), "Non-finite animation pose");
                var left = SwingProfiles.sample(style, i / 1000.0, -1, 1);
                require(motion.x() == -left.x() && motion.roll() == -left.roll(), "Hand profile not mirrored");
            }
            var idle = SwingProfiles.sample(style, 1, 1, 1);
            require(Math.abs(idle.x()) < .000001 && Math.abs(idle.pitch()) < .000001, "Animation does not return to idle");
        }
        System.out.println("KIRU_MODULE_CHECKS_PASSED auto walk/sprint transitions, stop/restart, angle settings persistence, rarity precedence, 8 wheel sectors/cancel, command validation, preset persistence and 6 swing profiles");
    }
    private static void require(boolean condition, String message) { if (!condition) { throw new IllegalStateException(message); } }
}
