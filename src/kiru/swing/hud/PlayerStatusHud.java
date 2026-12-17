package kiru.swing.hud;

import kiru.swing.ui.ClientSkin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;
import kiru.swing.web.WebHud;

public final class PlayerStatusHud {
    public static PlayerStatusSettings settings(){return PlayUiSettings.get().status;}
    public static boolean active(){var mc=Minecraft.getInstance();return !HudLayout.settings.pvpOverlay && kiru.swing.modules.RemoteModules.allowed("playerstatus")&&settings().enabled&&mc.level!=null&&mc.player!=null&&mc.getCameraEntity()==mc.player&&mc.gameMode!=null&&mc.gameMode.canHurtPlayer()&&!mc.gui.hud.isHidden();}
    public static boolean visible(){if(!active()||settings().hideAll||!HudLayout.panel(HudLayout.Widget.STATUS).visible)return false;var p=Minecraft.getInstance().player;var s=settings();return s.mainIndicators()>0||s.airVisible&&p.getAirSupply()<p.getMaxAirSupply()||s.mountVisible&&p.getVehicle() instanceof LivingEntity;}
    private static StatusGeometry.Layout layout(GuiGraphicsExtractor g){
        var mc=Minecraft.getInstance();var ui=PlayUiSettings.get();var p=mc.player;var s=settings();
        boolean off=ui.hotbarOffhand&&!p.getOffhandItem().isEmpty(),left=p.getMainArm().getOpposite()==net.minecraft.world.entity.HumanoidArm.LEFT;
        var hotbar=PlayUiGeometry.hotbar(ui.hotbarSize,ui.hotbarGap,off,left,mc.options.attackIndicator().get()==net.minecraft.client.AttackIndicatorStatus.HOTBAR);
        float scale=Math.min(1,(g.guiWidth()-12f)/hotbar.width());
        int body=ui.hotbar?(int)((9*ui.hotbarSize+8*ui.hotbarGap)*scale):182;
        int x=ui.hotbar?(int)((g.guiWidth()-hotbar.width()*scale)/2+hotbar.start()*scale):(g.guiWidth()-182)/2;
        int top=g.guiHeight()-(ui.hotbar?hotbar.height():22)-2;
        int extra=(s.airVisible&&p.getAirSupply()<p.getMaxAirSupply()?1:0)+(s.mountVisible&&p.getVehicle() instanceof LivingEntity?1:0);
        boolean web=kiru.swing.web.WebUi.enabled()&&kiru.swing.ui.UiOptions.current.webHud;
        int row=web?(s.layout==PlayerStatusSettings.Layout.FULL?32:23):(s.layout==PlayerStatusSettings.Layout.FULL?24:15);
        return StatusGeometry.rows(g.guiWidth(),g.guiHeight(),x,body,top,row,(s.mainIndicators()+1)/2,extra,s.offset);
    }
    public static int top(GuiGraphicsExtractor g){var box=HudLayout.bounds.get(HudLayout.Widget.STATUS);return box==null?layout(g).y():box.y();}
    public static int bottom(GuiGraphicsExtractor g){var layout=layout(g);return layout.y()+layout.height();}
    public static void draw(GuiGraphicsExtractor g){draw(g,false);}
    public static void draw(GuiGraphicsExtractor g,boolean preview){
        var mc=Minecraft.getInstance();var s=settings();
        if(mc.player==null||!kiru.swing.modules.RemoteModules.allowed("playerstatus")||!s.enabled||s.hideAll||!s.anyIndicators()||!preview&&(!visible()||!HudLayout.gameplay(mc.gui.screen())))return;
        Player p=mc.player;var l=layout(g);
        boolean mount=s.mountVisible&&p.getVehicle() instanceof LivingEntity,air=s.airVisible&&p.getAirSupply()<p.getMaxAirSupply();
        if(s.mainIndicators()==0&&!mount&&!air)return;
        String heart=p.hasEffect(MobEffects.POISON)?"poisoned_":p.hasEffect(MobEffects.WITHER)?"withered_":p.isFullyFrozen()?"frozen_":"";
        String hardcore=mc.level.getLevelData().isHardcore()?"hardcore_":"";
        String health=number(p.getHealth())+" / "+number(p.getMaxHealth())+(p.getAbsorptionAmount()>0?" +"+number(p.getAbsorptionAmount()):"");
        int healthColor=p.hasEffect(MobEffects.POISON)?0xFF9AA775:p.hasEffect(MobEffects.WITHER)?0xFFA5A0AE:p.isFullyFrozen()?0xFFACD4E6:color(s.health);
        if(WebHud.collecting()){
            var html=new StringBuilder("<div class='status-grid "+s.layout.name()+(s.mainIndicators()%2==1?" odd":"")+"'>");
            if(mount){var entity=(LivingEntity)p.getVehicle();html.append(webLane("heart/vehicle_full","Monture",number(entity.getHealth())+" / "+number(entity.getMaxHealth()),StatusGeometry.fraction(entity.getHealth(),entity.getMaxHealth()),0xFFA8B8CB,true));}
            if(air)html.append(webLane("air","Air",Math.max(0,p.getAirSupply())+" / "+p.getMaxAirSupply(),StatusGeometry.fraction(p.getAirSupply(),p.getMaxAirSupply()),0xFF91BED9,true));
            if(s.healthVisible)html.append(webLane("heart/"+heart+hardcore+"full","Santé",health,StatusGeometry.fraction(p.getHealth(),p.getMaxHealth()),healthColor,false));
            if(s.foodVisible)html.append(webLane(p.hasEffect(MobEffects.HUNGER)?"food_full_hunger":"food_full","Faim",p.getFoodData().getFoodLevel()+" / 20",StatusGeometry.fraction(p.getFoodData().getFoodLevel(),20),color(s.food),false));
            if(s.armorVisible)html.append(webLane("armor_full","Armure",Integer.toString(p.getArmorValue()),StatusGeometry.fraction(p.getArmorValue(),20),color(s.armor),false));
            if(s.xpVisible)html.append(webLane("","XP","Niv. "+p.experienceLevel,StatusGeometry.fraction(p.experienceProgress,1),color(s.xp),false));
            html.append("</div>");var box=HudLayout.place(HudLayout.Widget.STATUS,g,l.width(),l.height(),l.x(),l.y());WebHud.panel(HudLayout.Widget.STATUS,box,l.width(),l.height(),html.toString());return;
        }
        var box=HudLayout.place(HudLayout.Widget.STATUS,g,l.width(),l.height(),l.x(),l.y());g.pose().pushMatrix();
        try{g.pose().translate(box.x(),box.y());g.pose().scale(box.scale(),box.scale());UiTheme.panel(g,0,0,l.width(),l.height(),(float)s.opacity,true,PlayUiSettings.get().hotbarRounded);
            int x=3,y=3,w=l.width()-6,half=(w-5)/2,row=l.row(),index=0;
            if(mount){var entity=(LivingEntity)p.getVehicle();lane(g,x,y,w,row,"heart/vehicle_full","Monture",number(entity.getHealth()),StatusGeometry.fraction(entity.getHealth(),entity.getMaxHealth()),0xFFA8B8CB);y+=row;}
            if(air){lane(g,x,y,w,row,"air","Air",Math.max(0,p.getAirSupply())+" / "+p.getMaxAirSupply(),StatusGeometry.fraction(p.getAirSupply(),p.getMaxAirSupply()),0xFF91BED9);y+=row;}
            if(s.healthVisible){lane(g,x+(index%2)*(half+5),y+(index/2)*row,half,row,"heart/"+heart+hardcore+"full","Santé",health,StatusGeometry.fraction(p.getHealth(),p.getMaxHealth()),healthColor);index++;}
            if(s.foodVisible){lane(g,x+(index%2)*(half+5),y+(index/2)*row,half,row,"food_full","Faim",p.getFoodData().getFoodLevel()+" / 20",StatusGeometry.fraction(p.getFoodData().getFoodLevel(),20),color(s.food));index++;}
            if(s.armorVisible){lane(g,x+(index%2)*(half+5),y+(index/2)*row,half,row,"armor_full","Armure",Integer.toString(p.getArmorValue()),StatusGeometry.fraction(p.getArmorValue(),20),color(s.armor));index++;}
            if(s.xpVisible)lane(g,x+(index%2)*(half+5),y+(index/2)*row,half,row,"","Expérience","Niv. "+p.experienceLevel,StatusGeometry.fraction(p.experienceProgress,1),color(s.xp));
        }finally{g.pose().popMatrix();}
    }
    private static String webLane(String sprite,String title,String value,double fraction,int colour,boolean wide){
        String icon="";if(!sprite.isEmpty())icon=WebHud.sprite(sprite);
        var player=Minecraft.getInstance().player;String absorption=title.equals("Santé")&&player.getAbsorptionAmount()>0?"<i class='status-absorption' style='width:"+StatusGeometry.fraction(player.getAbsorptionAmount(),player.getMaxHealth())*100+"%'></i>":"";
        return "<div class='status-lane"+(wide?" wide":"")+"' style='--lane:#"+String.format("%06x",colour&0xFFFFFF)+"'><div class='status-title'>"+icon+"<span>"+WebHud.text(title)+"</span>"+(settings().numbers?"<strong>"+WebHud.text(value)+"</strong>":"")+"</div><div class='status-track'><b style='width:"+Math.clamp(fraction*100,0,100)+"%'></b>"+absorption+"</div></div>";
    }
    private static int color(String hex){return 0xFF000000|Integer.parseInt(hex,16);}
    private static String number(float n){return n==(int)n?Integer.toString((int)n):String.format(java.util.Locale.FRANCE,"%.1f",n);}
    private static void lane(GuiGraphicsExtractor g,int x,int y,int w,int h,String sprite,String title,String value,double fraction,int color){
        boolean full=settings().layout==PlayerStatusSettings.Layout.FULL;
        if(!sprite.isEmpty())g.blitSprite(RenderPipelines.GUI_TEXTURED,Identifier.withDefaultNamespace("hud/"+sprite),x+4,y+(full?6:1),9,9);
        else UiTheme.label(g,"XP",x+4,y+(full?8:2),14,.65f,color,false);
        int textX=x+17,available=w-22;
        if(full){UiTheme.label(g,title,textX,y+2,available,.6f,UiTheme.MUTED,false);if(settings().numbers)UiTheme.label(g,value,textX,y+10,available,.75f,UiTheme.TEXT,false);}
        else if(settings().numbers)UiTheme.label(g,value,textX,y+1,available,.7f,UiTheme.TEXT,false);
        UiTheme.rounded(g,x+4,y+h-4,w-8,2,ClientSkin.RAISED);
        int fill=(int)Math.round((w-8)*fraction);if(fill>0)UiTheme.rounded(g,x+4,y+h-4,fill,2,color);
    }

    public static void contextual(ContextualBar bar,GuiGraphicsExtractor g,DeltaTracker dt,boolean background){
        if(!active()){if(background)bar.extractBackground(g,dt);else bar.extractRenderState(g,dt);return;}
        if(settings().hideAll||bar instanceof ExperienceBar||!settings().mountVisible)return;
        g.pose().pushMatrix();try{if(visible()&&!HudLayout.panel(HudLayout.Widget.STATUS).positioned)g.pose().translate(0,top(g)-g.guiHeight()+21);if(background)bar.extractBackground(g,dt);else bar.extractRenderState(g,dt);}finally{g.pose().popMatrix();}
    }
}
