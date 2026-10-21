package kiru.swing.modules;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CommandWheelScreen extends Screen {
    private int selected = -1;
    private boolean finished;
    public CommandWheelScreen() { super(kiru.swing.i18n.FrenchUI.component("Command wheel")); }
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
            kiru.swing.hud.UiTheme.rounded(g,x,y,tileW,tileH,selected==i?0xFF454545:0xF0242424);
            g.item(new ItemStack(icons.get(i)),x+tileW/2-8,y+4);
            String label=ModuleSettings.data.wheel.get(i).label;if(label==null)label="Empty slot";
            float scale=Math.min(.8f,(tileW-8f)/Math.max(1,font.width(label)));
            g.pose().pushMatrix();g.pose().translate(x+(tileW-font.width(label)*scale)/2,y+tileH-11);g.pose().scale(scale,scale);kiru.swing.i18n.FrenchUI.menu(g,font,label,0,0,selected==i?kiru.swing.hud.UiTheme.TEXT:kiru.swing.hud.UiTheme.MUTED,false);g.pose().popMatrix();
        }
        String title=selected<0?"Command wheel":ModuleSettings.data.wheel.get(selected).label;
        if(title==null)title="Empty slot";float scale=Math.min(1,(radius*.8f)/Math.max(1,font.width(title)));
        g.pose().pushMatrix();g.pose().translate(cx-font.width(title)*scale/2,cy-9);g.pose().scale(scale,scale);kiru.swing.i18n.FrenchUI.menu(g,font,title,0,0,kiru.swing.hud.UiTheme.TEXT,false);g.pose().popMatrix();
        kiru.swing.hud.UiTheme.menuTitle(g,font,"Esc to cancel",cx-(int)(font.width("Esc to cancel")*.7)/2,cy+9,.7f,kiru.swing.hud.UiTheme.MUTED);
        if(selected>=0){String command=WheelRules.command(ModuleSettings.data.wheel.get(selected).command);g.centeredText(font,kiru.swing.i18n.FrenchUI.trim(font,command.isEmpty()?"Empty slot":"/"+command,width-24),cx,height-15,kiru.swing.hud.UiTheme.TEXT);}
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) { if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) { finish(true); return true; } finish(false); return true; }
    @Override public void onClose() { finish(false); }
    @Override public boolean isPauseScreen() { return false; }
}
