package kiru.swing.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;

public final class PlayerStatusHud {
    public static PlayerStatusSettings settings(){return PlayUiSettings.get().status;}
    public static boolean active(){var mc=Minecraft.getInstance();return kiru.swing.modules.RemoteModules.allowed("playerstatus")&&settings().enabled&&mc.level!=null&&mc.player!=null&&mc.getCameraEntity()==mc.player&&mc.gameMode!=null&&mc.gameMode.canHurtPlayer()&&!mc.gui.hud.isHidden();}
    private static StatusGeometry.Layout layout(GuiGraphicsExtractor g){
        var mc=Minecraft.getInstance();var ui=PlayUiSettings.get();var p=mc.player;
        boolean off=ui.hotbarOffhand&&!p.getOffhandItem().isEmpty(),left=p.getMainArm().getOpposite()==net.minecraft.world.entity.HumanoidArm.LEFT;
        var hotbar=PlayUiGeometry.hotbar(ui.hotbarSize,ui.hotbarGap,off,left,mc.options.attackIndicator().get()==net.minecraft.client.AttackIndicatorStatus.HOTBAR);
        float scale=Math.min(1,(g.guiWidth()-12f)/hotbar.width());
        int body=ui.hotbar?(int)((9*ui.hotbarSize+8*ui.hotbarGap)*scale):182;
        int x=ui.hotbar?(int)((g.guiWidth()-hotbar.width()*scale)/2+hotbar.start()*scale):(g.guiWidth()-182)/2;
        int top=g.guiHeight()-(ui.hotbar?hotbar.height():22)-2;
        int extra=(p.getAirSupply()<p.getMaxAirSupply()?1:0)+(p.getVehicle() instanceof LivingEntity?1:0);
        return StatusGeometry.fit(g.guiWidth(),g.guiHeight(),x,body,top,settings().layout==PlayerStatusSettings.Layout.FULL,extra,settings().offset);
    }
    public static int top(GuiGraphicsExtractor g){return layout(g).y();}
    public static void draw(GuiGraphicsExtractor g){
        if(!active())return;var mc=Minecraft.getInstance();Player p=mc.player;var s=settings();var l=layout(g);
        UiTheme.panel(g,l.x(),l.y(),l.width(),l.height(),(float)s.opacity,true,PlayUiSettings.get().hotbarRounded);
        int x=l.x()+3,y=l.y()+3,w=l.width()-6,half=(w-5)/2,row=l.row();
        if(p.getVehicle() instanceof LivingEntity mount){lane(g,x,y,w,row,"heart/vehicle_full","Monture",number(mount.getHealth())+" / "+number(mount.getMaxHealth()),StatusGeometry.fraction(mount.getHealth(),mount.getMaxHealth()),0xFFA8B8CB);y+=row;}
        if(p.getAirSupply()<p.getMaxAirSupply()){lane(g,x,y,w,row,"air","Air",Math.max(0,p.getAirSupply())+" / "+p.getMaxAirSupply(),StatusGeometry.fraction(p.getAirSupply(),p.getMaxAirSupply()),0xFF91BED9);y+=row;}
        String heart=p.hasEffect(MobEffects.POISON)?"poisoned_":p.hasEffect(MobEffects.WITHER)?"withered_":p.isFullyFrozen()?"frozen_":"";
        String hardcore=mc.level.getLevelData().isHardcore()?"hardcore_":"";
        String health=number(p.getHealth())+" / "+number(p.getMaxHealth())+(p.getAbsorptionAmount()>0?" +"+number(p.getAbsorptionAmount()):"");
        int healthColor=p.hasEffect(MobEffects.POISON)?0xFF9AA775:p.hasEffect(MobEffects.WITHER)?0xFFA5A0AE:p.isFullyFrozen()?0xFFACD4E6:color(s.health);
        lane(g,x,y,half,row,"heart/"+heart+hardcore+"full","Sant\u00e9",health,StatusGeometry.fraction(p.getHealth(),p.getMaxHealth()),healthColor);
        if(p.getAbsorptionAmount()>0){int gold=Math.max(1,(int)Math.min(half-8,(half-8)*StatusGeometry.fraction(p.getAbsorptionAmount(),p.getMaxHealth())));g.fill(x+4,y+row-2,x+4+gold,y+row-1,0xFFE5C471);}
        lane(g,x+half+5,y,w-half-5,row,p.hasEffect(MobEffects.HUNGER)?"food_full_hunger":"food_full","Faim",p.getFoodData().getFoodLevel()+" / 20",StatusGeometry.fraction(p.getFoodData().getFoodLevel(),20),color(s.food));
        y+=row;
        lane(g,x,y,half,row,"armor_full","Armure",Integer.toString(p.getArmorValue()),StatusGeometry.fraction(p.getArmorValue(),20),color(s.armor));
        lane(g,x+half+5,y,w-half-5,row,"","Exp\u00e9rience","Niv. "+p.experienceLevel,StatusGeometry.fraction(p.experienceProgress,1),color(s.xp));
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
        UiTheme.rounded(g,x+4,y+h-4,w-8,2,0xFF303740);
        int fill=(int)Math.round((w-8)*fraction);if(fill>0)UiTheme.rounded(g,x+4,y+h-4,fill,2,color);
    }
    public static void contextual(ContextualBar bar,GuiGraphicsExtractor g,DeltaTracker dt,boolean background){
        if(!active()){if(background)bar.extractBackground(g,dt);else bar.extractRenderState(g,dt);return;}
        if(bar instanceof ExperienceBar)return;
        g.pose().pushMatrix();
        try{g.pose().translate(0,top(g)-g.guiHeight()+21);if(background)bar.extractBackground(g,dt);else bar.extractRenderState(g,dt);}finally{g.pose().popMatrix();}
    }
}
