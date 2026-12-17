package kiru.swing.modules;

import com.google.gson.Gson;

public final class ModuleChecks {
    private static void glyphChecks(){
        var index=PackGlyphs.entries();
        require(index.size()==802 && index.values().stream().filter(s->s.startsWith("minerite:")).count()==572,"Missing pack symbols");
        var noel=new TextRules.Rule("\ua614","Véctor",index.get("\ua614"),-1).resolve();
        require(noel.look()==1 && noel.replacement().equals("VECTOR"),"Christmas badge mapping");
        require(TextRules.replace("NOEL",java.util.List.of(noel),0)==null,"Replaced a regular word");
        var result=TextRules.replace("\ua614",java.util.List.of(noel),0);
        var letters=new StringBuilder();
        result.accept((i,s,cp)->{
            require(s.getFont().equals(PackGlyphs.FONT),"Incorrect label font");
            if(cp!=PackGlyphs.JOIN && cp!=PackGlyphs.TREE_JOIN)letters.appendCodePoint(cp);
            return true;
        });
        require(letters.length()==8 && letters.charAt(0)==PackGlyphs.letter(1,PackGlyphs.LEFT)
                && letters.charAt(7)==PackGlyphs.letter(1,PackGlyphs.RIGHT),"Christmas decoration");
        var rows=new java.util.HashSet<Integer>();
        index.forEach((code,file)->{
            var rule=new TextRules.Rule(code,"TEST",file,-1).resolve();
            require(rule!=null && rule.find().equals(code),"Alias mismatch "+file);
            if(file.contains("tags/rarities/"))rows.add(rule.look());
        });
        require(rows.size()==22&&!rows.contains(0),"Missing rarity styles");
        try(var png=ModuleChecks.class.getResourceAsStream("/assets/kiru/textures/font/badges.png");
            var json=ModuleChecks.class.getResourceAsStream("/assets/kiru/font/badges.json")){
            var sheet=javax.imageio.ImageIO.read(png);
            var definition=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(json,java.nio.charset.StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonArray("providers").get(1);
            var font=net.minecraft.client.gui.font.providers.BitmapProvider.Definition.CODEC.codec()
                .parse(com.mojang.serialization.JsonOps.INSTANCE,definition).getOrThrow();
            require(font.codepointGrid().length==PackGlyphs.LOOKS.size()+1 && sheet.getHeight()==8*font.codepointGrid().length,"Font row count");
            for(int r=0;r<font.codepointGrid().length;r++)for(int x=0;x<=PackGlyphs.RIGHT;x++)
                require(font.codepointGrid()[r][x]==PackGlyphs.letter(r,x),"Missing glyph");
        }catch(java.io.IOException e){throw new AssertionError(e);}
        System.out.println("GLYPH_CHECKS_PASSED 802 targets, 22 styles and Christmas lettering");
    }
    private static void textRules(){
        var s=new TextRules.Settings();
        s.rules.add(new TextRules.Rule("", "bad"));
        s.rules.add(new TextRules.Rule("Alex", "&z&lRGB&r!"));
        s.rules.add(new TextRules.Rule("RGB", "loop"));
        s.rules.add(new TextRules.Rule("old", ""));
        s.sanitize();
        require(s.rules.size()==3,"Empty search allowed");
        var original=net.minecraft.network.chat.Component.literal("Al").append(net.minecraft.network.chat.Component.literal("ex").withStyle(net.minecraft.ChatFormatting.BLUE)).append(" oldAlex");
        var seq=TextRules.replace(original,s.rules,0);
        var styles=new java.util.ArrayList<net.minecraft.network.chat.Style>();
        var result=new StringBuilder();
        seq.accept((i,style,c)->{result.appendCodePoint(c);styles.add(style);return true;});
        require(result.toString().equals("RGB! RGB!")&&original.getString().equals("Alex oldAlex"),"Substitution changed source or repeated itself");
        require(styles.get(0).isBold()&&!styles.get(3).isBold()&&styles.get(3).getColor()==null&&
                !styles.get(0).getColor().equals(styles.get(1).getColor()),"Rainbow, bold or reset failed");
        var later=TextRules.replace("Alex",s.rules,35);
        later.accept((i,style,c)->{require(!style.getColor().equals(styles.get(0).getColor()),"Rainbow was static");return false;});
        var plain=TextRules.replace("§aA§blex",java.util.List.of(new TextRules.Rule("Alex","&cX§9Y")),0);
        plain.accept((i,style,c)->{require(style.getColor().getValue()==(i==0?0xff5555:0x5555ff),"Incorrect legacy colors");return true;});
        System.out.println("TEXT_RULES_PASSED styles, split text, nonrecursive replacement, removal, animated rainbow and reset");
    }
    private static void joinScreenChecks(){
        var guard=new JoinScreenGuard();
        long start=1_000_000_000_000L, now=start+1_000_000_000L;
        guard.begin("play.minerite.fr:25565");
        require(guard.ignoreSign(12,now),"Automatic join sign replaced the active screen");
        require(guard.keepScreen(true,true,false,false),"Empty close interrupted a local menu or chat");
        require(!guard.keepScreen(false,true,false,false)&&!guard.keepScreen(true,false,false,false),
            "Real container closure must reach Minecraft");
        require(!guard.keepScreen(true,true,true,false)&&!guard.keepScreen(true,true,false,true),
            "Cursor or grid contents must be handled by Minecraft");
        guard.useBlock(12,13,now);
        require(guard.ignoreSign(14,now)&&!guard.ignoreSign(12,now)&&guard.ignoreSign(12,now+1),
            "Direct sign edit must match its position and allow one editor");
        guard.useBlock(12,13,now);
        require(!guard.ignoreSign(13,now),"Placed sign blocked");
        guard.request(now);
        require(!guard.ignoreSign(14,now+1)&&guard.ignoreSign(14,now+2),"Prompt reused a previous request");
        guard.request(now);
        require(guard.ignoreSign(14,now+3_000_000_000L),"Expired request allowed a sign");
        long later=now+3_600_000_000_000L;
        require(guard.ignoreSign(14,later)&&guard.keepScreen(true,true,false,false),"Protection expired mid-session");
        guard.request(later);
        guard.resetInteractions();
        require(guard.ignoreSign(14,later+1),"Mine selector allowed a sign after teleport");
        guard.useBlock(12,13,later);
        guard.resetInteractions();
        require(guard.ignoreSign(12,later+1),"Block use leaked across worlds");
        guard.request(later);
        guard.begin("minerite.fr");
        require(guard.ignoreSign(12,now)&&guard.ignoreSign(14,now),"Respawn retained pending interactions");
        guard.useBlock(12,13,later);
        require(!guard.ignoreSign(12,later+1),"Deliberate sign edit failed after world change");
        for(String other:new String[]{"notminerite.fr","minerite.fr.invalid",null}){
            guard.begin(other);
            require(!guard.ignoreSign(12,later)&&!guard.keepScreen(true,true,false,false),"Unrelated address affected");
        }
    }

    public static void main(String[] args) {
        textRules();
        glyphChecks();
        joinScreenChecks();
        require(ModuleCatalog.widgets("staff").equals(java.util.List.of(kiru.swing.hud.HudLayout.Widget.STAFF))
                && ModuleCatalog.category("staff").equals("Affichage"),"Staff module missing from display/HUD controls");
        require(ModuleCatalog.ORDER.size()==38 && ModuleCatalog.ORDER.stream().distinct().count()==ModuleCatalog.ORDER.size(),"Module navigation lost or duplicated an entry");
        require(QuietTnt.sound("minecraft","entity.generic.explode",true,false)
            && QuietTnt.sound("minecraft","entity.tnt.primed",false,true)
            && !QuietTnt.sound("minecraft","entity.tnt.primed",true,false)
            && !QuietTnt.sound("minecraft","entity.generic.explode",false,true)
            && !QuietTnt.sound("minecraft","block.stone.break",true,true)
            && !QuietTnt.sound("minerite","entity.generic.explode",true,true),"Quiet TNT sound filters");
        CrateChecks.run();
        AtlasArchiveChecks.run();
        for(int span:new int[]{16,32,80,224}){
            var v=new MapView(0,23,641,319,-3528,408,span);
            require(v.chunkX(320)==-221 && v.chunkZ(182)==25,"Map centre");
            require(v.chunkX(v.sx(-3536)-1)==-222 && v.chunkX(v.sx(-3536)+1)==-221,"Negative chunk edge");
            require(Math.abs(v.wx(v.sx(-3528))+3528)<.2,"Cursor zoom projection");
        }
        require(AtlasTerrain.relief(0xff303030,7)==0xff373737 && AtlasTerrain.relief(0xff000207,-12)==0xff000000
            && AtlasTerrain.relief(0xfffafffd,12)==0xffffffff,"Map relief clamps RGB channels");
        var book=new RadarBook();
        book.receive("[Radar] Chunk -221, 25 : 3 type(s) de bloc détecté(s)",10);
        book.receive(" - Ancient débris ▸ ꖒ x2",20);
        book.receive(" - Ancient débris ▸ ꖑ x11",30);
        require(book.get(-221,25)==null,"Incomplete scan");
        book.receive(" - Ancient débris ▸ ꖐ x31",40);
        var scan=book.get(-221,25);
        require(scan.items().get(1).raw().equals("- Ancient débris ▸ ꖑ x11") && scan.header().contains("-221, 25"),"Original radar text");
        require(scan.total()==44 && scan.items().getFirst().rarity().equals("Antique"),"Server radar");
        book.receive("[Radar] Chunk -221, 25 : 0 type(s) de bloc détecté(s)",50);
        require(book.get(-221,25).total()==0,"Rescan must replace");
        book.clear();
        require(book.get(-221,25)==null,"World reset");
        require(ModuleCatalog.ORDER.contains("textrules") && "Apparence".equals(ModuleCatalog.category("textrules")),"Missing text rules");
        for (String resource : java.util.List.of("kiru/swing/modules/SmartMining.class", "kiru/swing/modules/LookAngles.class",
                "kiru/swing/modules/CosmeticsBridge.class", "kiru/swing/clicker/ClickerRuntime.class",
                "assets/kiru/web/clicker.js", "third-party/cosmetica/NOTICE")) {
            require(ModuleChecks.class.getClassLoader().getResource(resource)==null, "Stale module in build output: "+resource);
        }
        require(ModuleChecks.class.getClassLoader().getResource("kiru/swing/cosmetics/CosmeticCatalogScreen.class")!=null,
                "The local cosmetics browser must remain available outside the module list");
        for (String id : java.util.List.of("perspective","motionblur")) {
            require(ModuleCatalog.ORDER.contains(id) && "Apparence".equals(ModuleCatalog.category(id))
                && !id.equals(ModuleCatalog.name(id)), "Missing camera module " + id);
        }
        require(ModuleCatalog.matches("eclat pioche","Atelier de pioches","Éclat, taille et animation"),"French search must ignore accents and match multiple terms");
        require(!ModuleCatalog.matches("pioche solde","Atelier de pioches","Modèles et animations"),"Search accepted an unrelated module");
        require(ModuleCatalog.ORDER.contains("oresweep") && "Minage".equals(ModuleCatalog.category("oresweep")), "Missing tunnel collection module");
        require("Minage".equals(ShortcutLayout.describe("key.vector.ore_sweep","").group()), "Missing tunnel collection shortcut");
        require("Minage".equals(ModuleCatalog.category("auto")), "Auto mining belongs under Minage");
        require(ModuleCatalog.ORDER.contains("auto") && ModuleCatalog.ORDER.contains("autotnt"), "Missing mining tools");
        require(!java.util.Arrays.asList(ModuleCatalog.CATEGORIES).contains("Jeux"), "Empty game category");
        for(String retired:java.util.List.of("smartauto","angles","clicker","cosmetics","localcosmetics"))
            require(!ModuleCatalog.ORDER.contains(retired), "Retired module is still listed: "+retired);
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
        require(!new CameraLockSettings().enabled,"Camera lock unexpectedly enabled by default");
        var lock=new CameraLockSettings();lock.target=null;lock.sanitize();require(lock.target!=null,"Camera lock target migration failed");
        var oldPreferences = new Gson().fromJson("{}", ModuleSettings.Data.class);
        require(oldPreferences.autoMiningEnabled, "Auto mining shortcut lost during migration");
        oldPreferences.autoMiningEnabled = false;
        var savedPreferences = new Gson().fromJson(new Gson().toJson(oldPreferences), ModuleSettings.Data.class);
        require(!savedPreferences.autoMiningEnabled, "Auto mining shortcut state did not persist");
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
