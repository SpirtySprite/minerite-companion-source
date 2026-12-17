package kiru.swing.hud;

import kiru.swing.ui.ClientSkin;
import kiru.swing.web.WebHud;

import java.util.Locale;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;


public final class UtilityHud {
    private static KeyMapping inventoryKey;
    public static void initialize(KeyMapping.Category category) {
        inventoryKey=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector.inventory_preview",com.mojang.blaze3d.platform.InputConstants.KEY_I,category));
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
        var mc=Minecraft.getInstance();if(mc.player==null||!preview&&(mc.gui.hud.isHidden()||!HudLayout.gameplay(mc.gui.screen())&&!WebHud.behindMenu()))return;
        boolean examples = preview && (!(mc.gui.screen() instanceof HudEditor editor) || editor.examples());
        boolean fps = kiru.swing.modules.RemoteModules.allowed("fps") && (preview ? HudLayout.previewWidget(HudLayout.Widget.FPS) : HudLayout.settings.fps.visible);
        boolean bps = kiru.swing.modules.RemoteModules.allowed("bps") && (preview ? HudLayout.previewWidget(HudLayout.Widget.BPS) : HudLayout.settings.bps.visible);
        double multiplier = kiru.swing.ui.UiScaling.hud(mc.getWindow().getWidth(),g.guiWidth(),kiru.swing.ui.UiOptions.current);
        int startY = examples ? 78 : 10;
        int nextY = startY;
        if(fps){
            metric(g,HudLayout.Widget.FPS,Integer.toString(examples ? 144 : mc.getFps()),"FPS","",10,startY);
            var layout=HudLayout.settings.fps;
            if(!layout.positioned){
                var size=layout.bounds(g.guiWidth(),g.guiHeight(),94,26,10,startY,multiplier);
                nextY+=size.height()+3;
            }
        }
        if(bps){
            String value=String.format(Locale.ROOT,"%.1f",examples?128.5:MiningRateHud.average());
            String detail=String.format(Locale.FRANCE,"%,d blocs · 30 s",examples?3855:MiningRateHud.blocks());
            if(!preview && HudLayout.settings.pvpOverlay)detail="";
            int w=metricWidth(value,"BPS",detail);
            var layout=HudLayout.settings.bps;
            var size=layout.bounds(g.guiWidth(),g.guiHeight(),w,detail.isEmpty()?26:34,10,nextY,multiplier);
            metric(g,HudLayout.Widget.BPS,value,"BPS",detail,10,nextY);
            if(!layout.positioned)nextY+=size.height()+3;
        }
        StaffHud.draw(g,preview,nextY);
        if(kiru.swing.modules.RemoteModules.allowed("coordinates")&&(preview?HudLayout.previewWidget(HudLayout.Widget.COORDINATES):HudLayout.settings.coordinates.visible)){
            var player = mc.player;
            String[] axes = {UtilityRules.position(player.getX(), HudLayout.settings.coordinateDecimals),
                    UtilityRules.position(player.getY(), HudLayout.settings.coordinateDecimals),
                    UtilityRules.position(player.getZ(), HudLayout.settings.coordinateDecimals)};
            String angles = HudLayout.settings.coordinateAngles ? String.format(Locale.ROOT, "Yaw %.1f°   Pitch %.1f°",
                    kiru.swing.modules.ViewTarget.wrapYaw(player.getYRot()), player.getXRot()) : "";
            String facing = HudLayout.settings.coordinateFacing ? switch (player.getDirection()) {
                case NORTH -> "Nord"; case SOUTH -> "Sud"; case EAST -> "Est"; case WEST -> "Ouest";
                default -> player.getDirection().getName();
            } : "";
            boolean compact=!preview && HudLayout.settings.pvpOverlay;
            var coordinates=HudLayout.settings.coordinates.bounds(g.guiWidth(),g.guiHeight(),189,32,0,startY,multiplier);
            int center=(g.guiWidth()-coordinates.width())/2;
            int metricWidth=Math.max(HudLayout.settings.fps.bounds(g.guiWidth(),g.guiHeight(),94,26,0,0,multiplier).width(),
                HudLayout.settings.bps.bounds(g.guiWidth(),g.guiHeight(),118,34,0,0,multiplier).width());
            boolean fits=center>=metricWidth+20;
            coordinates(g,axes,compact?"":angles,compact?"":facing,fits?center:10,fits?startY:nextY);
        }
        if(kiru.swing.modules.RemoteModules.allowed("inventory")&&(preview?HudLayout.previewWidget(HudLayout.Widget.INVENTORY):HudLayout.settings.inventory.visible&&held()))inventory(g,examples);
    }
    private static int metricWidth(String value,String unit,String detail){
        var font=Minecraft.getInstance().font;
        return detail.isEmpty()?94:Math.max(118,16+font.width(detail));
    }
    private static void metric(GuiGraphicsExtractor g, HudLayout.Widget widget, String value, String unit, String detail, int x, int y) {
        var font = Minecraft.getInstance().font;
        int width = metricWidth(value,unit,detail);
        int height = detail.isEmpty()?26:34;
        var box = HudLayout.place(widget, g, width, height, x, y);
        if (WebHud.collecting()) {
            String html = "<div class='telemetry-metric'><span class='telemetry-icon'>"+kiru.swing.ui.ModuleIdentity.svg(kiru.swing.ui.ModuleIdentity.widgetId(widget))+"</span><div><strong>" + WebHud.text(value) + "</strong><span>" + unit + "</span></div></div>";
            if (!detail.isEmpty()) html += "<div class='telemetry-detail'>" + WebHud.text(detail) + "</div>";
            WebHud.panel(widget, box, width, height, html);
            return;
        }
        g.pose().pushMatrix();
        try {
            g.pose().translate(box.x(), box.y()); g.pose().scale(box.scale(), box.scale());
            HudLayout.background(g, widget, width, height);
            kiru.swing.ui.ModuleIdentity.draw(g,kiru.swing.ui.ModuleIdentity.widgetId(widget),6,4,18);
            UiTheme.title(g,font,value,30,7,1.15f,UiTheme.TEXT);
            UiTheme.title(g,font,unit,32+Math.round(font.width(value)*1.15f),10,.65f,kiru.swing.ui.ModuleIdentity.color(kiru.swing.ui.ModuleIdentity.widgetId(widget)));
            if(!detail.isEmpty())UiTheme.title(g,font,detail,30,23,.68f,UiTheme.MUTED);
        } finally { HudLayout.end(g); g.pose().popMatrix(); }
    }

    private static void coordinates(GuiGraphicsExtractor g, String[] axes, String angles, String facing, int x, int y) {
        var widget = HudLayout.Widget.COORDINATES;
        var font = Minecraft.getInstance().font;
        boolean hasDetails = !angles.isEmpty() || !facing.isEmpty();
        // Reserve world-border coordinates without moving neighbouring widgets as the player walks.
        int horizontal = 67, vertical = 45;
        int width = WebHud.collecting() ? (hasDetails ? 142 : 98) : 10 + horizontal * 2 + vertical;
        int height = WebHud.collecting() ? (hasDetails ? 80 : 62) : (hasDetails ? 43 : 32);
        var box = HudLayout.place(widget, g, width, height, x, y);
        if (WebHud.collecting()) {
            var html = new StringBuilder("<div class='coordinate telemetry-position'>");
            for (int i = 0; i < axes.length; i++) html.append("<span><small>").append("XYZ".charAt(i))
                    .append("</small>").append(WebHud.text(axes[i])).append("</span>");
            html.append("</div>");
            if (hasDetails) html.append("<div class='telemetry-orientation'><span>").append(WebHud.text(angles))
                    .append("</span><span>").append(WebHud.text(facing)).append("</span></div>");
            WebHud.panel(widget, box, width, height, html.toString());
            return;
        }
        g.pose().pushMatrix();
        try {
            g.pose().translate(box.x(), box.y()); g.pose().scale(box.scale(), box.scale());
            HudLayout.background(g, widget, width, height);
            for (int i = 0; i < axes.length; i++) {
                int left = 5 + (i == 0 ? 0 : i == 1 ? horizontal : horizontal + vertical);
                UiTheme.title(g,font,String.valueOf("XYZ".charAt(i)),left+3,5,.65f,kiru.swing.ui.ModuleIdentity.color("coordinates"));
                UiTheme.title(g,font,axes[i],left+3,16,.94f,UiTheme.TEXT);
            }
            if (hasDetails) {
                UiTheme.title(g,font,angles,8,32,.65f,UiTheme.MUTED);
                UiTheme.title(g,font,facing,width-8-Math.round(font.width(facing)*.65f),32,.65f,UiTheme.MUTED);
            }
        } finally { HudLayout.end(g); g.pose().popMatrix(); }
    }

    private static void inventory(GuiGraphicsExtractor g,boolean preview){
        var mc=Minecraft.getInstance();int rows=HudLayout.settings.inventoryHotbar?4:3,width=212,height=30+rows*20;
        var size=HudLayout.settings.inventory.bounds(g.guiWidth(),g.guiHeight(),width,height,0,0);
        var box=HudLayout.place(HudLayout.Widget.INVENTORY,g,width,height,(g.guiWidth()-size.width())/2,g.guiHeight()-size.height()-(preview?84:42));
        if(kiru.swing.web.WebHud.collecting()){var html=new StringBuilder(kiru.swing.web.WebHud.header("Inventaire",""));html.append("<div class='inventory-grid'>");for(int row=0;row<rows;row++)for(int col=0;col<9;col++)html.append("<div class='slot'>").append(kiru.swing.web.WebHud.icon(mc.player.getInventory().getItem(UtilityRules.inventorySlot(row,col)),true)).append("</div>");html.append("</div>");kiru.swing.web.WebHud.panel(HudLayout.Widget.INVENTORY,box,width,height+20,html.toString());return;}
        g.pose().pushMatrix();try{g.pose().translate(box.x(),box.y());g.pose().scale(box.scale(),box.scale());HudLayout.background(g,HudLayout.Widget.INVENTORY,width,height);
            UiTheme.title(g,mc.font,"Inventory",10,10,.85f,UiTheme.MUTED);
            for(int row=0;row<rows;row++)for(int col=0;col<9;col++){
                int x=9+col*20,y=26+row*20;UiTheme.rounded(g,x,y,19,19,ClientSkin.RAISED);
                var stack=mc.player.getInventory().getItem(UtilityRules.inventorySlot(row,col));
                g.item(stack,x+2,y+1);g.itemDecorations(mc.font,stack,x+2,y+1);
            }
        }finally{kiru.swing.hud.HudLayout.end(g);g.pose().popMatrix();}
    }
}
