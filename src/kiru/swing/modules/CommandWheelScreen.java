package kiru.swing.modules;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CommandWheelScreen extends Screen implements kiru.swing.web.WebUi.SurfaceHost,kiru.swing.web.WebUi.InputHost {
    private int selected = -1;
    private boolean finished;private int webX,webY,webRadius;
    public CommandWheelScreen() { super(kiru.swing.i18n.FrenchUI.component("Command wheel")); }
    @Override protected void init(){kiru.swing.web.WebUi.attach(this,()->{var m=kiru.swing.web.WebUi.page("wheel","Roue de commandes","Relâchez la touche pour exécuter · Échap pour annuler");m.addProperty("selected",selected);var items=new com.google.gson.JsonArray();for(int i=0;i<8;i++){var slot=ModuleSettings.data.wheel.get(i);items.add(kiru.swing.web.WebUi.object("label",slot.label==null||slot.label.isBlank()?"Emplacement vide":slot.label,"command",WheelRules.command(slot.command)));}m.add("items",items);return m;},(id,value)->{},id->{if(minecraft.level==null)return ItemStack.EMPTY;var icons=java.util.List.of(Items.COMPASS,Items.NETHERITE_PICKAXE,Items.ANVIL,Items.GOLD_INGOT,Items.REPEATER,Items.ENDER_PEARL,Items.NETHER_STAR,Items.EMERALD);int at=Integer.parseInt(id);return at>=0&&at<8?new ItemStack(icons.get(at)):ItemStack.EMPTY;});}
    @Override public void drawWebSurface(GuiGraphicsExtractor g,String id,int x,int y,int w,int h){webX=x+w/2;webY=y+h/2;webRadius=Math.min(w,h)/2;}
    @Override public boolean webMouse(int type,double x,double y,int button){if(webRadius>0)selected=WheelRules.sector(x-webX,y-webY,webRadius);if(type==1){finish(button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);return true;}return false;}
    @Override public void tick() {
        if (!minecraft.isWindowActive()) { finish(false); }
        else if (!ModuleHub.wheelHeld()) { finish(true); }
    }
    private void finish(boolean execute) {
        if (finished) { return; }
        finished = true;
        minecraft.gui.setScreen(null);
        if (RemoteModules.allowed("wheel") && execute && selected >= 0 && minecraft.getConnection() != null) {
            String command = WheelRules.command(ModuleSettings.data.wheel.get(selected).command);
            if (!command.isEmpty()) { minecraft.getConnection().sendCommand(command); }
        }
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int cx=width/2,cy=height/2,radius=Math.min(150,Math.min(width,height)/2-24);
        selected=WheelRules.sector(mouseX-cx,mouseY-cy,radius);
        g.fill(0,0,width,height,0x99000000);
        var icons=java.util.List.of(Items.COMPASS,Items.NETHERITE_PICKAXE,Items.ANVIL,Items.GOLD_INGOT,Items.REPEATER,Items.ENDER_PEARL,Items.NETHER_STAR,Items.EMERALD);
        int tileW=Math.max(46,(int)(radius*.54)),tileH=Math.max(32,(int)(radius*.35));
        for(int i=0;i<8;i++){
            double angle=Math.toRadians(i*45-90);int x=cx+(int)(Math.cos(angle)*radius*.82)-tileW/2,y=cy+(int)(Math.sin(angle)*radius*.82)-tileH/2;
            kiru.swing.hud.UiTheme.surface(g,x,y,tileW,tileH,selected==i);
            g.item(new ItemStack(icons.get(i)),x+tileW/2-8,y+4);
            String label=ModuleSettings.data.wheel.get(i).label;if(label==null||label.isBlank())label="Empty slot";
            float scale=Math.min(.8f,(tileW-8f)/Math.max(1,font.width(label)));
            g.pose().pushMatrix();g.pose().translate(x+(tileW-font.width(label)*scale)/2,y+tileH-11);g.pose().scale(scale,scale);kiru.swing.i18n.FrenchUI.menu(g,font,label,0,0,selected==i?kiru.swing.hud.UiTheme.TEXT:kiru.swing.hud.UiTheme.MUTED,false);g.pose().popMatrix();
        }
        String title=selected<0?"Command wheel":ModuleSettings.data.wheel.get(selected).label;
        if(title==null||title.isBlank())title="Empty slot";float scale=Math.min(1,(radius*.8f)/Math.max(1,font.width(title)));
        g.pose().pushMatrix();g.pose().translate(cx-font.width(title)*scale/2,cy-9);g.pose().scale(scale,scale);kiru.swing.i18n.FrenchUI.menu(g,font,title,0,0,kiru.swing.hud.UiTheme.TEXT,false);g.pose().popMatrix();
        kiru.swing.hud.UiTheme.menuTitle(g,font,"Esc to cancel",cx-(int)(font.width("Esc to cancel")*.7)/2,cy+9,.7f,kiru.swing.hud.UiTheme.MUTED);
        if(selected>=0){String command=WheelRules.command(ModuleSettings.data.wheel.get(selected).command);g.centeredText(font,kiru.swing.i18n.FrenchUI.trim(font,command.isEmpty()?"Empty slot":"/"+command,width-24),cx,height-15,kiru.swing.hud.UiTheme.TEXT);}
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) { if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) { finish(true); return true; } finish(false); return true; }
    @Override public void onClose() { finish(false); }
    @Override public boolean isPauseScreen() { return false; }
}
