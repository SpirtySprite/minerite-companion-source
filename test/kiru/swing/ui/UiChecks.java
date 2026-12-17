package kiru.swing.ui;

import com.google.gson.Gson;
import kiru.swing.hud.HubGeometry;
import kiru.swing.hud.MenuGeometry;
import kiru.swing.front.FrontGeometry;
import kiru.swing.menus.MenuRules;

public final class UiChecks {
    public static void main(String[] args){
        require(kiru.swing.web.WebUi.browserKey(com.mojang.blaze3d.platform.InputConstants.KEY_A)==65&&kiru.swing.web.WebUi.browserKey(com.mojang.blaze3d.platform.InputConstants.KEY_H)==72&&kiru.swing.web.WebUi.browserKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE)==27&&kiru.swing.web.WebUi.browserKey(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT)==39&&kiru.swing.web.WebUi.browserKey(com.mojang.blaze3d.platform.InputConstants.KEY_F5)==116,"Native keyboard codes were not translated to browser virtual keys");
        var shortList=java.util.List.of(new ModuleSettingsPresentation.Setting("Activé",false,false),new ModuleSettingsPresentation.Setting("Couleur",false,false),new ModuleSettingsPresentation.Setting("Information",true,false),new ModuleSettingsPresentation.Setting("Avancé",false,true),new ModuleSettingsPresentation.Setting("Couleur",false,false));
        require(ModuleSettingsPresentation.choose(shortList,java.util.List.of("COULEUR")).equals(java.util.List.of(1)),"Essential settings repeated values or exposed activation/advanced fields");
        var wheelRows=java.util.List.of(new ModuleSettingsPresentation.Setting("Modifier les 8 commandes",false,false),new ModuleSettingsPresentation.Setting("Enable command wheel",false,false),new ModuleSettingsPresentation.Setting("Slot 1",false,false));
        require(ModuleSettingsPresentation.choose(wheelRows,ModuleSettingsPresentation.preferred("wheel")).equals(java.util.List.of(0,1)),"Wheel essentials exposed a partial set of command slots");
        var many=new java.util.ArrayList<ModuleSettingsPresentation.Setting>();for(int i=0;i<20;i++)many.add(new ModuleSettingsPresentation.Setting("Option "+i,false,false));
        require(ModuleSettingsPresentation.choose(many,java.util.List.of()).size()==6&&many.size()==20,"Essential projection changed the original settings or exceeded six controls");
        var paths=new java.util.HashSet<String>();var colors=new java.util.HashSet<Integer>();
        for(String id:kiru.swing.modules.ModuleCatalog.ORDER){
            require(ModuleIdentity.known(id)&&paths.add(ModuleIdentity.svg(id)),"Built-in module lacks its own icon: "+id);colors.add(ModuleIdentity.color(id));
            try(var png=UiChecks.class.getResourceAsStream("/assets/kiru/textures/ui/modules/"+id+".png")){require(png!=null,"Native module icon missing: "+id);var pixels=javax.imageio.ImageIO.read(png);require(pixels.getWidth()==64&&pixels.getHeight()==64,"Incorrect icon dimensions");}catch(java.io.IOException failure){throw new AssertionError(failure);}
        }
        require(colors.size()>=8,"Module identities lost their color distinctions");
        var names=new kiru.swing.hud.NameplateSettings();names.scale=Double.NaN;names.opacity=-1;names.distance=999;names.backgroundHex="not a colour";names.sanitize();
        require(names.scale==1&&names.opacity==0&&names.distance==64&&names.backgroundHex.equals("11151B"),"Nameplate settings not bounded");
        names.distance=48;require(names.inRange(48*48)&&!names.inRange(49*49)&&!names.inRange(Double.NaN),"Nameplate distance limit failed");
        names.opacity=.5;require(names.backgroundColor()==0x8011151B,"Nameplate background opacity or colour incorrect");names.background=false;require(names.backgroundColor()>>>24==0,"Disabled nameplate background remains opaque");
        var status=new kiru.swing.hud.PlayerStatusSettings();status.layout=null;status.opacity=Double.NaN;status.offset=-99;status.health="?";status.sanitize();
        require(status.layout==kiru.swing.hud.PlayerStatusSettings.Layout.COMPACT&&status.opacity==.8&&status.offset==2&&status.health.equals("D7868F"),"Player status config migration failed");
        var migrated=new Gson().fromJson("{}",kiru.swing.hud.PlayerStatusSettings.class);require(migrated.enabled&&!migrated.hideAll&&migrated.mainIndicators()==4&&migrated.airVisible&&migrated.mountVisible,"Old status settings lost indicators");
        migrated.hideAll=true;var savedStatus=new Gson().fromJson(new Gson().toJson(migrated),kiru.swing.hud.PlayerStatusSettings.class);require(savedStatus.enabled&&savedStatus.hideAll,"Hide-all disabled the module or failed to persist");
        for(int mask=0;mask<16;mask++){migrated.healthVisible=(mask&1)!=0;migrated.foodVisible=(mask&2)!=0;migrated.armorVisible=(mask&4)!=0;migrated.xpVisible=(mask&8)!=0;require(migrated.mainIndicators()==Integer.bitCount(mask),"Status switches are not independent");var bounds=kiru.swing.hud.StatusGeometry.rows(640,360,220,200,330,23,(migrated.mainIndicators()+1)/2,0,4);require(bounds.y()+bounds.height()<=326,"Status indicators overlap hotbar");}
        for(int sw:new int[]{320,427,640,960})for(int sh:new int[]{240,360,540})for(boolean full:new boolean[]{false,true})for(int extra=0;extra<=2;extra++){
            var statusLayout=kiru.swing.hud.StatusGeometry.fit(sw,sh,(sw-222)/2,222,sh-28,full,extra,4);
            require(statusLayout.x()>=0&&statusLayout.x()+statusLayout.width()<=sw&&statusLayout.y()>=0&&statusLayout.y()+statusLayout.height()<=sh-28,"Status HUD overlaps hotbar or leaves viewport");
        }
        require(kiru.swing.hud.StatusGeometry.fraction(40,20)==1&&kiru.swing.hud.StatusGeometry.fraction(-1,20)==0&&kiru.swing.hud.StatusGeometry.fraction(20,0)==0,"Invalid player status fill fraction");
        var ch=new kiru.swing.hud.CrosshairSettings();ch.normal.color="bad";ch.normal.shape=null;ch.normal.gap=-9;ch.normal.opacity=Double.NaN;ch.sanitize();
        require(ch.normal.color.equals("FFFFFF")&&ch.normal.shape==kiru.swing.hud.CrosshairSettings.Shape.CROSS&&ch.normal.gap==0&&ch.normal.opacity==1,"Invalid crosshair config survived sanitisation");
        require(ch.style(1)==ch.normal&&ch.style(2)==ch.normal,"Target style unexpectedly enabled");ch.blockOverride=true;ch.entityOverride=true;
        require(ch.style(1)==ch.block&&ch.style(2)==ch.entity&&ch.style(0)==ch.normal,"Crosshair target styles lost independence");
        ch.normal.gap=4;
        for(var shape:kiru.swing.hud.CrosshairSettings.Shape.values()){
            ch.normal.shape=shape;var parts=kiru.swing.hud.CrosshairGeometry.parts(ch.normal);
            require(!parts.isEmpty()&&parts.stream().allMatch(p->p.w()>0&&p.h()>0),"Crosshair shape has invalid geometry");
            if(shape==kiru.swing.hud.CrosshairSettings.Shape.CROSS)require(parts.stream().noneMatch(p->p.x()<=0&&p.x()+p.w()>0&&p.y()<=0&&p.y()+p.h()>0),"Crosshair gap covered the aim point");
        }
        ch.normal.shape=kiru.swing.hud.CrosshairSettings.Shape.SQUARE;ch.normal.gap=0;ch.normal.length=1;ch.normal.thickness=5;
        require(kiru.swing.hud.CrosshairGeometry.parts(ch.normal).stream().allMatch(p->p.w()>0&&p.h()>0),"Thick small square generated inverted rectangles");
        var anchors=java.util.List.of(new kiru.swing.hud.PanelLayout.Bounds(69,174,201,234,1),new kiru.swing.hud.PanelLayout.Bounds(512,136,280,198,1));
        var packed=kiru.swing.hud.HudPacking.avoid(new kiru.swing.hud.PanelLayout.Bounds(552,80,238,205,1),anchors,800,450);
        require(anchors.stream().noneMatch(b->kiru.swing.hud.HudPacking.overlaps(packed,b,0)),"HUD spacing prevented a valid fit between manually positioned panels");
        require(packed.equals(kiru.swing.hud.HudPacking.avoid(new kiru.swing.hud.PanelLayout.Bounds(552,80,238,205,1),anchors,800,450)),"HUD packing is unstable for unchanged geometry");
        var moving=new kiru.swing.hud.HudAlignment.Box(103,47,40,20);
        var snap=kiru.swing.hud.HudAlignment.snap(moving,java.util.List.of(new kiru.swing.hud.HudAlignment.Box(100,80,40,20)),400,240,5);
        require(snap.x()==100&&snap.vertical()!=null,"HUD edge did not snap to neighbouring panel");
        var equal=kiru.swing.hud.HudAlignment.snap(new kiru.swing.hud.HudAlignment.Box(81,50,40,20),java.util.List.of(new kiru.swing.hud.HudAlignment.Box(10,50,30,20),new kiru.swing.hud.HudAlignment.Box(160,50,30,20)),400,240,5);
        require(equal.x()==80&&equal.gap()!=null&&equal.gap()==40,"Equal-spacing guide did not centre the gap");
        var vertical=kiru.swing.hud.HudAlignment.snap(new kiru.swing.hud.HudAlignment.Box(50,81,20,40),java.util.List.of(new kiru.swing.hud.HudAlignment.Box(50,10,20,30),new kiru.swing.hud.HudAlignment.Box(50,160,20,30)),400,240,5);
        require(vertical.y()==80&&vertical.verticalGap()!=null&&vertical.verticalGap()==40,"Equal vertical spacing failed");
        for(int mode=0;mode<6;mode++){var aligned=kiru.swing.hud.HudAlignment.align(moving,400,240,mode);require(aligned.x()>=0&&aligned.y()>=0&&aligned.x()+aligned.w()<=400&&aligned.y()+aligned.h()<=240,"HUD alignment moved outside the viewport");}

        var options=new Gson().fromJson("{}",UiOptions.class);options.sanitize();
        require(options.menuScale==1&&options.hudScale==1&&options.menuScaling==UiOptions.ScaleMode.ADAPTIVE&&options.hudScaling==UiOptions.ScaleMode.MINECRAFT,"Old config lost scale defaults");
        options.menuScale=Double.NaN;options.hudScale=99;options.menuScaling=null;options.hudScaling=null;options.sanitize();
        require(options.menuScale==1&&options.hudScale==1.5&&options.menuScaling==UiOptions.ScaleMode.ADAPTIVE&&options.hudScaling==UiOptions.ScaleMode.MINECRAFT,"Invalid scale options were not sanitized");
        options.hudScale=.8;options.hudScaling=UiOptions.ScaleMode.FIXED;
        require(Math.abs(UiScaling.hud(1600,800,options)*2-UiScaling.hud(1600,400,options)*4)<.00001,"Fixed HUD size changed with Minecraft scale");
        options.menuScale=.8;options.menuScaling=UiOptions.ScaleMode.FIXED;
        var smallRaster=UiScaling.raster(1918,1055,.72);
        require(smallRaster.scale()==1&&smallRaster.width()==2663&&smallRaster.height()==1465,"Sub-unit software raster clips the viewport");
        var largeRaster=UiScaling.raster(3840,2160,.4);
        require(largeRaster.scale()==1&&(long)largeRaster.width()*largeRaster.height()<=16777216&&largeRaster.width()<=8192,"Scaled surface exceeds the renderer budget");
        require(UiScaling.raster(1920,1080,1.5).equals(new UiScaling.Raster(1920,1080,1.5)),"High DPI raster changed");
        require(UiScaling.menu(1600,800,options)==.8&&UiScaling.menu(1600,400,options)==.8,"Fixed menu size changed with Minecraft scale");
        options.menuScaling=UiOptions.ScaleMode.MINECRAFT;
        require(UiScaling.menu(2560,1280,options)==1.6&&UiScaling.menu(2560,640,options)==3.2,"Minecraft menu scale was not followed");
        var scaledPanel=new kiru.swing.hud.PanelLayout();scaledPanel.positioned=true;scaledPanel.x=.5;scaledPanel.y=.5;
        var smaller=scaledPanel.bounds(800,450,200,100,10,10,.8);
        require(smaller.width()==160&&smaller.height()==80&&smaller.x()==320&&smaller.y()==185,"Global panel scale lost size or normalized position");
        options=new Gson().fromJson("{}",UiOptions.class);options.sanitize();
        require(options.cardStyle==SurfaceStyle.SOLID&&options.module("session").style==SurfaceStyle.INHERIT,"Old configs lost surface defaults");
        require(SurfaceStyle.choices().size()==7&&SurfaceStyle.TEXT.minimal()&&!SurfaceStyle.GLASS.minimal(),"Surface choices lost independent text mode");
        options.cardStyle=SurfaceStyle.GLASS;
        require(options.cardStyle("session")==SurfaceStyle.GLASS,"Module did not inherit global surface");
        options.module("session").style=SurfaceStyle.TEXT;
        require(options.cardStyle("session")==SurfaceStyle.TEXT,"Module surface override ignored");
        require(options.theme==UiOptions.Theme.VECTOR&&options.layout==UiOptions.Layout.STANDARD&&options.icons&&options.descriptions,"Fresh config did not receive the colorful interface while retaining layout and icons");
        options.theme=null;options.layout=null;options.accent="#aAbB22";options.radius=500;options.opacity=Double.NaN;options.dim=-100;options.modules=null;options.sanitize();
        require(options.accent.equals("AABB22")&&options.radius==12&&options.opacity==1&&options.dim==0&&options.modules!=null,"Interface choices not sanitised");
        options.module("session").favourite=true;options.module("session").alias="Mon minage";options.module("session").accent="BAD";options.module("session").style=SurfaceStyle.TEXT;options.sanitize();
        var restored=new Gson().fromJson(new Gson().toJson(options),UiOptions.class);restored.sanitize();
        require(restored.module("session").favourite&&restored.module("session").alias.equals("Mon minage")&&restored.module("session").accent.equals(ClientSkin.hex(ClientSkin.ACCENT)),"Per-module preferences not retained independently");
        for(var theme:UiOptions.Theme.values()){
            options.theme=theme;
            if(theme==UiOptions.Theme.PAPER)require((options.tint(ClientSkin.PANEL)&0xffffff)>0xd0d0d0,"Light theme kept a dark Vector surface");
            require((options.tint(0x80202020)>>>24)==128,"Theme changed surface transparency");
            require(options.tint(0xFFCC3377)==0xFFCC3377,"Theme recoloured a semantic rarity/accent colour");
            require(options.tint(options.text())==options.text()&&options.tint(options.line())==options.line(),"Palette applied twice to themed ink or borders");
            require(options.text()!=options.tint(0xFF14171C),"Theme has identical text and background");
        }
        for(var mode:UiOptions.Layout.values()){
            UiOptions.current=new UiOptions();UiOptions.current.layout=mode;
            for(int sw:new int[]{320,427,640,854,1280,1920})for(int sh:new int[]{240,300,360,480,720}){
                var hub=HubGeometry.fit(sw,sh);
                require(hub.x()>=0&&hub.y()>=0&&hub.x()+hub.width()<=sw&&hub.y()+hub.height()<=sh,"Hub layout escaped viewport");
                for(int i=0;i<hub.capacity();i++)require(hub.cardX(i)+hub.cardWidth()<=hub.contentX()+hub.contentWidth()&&hub.cardY(i)+hub.cardHeight()<=hub.y()+hub.height()-30,"Hub variant overlaps pane or footer");
                require(mode!=UiOptions.Layout.FOCUS||hub.sidebar()==0&&!hub.split()&&hub.columns()==1,"Focused hub overlaps sidebar or details");
                var form=MenuGeometry.fit(sw,sh);
                for(int i=0;i<form.rows();i++)require(form.rowY(i)+35<=form.y()+form.height()-46,"Dense settings overlap footer");
                var browser=FrontGeometry.browser(sw,sh);
                for(int i=0;i<browser.rows();i++)require(browser.listY()+(i+1)*browser.rowHeight()-6<=browser.footerY()-23,"Browser density overlaps pagination or actions");
                require(mode!=UiOptions.Layout.FOCUS||!browser.split(),"Focused browser retains the detail inspector");
                var gallery=ThemeGalleryGeometry.fit(sw,sh);
                for(int i=0;i<gallery.capacity();i++)require(gallery.cardX(i)+gallery.cardWidth()<=gallery.x()+gallery.width()-16&&gallery.cardY(i)+96<=gallery.y()+gallery.height()-42,"Theme preview overlaps footer");
                for(int count=2;count<=16;count++){
                    var front=FrontGeometry.menu(sw,sh,count);
                    for(int i=0;i<count;i++){
                        require(front.buttonX(i)+front.buttonWidth(i)<=front.x()+front.width()&&front.buttonY(i)+front.buttonHeight(i)<=front.y()+front.height()-6,"Native action lost in front layout variant");
                        for(int j=0;j<i;j++)require(front.buttonX(i)+front.buttonWidth(i)<=front.buttonX(j)||front.buttonX(j)+front.buttonWidth(j)<=front.buttonX(i)||front.buttonY(i)+front.buttonHeight(i)<=front.buttonY(j)||front.buttonY(j)+front.buttonHeight(j)<=front.buttonY(i),"Front layout variant actions overlap");
                    }
                }
                for(var kind:MenuRules.Kind.values()){
                    var menu=MenuRules.fit(sw,sh,kind,true);
                    require(menu.bodyY()+menu.rows()*(menu.cardHeight()+7)-7<=menu.y()+menu.height()-33,"Server layout variant overlaps its footer");
                    require(mode!=UiOptions.Layout.FOCUS||menu.detail()==0,"Focused server menu still reserves detail panel");
                }
            }
        }
        UiOptions.current=new UiOptions();
        var signatures=new java.util.HashSet<String>();
        for(var mode:UiOptions.Layout.values()){
            var hub=HubGeometry.fit(1280,720,mode);
            signatures.add(hub.width()+":"+hub.sidebar()+":"+hub.detailWidth()+":"+hub.columns()+":"+hub.cardHeight());
        }
        require(signatures.size()==8,"Layout choices do not have distinct geometry");
        require(restored.cardStyle==SurfaceStyle.GLASS&&restored.module("session").style==SurfaceStyle.TEXT,"Surface choices did not persist");
        var panel=new kiru.swing.hud.PanelLayout();panel.opacity=0;panel.background=false;panel.border=false;panel.rounded=false;
        var panelCopy=new Gson().fromJson(new Gson().toJson(panel),kiru.swing.hud.PanelLayout.class);
        require(panelCopy.opacity==0&&!panelCopy.background&&!panelCopy.border&&!panelCopy.rounded,"HUD styling did not survive a restart");
        var oldPanel=new Gson().fromJson("{\"scale\":0.85}",kiru.swing.hud.PanelLayout.class);
        require(oldPanel.style==SurfaceStyle.INHERIT,"Old panel did not inherit global HUD style");
        require(oldPanel.background&&oldPanel.border&&oldPanel.rounded&&oldPanel.opacity==1,"Old HUD files lost their background defaults");
        System.out.println("UI_CHECKS_PASSED 11 palettes, distinct module identities and bounded essential settings,, 8 distinct layouts, 7 surfaces, preview geometry, native actions, module overrides and HUD migration");
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
