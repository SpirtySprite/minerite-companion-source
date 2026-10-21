package kiru.swing.ui;

import kiru.swing.hud.UiTheme;
import kiru.swing.hud.PlayUiSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import kiru.swing.compat.NativeInput;


public final class ShulkerPreview {
    private static final HoldPreviewSession session=new HoldPreviewSession();
    private static Screen offeredScreen;private static ItemStack offered=ItemStack.EMPTY,source=ItemStack.EMPTY;
    private static long offeredAt;private static int offeredX,offeredY;
    private static NonNullList<ItemStack> contents=NonNullList.withSize(27,ItemStack.EMPTY);
    private static ShulkerPreviewGeometry geometry;
    private static boolean drawing,childTooltip,known,restoredFrame;
    private static final java.util.Set<Integer> capturedButtons=new java.util.HashSet<>();
    public static boolean shulker(ItemStack item){return item!=null&&!item.isEmpty()&&item.getItem() instanceof BlockItem block&&block.getBlock() instanceof ShulkerBoxBlock;}
    public static NonNullList<ItemStack> contents(ItemStack item){
        var result=NonNullList.withSize(27,ItemStack.EMPTY);var data=item.get(DataComponents.CONTAINER);if(data!=null)data.copyInto(result);return result;
    }
    public static boolean offer(ItemStack item,int x,int y){
        if(drawing)return false;
        var mc=Minecraft.getInstance();if(session.active())return true;
        if(mc.level==null||mc.gui.screen()==null||!PlayUiSettings.get().shulkerPreview)return false;
        if(shulker(item)){offered=item;offeredScreen=mc.gui.screen();offeredX=x;offeredY=y;offeredAt=System.nanoTime();}else clearOffer();
        return false;
    }
    private static void clearOffer(){offered=ItemStack.EMPTY;offeredScreen=null;offeredAt=0;}
    private static boolean shift(){var mc=Minecraft.getInstance();return kiru.swing.compat.NativeInput.keyDown(mc.getWindow(),com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT)||kiru.swing.compat.NativeInput.keyDown(mc.getWindow(),com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT);}
    public static boolean active(Screen screen){return session.active(screen);}
    public static boolean suppressTooltip(){return session.active()&&!childTooltip;}
    public static boolean suppressRegistration(){return session.active()&&!drawing;}
    private static int sw(){return Minecraft.getInstance().getWindow().getGuiScaledWidth();}
    private static int sh(){return Minecraft.getInstance().getWindow().getGuiScaledHeight();}
    private static void warp(double gx,double gy){
        var mc=Minecraft.getInstance();var window=mc.getWindow();

        double rawX=gx*Math.max(1,window.getScreenWidth())/Math.max(1,sw()),rawY=gy*Math.max(1,window.getScreenHeight())/Math.max(1,sh());
        var access=(kiru.swing.mixin.PreviewMouseAccessor)mc.mouseHandler;access.companion$previewX(rawX);access.companion$previewY(rawY);
        mc.mouseHandler.setIgnoreFirstMove();NativeInput.cursor(window.handle(),rawX,rawY);
    }
    private static void close(boolean restore){
        var mc=Minecraft.getInstance();var original=session.release(mc.gui.screen(),sw(),sh(),restore);
        geometry=null;source=ItemStack.EMPTY;contents=NonNullList.withSize(27,ItemStack.EMPTY);childTooltip=false;clearOffer();
        if(original!=null&&mc.isWindowActive()&&!mc.mouseHandler.isMouseGrabbed())warp(original.x(),original.y());
    }
    public static void changed(Screen screen){if(session.active()&&!session.active(screen))close(false);capturedButtons.clear();clearOffer();}
    public static boolean click(Screen screen,int button){if(!capture(screen))return false;capturedButtons.add(button);return true;}
    public static boolean mouseRelease(Screen screen,int button){boolean held=capturedButtons.remove(button);return capture(screen)||held;}
    public static boolean drag(Screen screen){return capture(screen)||!capturedButtons.isEmpty();}
    public static boolean capture(Screen screen){
        boolean was=session.active(screen);update(screen,false);return was||session.active(screen);
    }
    public static boolean key(Screen screen,int key){
        boolean was=session.active(screen);update(screen,key==com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT||key==com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT);
        if(session.active(screen)&&key==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE){session.dismiss();close(true);}
        return was||session.active(screen);
    }
    public static void frame(Screen screen){update(screen,true);childTooltip=false;}
    private static void update(Screen screen,boolean allowOpen){
        var mc=Minecraft.getInstance();boolean held=shift();
        if(!held)session.shiftReleased();
        if(session.active()){
            if(!session.active(screen)||mc.level==null||!PlayUiSettings.get().shulkerPreview||!mc.isWindowActive()){close(false);return;}
            if(!held){close(true);return;}
            var original=session.original(sw(),sh());geometry=ShulkerPreviewGeometry.fit(sw(),sh(),(int)original.x(),(int)original.y());
            double mx=mc.mouseHandler.getScaledXPos(mc.getWindow()),my=mc.mouseHandler.getScaledYPos(mc.getWindow());
            double cx=geometry.clampX(mx),cy=geometry.clampY(my);if(cx!=mx||cy!=my)warp(cx,cy);return;
        }
        if(!allowOpen||!held||!mc.isWindowActive()||mc.level==null||!PlayUiSettings.get().shulkerPreview||screen!=offeredScreen||System.nanoTime()-offeredAt>150_000_000L)return;
        if(mc.player==null||!mc.player.containerMenu.getCarried().isEmpty())return;
        double mx=mc.mouseHandler.getScaledXPos(mc.getWindow()),my=mc.mouseHandler.getScaledYPos(mc.getWindow());
        if(Math.abs(mx-offeredX)>3||Math.abs(my-offeredY)>3||!session.open(screen,mx,my,sw(),sh()))return;
        source=offered.copy();known=source.get(DataComponents.CONTAINER)!=null;contents=contents(source);geometry=ShulkerPreviewGeometry.fit(sw(),sh(),(int)mx,(int)my);
        warp(geometry.slotX(13)+geometry.cell()/2.0,geometry.slotY(13)+geometry.cell()/2.0);
    }
    public static int menuX(Screen screen,int fallback){boolean was=session.active(screen);frame(screen);restoredFrame=was&&!session.active();return session.active(screen)?(int)session.original(sw(),sh()).x():restoredFrame?(int)Minecraft.getInstance().mouseHandler.getScaledXPos(Minecraft.getInstance().getWindow()):fallback;}
    public static int menuY(Screen screen,int fallback){return session.active(screen)?(int)session.original(sw(),sh()).y():restoredFrame?(int)Minecraft.getInstance().mouseHandler.getScaledYPos(Minecraft.getInstance().getWindow()):fallback;}
    public static void draw(Screen screen,GuiGraphicsExtractor g){
        if(!session.active(screen)||geometry==null)return;var mc=Minecraft.getInstance();var b=geometry;
        int mx=(int)mc.mouseHandler.getScaledXPos(mc.getWindow()),my=(int)mc.mouseHandler.getScaledYPos(mc.getWindow());
        g.nextStratum();g.pose().pushMatrix();drawing=true;
        try{
            g.pose().identity();UiTheme.shadow(g,b.x(),b.y(),b.width(),b.height(),1);UiTheme.panel(g,b.x(),b.y(),b.width(),b.height(),1);
            g.item(source,b.x()+9,b.y()+6);g.text(mc.font,net.minecraft.locale.Language.getInstance().getVisualOrder(mc.font.substrByWidth(source.getHoverName(),b.width()-40)),b.x()+31,b.y()+9,UiTheme.TEXT,false);
            int slot=b.slot(mx,my);
            for(int i=0;i<27;i++){
                int x=b.slotX(i),y=b.slotY(i);UiTheme.rounded(g,x,y,b.cell()-1,b.cell()-1,i==slot?0xFF414953:0xFF242A33);
                var item=contents.get(i);if(item.isEmpty())continue;float scale=Math.min(1,(b.cell()-4)/16f);g.pose().pushMatrix();try{g.pose().translate(x+2,y+2);g.pose().scale(scale,scale);g.item(item,0,0);g.itemDecorations(mc.font,item,0,0);}finally{g.pose().popMatrix();}
            }
            if(!known){UiTheme.rounded(g,b.x()+6,b.y()+38,b.width()-12,38,0xF0191D24);UiTheme.label(g,"Contenu non transmis",b.x()+12,b.y()+44,b.width()-24,.9f,UiTheme.TEXT,true);UiTheme.label(g,"par le serveur",b.x()+12,b.y()+59,b.width()-24,.8f,UiTheme.MUTED,false);}
            UiTheme.label(g,"Relâchez Maj pour fermer",b.x()+9,b.y()+b.height()-15,b.width()-18,.8f,UiTheme.MUTED,false);
            if(known&&slot>=0&&!contents.get(slot).isEmpty()){
                childTooltip=true;TooltipPainter.anchor(b.slotX(slot),b.slotY(slot),b.cell(),b.cell());g.setTooltipForNextFrame(mc.font,contents.get(slot),mx,my);
            }
        }finally{drawing=false;g.pose().popMatrix();}
    }
    private ShulkerPreview(){}
}
