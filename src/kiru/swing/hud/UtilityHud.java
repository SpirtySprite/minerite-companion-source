package kiru.swing.hud;

import java.util.Locale;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;


public final class UtilityHud {
    private static KeyMapping inventoryKey;
    public static void initialize(KeyMapping.Category category) {
        inventoryKey=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiru.inventory_preview",com.mojang.blaze3d.platform.InputConstants.KEY_I,category));
    }
    public static String binding(){return inventoryKey==null?"I":inventoryKey.getTranslatedKeyMessage().getString();}
    private static boolean held(){
        if(inventoryKey==null)return false;
        var mc=Minecraft.getInstance();if(!mc.isWindowActive())return false;
        var key=KeyMappingHelper.getBoundKeyOf(inventoryKey);
        if(key.getValue()<0)return false;
        return key.getType()==com.mojang.blaze3d.platform.InputConstants.Type.MOUSE
            ?kiru.swing.compat.NativeInput.mouseButton(mc.getWindow().handle(),key.getValue())==1
            :kiru.swing.compat.NativeInput.keyDown(mc.getWindow(),key.getValue());
    }
    public static void draw(GuiGraphicsExtractor g,boolean preview){
        var mc=Minecraft.getInstance();if(mc.player==null||!preview&&(mc.gui.hud.isHidden()||mc.gui.screen()!=null))return;
        if(kiru.swing.modules.RemoteModules.allowed("fps")&&(preview||HudLayout.settings.fps.visible))text(g,HudLayout.Widget.FPS,new String[]{mc.getFps()+" FPS"},10,preview?78:10);
        if(kiru.swing.modules.RemoteModules.allowed("coordinates")&&(preview||HudLayout.settings.coordinates.visible)){
            var p=mc.player;var lines=new java.util.ArrayList<String>();
            lines.add("X "+UtilityRules.position(p.getX(),HudLayout.settings.coordinateDecimals)+"   Y "+UtilityRules.position(p.getY(),HudLayout.settings.coordinateDecimals)+"   Z "+UtilityRules.position(p.getZ(),HudLayout.settings.coordinateDecimals));
            if(HudLayout.settings.coordinateAngles)lines.add(String.format(Locale.ROOT,"Yaw %.1f   Pitch %.1f",kiru.swing.modules.ViewTarget.wrapYaw(p.getYRot()),p.getXRot()));
            if(HudLayout.settings.coordinateFacing)lines.add(switch(p.getDirection()){case NORTH->"NORD";case SOUTH->"SUD";case EAST->"EST";case WEST->"OUEST";default->p.getDirection().getName();});
            text(g,HudLayout.Widget.COORDINATES,lines.toArray(String[]::new),10,preview?112:43);
        }
        if(kiru.swing.modules.RemoteModules.allowed("inventory")&&(preview||HudLayout.settings.inventory.visible&&held()))inventory(g,preview);
    }
    private static void text(GuiGraphicsExtractor g,HudLayout.Widget widget,String[] lines,int x,int y){
        var font=Minecraft.getInstance().font;int width=24;
        for(var line:lines)width=Math.max(width,font.width(line)+20);
        if(kiru.swing.web.WebHud.collecting())width=widget==HudLayout.Widget.FPS?78:260;
        int height=14+lines.length*13;var box=HudLayout.place(widget,g,width,height,x,y);
        if(kiru.swing.web.WebHud.collecting()){var html=new StringBuilder();for(var line:lines)html.append("<div class='coordinate'>").append(kiru.swing.web.WebHud.text(line)).append("</div>");kiru.swing.web.WebHud.panel(widget,box,width,height+7,html.toString());return;}
        g.pose().pushMatrix();try{g.pose().translate(box.x(),box.y());g.pose().scale(box.scale(),box.scale());HudLayout.background(g,widget,width,height);
            for(int i=0;i<lines.length;i++)kiru.swing.i18n.FrenchUI.draw(g,font,lines[i],10,8+i*13,i==0?UiTheme.TEXT:UiTheme.MUTED,false);
        }finally{kiru.swing.hud.HudLayout.end(g);g.pose().popMatrix();}
    }
    private static void inventory(GuiGraphicsExtractor g,boolean preview){
        var mc=Minecraft.getInstance();int rows=HudLayout.settings.inventoryHotbar?4:3,width=198,height=30+rows*20;
        var size=HudLayout.settings.inventory.bounds(g.guiWidth(),g.guiHeight(),width,height,0,0);
        var box=HudLayout.place(HudLayout.Widget.INVENTORY,g,width,height,(g.guiWidth()-size.width())/2,g.guiHeight()-size.height()-(preview?84:42));
        if(kiru.swing.web.WebHud.collecting()){var html=new StringBuilder(kiru.swing.web.WebHud.header("Inventaire",""));html.append("<div class='inventory-grid'>");for(int row=0;row<rows;row++)for(int col=0;col<9;col++)html.append("<div class='slot'>").append(kiru.swing.web.WebHud.icon(mc.player.getInventory().getItem(UtilityRules.inventorySlot(row,col)),true)).append("</div>");html.append("</div>");kiru.swing.web.WebHud.panel(HudLayout.Widget.INVENTORY,box,width,height+20,html.toString());return;}
        g.pose().pushMatrix();try{g.pose().translate(box.x(),box.y());g.pose().scale(box.scale(),box.scale());HudLayout.background(g,HudLayout.Widget.INVENTORY,width,height);
            UiTheme.title(g,mc.font,"Inventory",10,10,.85f,UiTheme.MUTED);
            for(int row=0;row<rows;row++)for(int col=0;col<9;col++){
                int x=9+col*20,y=26+row*20;UiTheme.rounded(g,x,y,19,19,0xFF292929);
                var stack=mc.player.getInventory().getItem(UtilityRules.inventorySlot(row,col));
                g.item(stack,x+2,y+1);g.itemDecorations(mc.font,stack,x+2,y+1);
            }
        }finally{kiru.swing.hud.HudLayout.end(g);g.pose().popMatrix();}
    }
}
