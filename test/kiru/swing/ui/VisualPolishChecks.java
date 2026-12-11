package kiru.swing.ui;

import kiru.swing.modules.PreviewOrbit;

public final class VisualPolishChecks {
    public static void main(String[] args){
        var loreSource=net.minecraft.network.chat.Component.literal("Pioche ").withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0xABCDEF).withBold(true)).append(net.minecraft.network.chat.Component.literal("\ue100")).append(net.minecraft.network.chat.Component.literal(" Modele").withStyle(net.minecraft.network.chat.Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(net.minecraft.resources.Identifier.parse("nexo:rank")))));
        var out=new StringBuilder();var glyphCount=new int[1];
        RpgSurfaces.typography(loreSource).accept((index,style,code)->{
            out.appendCodePoint(code);glyphCount[0]++;
            require(style.getColor()!=null&&style.getColor().getValue()==0xABCDEF&&style.isBold(),"Lore lost server colour or emphasis");
            var id=((net.minecraft.network.chat.FontDescription.Resource)style.getFont()).id().toString();
            if(code==0xE100)require(id.equals("minecraft:default"),"Server glyph moved into the UI font");
            else if(glyphCount[0]<=7)require(id.equals("kiru:ui"),"Normal lore did not use smooth typography");
            else require(id.equals("nexo:rank"),"Explicit server font was overwritten");
            return true;
        });
        require(out.toString().equals(loreSource.getString())&&glyphCount[0]==loreSource.getString().codePointCount(0,loreSource.getString().length()),"Lore characters changed");
        require(LoreSections.classify("Niveau : 100/100")==LoreSections.Kind.STAT&&LoreSections.classify("Conditions d’évolution")==LoreSections.Kind.REQUIREMENT&&LoreSections.classify("Clic droit pour ouvrir")==LoreSections.Kind.ACTION,"Equipment sections did not recognise server lore");
        require(LoreSections.progress("Niveau : 50 / 100").orElseThrow()==.5&&LoreSections.progress("Objectif : 0/3").orElseThrow()==0,"Lore progress did not reflect server values");
        for(String invalid:java.util.List.of("3/0","4/3","12.5/30","sans objectif"))require(LoreSections.progress(invalid).isEmpty(),"Invalid lore became a progress bar");
        long start=1_000_000_000L;
        for(int fps:new int[]{20,30,60,144,240}){
            var scroll=new SmoothScroll();scroll.range(1200,240);scroll.step(start,true,180);
            require(scroll.wheel(-1,40,start),"Wheel input ignored");require(scroll.target()==80,"Wheel did not accumulate a row target");
            double previous=0;
            for(int frame=1;frame<=fps;frame++){double value=scroll.step(start+(long)(frame*1e9/fps),true,180);require(value>=previous&&value<=80,"Scroll overshot or reversed");previous=value;}
            require(Math.abs(scroll.position()-80)<.1,"Scroll did not settle at a different frame rate");
            scroll.wheel(-100,40,start+1_000_000_000L);require(scroll.target()==960,"Scroll escaped bottom");
            scroll.range(100,240);require(scroll.target()==0&&scroll.position()==0,"Filtering retained an invalid offset");
            scroll.range(1200,240);scroll.wheel(-2,40,start+2_000_000_000L);scroll.step(start+2_100_000_000L,false,180);require(scroll.position()==160,"Reduced motion still glided");
            require(scroll.visibility(start+2_000_000_000L)==1&&scroll.visibility(start+4_000_000_000L)==0,"Scrollbar did not fade");
        }
        var panel=new HudSizeMotion(236,120);panel.size(236,200,start,true);var mid=panel.size(236,200,start+80_000_000L,true);require(mid.height()>120&&mid.height()<200,"HUD jumped to its new size");
        var reverse=panel.size(236,100,start+80_000_000L,true);require(reverse.height()==mid.height(),"Interrupted HUD resize jumped");require(panel.size(236,100,start+300_000_000L,true).height()==100,"HUD did not finish shrinking");require(panel.size(300,180,start+310_000_000L,false).height()==180,"Editor geometry still animated");
        for(int sw:new int[]{320,640,854,1920})for(int sh:new int[]{240,360,1080})for(var source:java.util.List.of(new TooltipGeometry.Rect(20,20,80,24),new TooltipGeometry.Rect(sw-100,sh-40,80,24),new TooltipGeometry.Rect(sw/2-20,sh/2,40,24))){
            var tip=TooltipGeometry.place(sw,sh,160,90,source.x()+5,source.y()+5,source);require(tip.x()>=0&&tip.y()>=0&&tip.x()+tip.width()<=sw&&tip.y()+tip.height()<=sh,"Tooltip escaped viewport");require(!tip.overlaps(source),"Tooltip covered its source despite available room");
        }
        var orbit=new PreviewOrbit();orbit.drag(100,20);float target=orbit.yaw;orbit.view(start,true);var view=orbit.view(start+20_000_000L,true);require(view.yaw()>-25&&view.yaw()<target&&orbit.yaw==target,"Preview camera jumped or changed the input target");require(orbit.view(start+40_000_000L,false).yaw()==target,"Reduced-motion preview still animated");
        var defaults=new com.google.gson.Gson().fromJson("{}",UiOptions.class);defaults.sanitize();require(defaults.smoothScrolling&&defaults.hudResize&&defaults.styledTooltips&&defaults.softSurfaces,"Existing configs did not receive visual defaults");
        for(int count:new int[]{7,10,16}){
            for(int gap:new int[]{2,4,6,7,12}){
                var catalogue=new ListScroll();
                int viewport=5*51-gap;
                catalogue.prepare(0,count*3,3,51,viewport);
                int last=catalogue.wheel(-1000);
                require(last==Math.ceilDiv(count,5)-1,"Catalogue wheel and pager disagree");
                double bottom=catalogue.motion.target();
                for(int refresh=0;refresh<8;refresh++)catalogue.prepare(last,count*3,3,51,viewport);
                require(bottom==catalogue.motion.max()&&bottom==catalogue.motion.target(),"Refresh pulled the catalogue back up");
            }
            var list=new ListScroll();list.prepare(0,count,1,24,114);int page=list.wheel(-100);require(page==(count+4)/5-1,"Wheel at bottom reports the wrong page");
            list.pageButton();list.prepare(1,count,1,24,114);require(list.motion.target()==Math.min(120,list.motion.max()),"Page button drifted into the preceding row");
        }
        var grid=new ListScroll();
        grid.prepare(0,90,5,40,153);
        grid.motion.snap(150);
        var saved=grid.position();
        grid.prepare(0,90,3,32,89);
        int restoredPage=grid.restore(saved);
        require(grid.motion.position()==184,"Resized grid lost the leading product or fractional row");
        grid.prepare(restoredPage,90,3,32,89);
        require(grid.motion.target()==184,"Refresh moved the restored catalogue");
        grid.revealItem(89);require(grid.motion.target()==grid.motion.max(),"End key left last row clipped");
        var end=grid.position();
        grid.prepare(0,90,2,44,125);grid.restore(end);
        require(grid.motion.position()==grid.motion.max(),"Search interrupted a scroll to the last row");
        grid.revealItem(0);require(grid.motion.target()==0,"Home key left first row clipped");
        System.out.println("VISUAL_POLISH_CHECKS_PASSED bounded scrolling, grid position restoration, accurate page navigation, fading bars, reversible HUD sizes and tooltip placement");
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
