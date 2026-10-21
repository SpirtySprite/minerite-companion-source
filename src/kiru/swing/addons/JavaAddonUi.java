package kiru.swing.addons;

import fr.minerite.companion.api.CompanionApi;
import java.util.function.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

final class JavaAddonUi implements CompanionApi.Ui {
    static final JavaAddonUi INSTANCE = new JavaAddonUi();
    public CompanionApi.Colors colors(){return new CompanionApi.Colors(kiru.swing.hud.UiTheme.TEXT,kiru.swing.hud.UiTheme.MUTED,kiru.swing.hud.UiTheme.ACCENT,kiru.swing.hud.UiTheme.LINE);}
    public java.util.Map<CompanionApi.HudWidget,CompanionApi.HudPlacement> hudLayout(){return JavaAddons.hudLayout();}
    public void text(GuiGraphicsExtractor graphics,String text,int x,int y,int width,float scale,int color,boolean bold){kiru.swing.hud.UiTheme.label(graphics,text,x,y,width,scale,color,bold);}
    public void panel(GuiGraphicsExtractor graphics,int x,int y,int width,int height,int color){kiru.swing.hud.UiTheme.roundedRaw(graphics,x,y,width,height,color);}
    public Screen settingsScreen(Screen parent,String title,String subtitle,Consumer<CompanionApi.SettingsPage> content){return new Page(parent,title,subtitle,content);}
    private static final class Page extends kiru.swing.hud.SettingsScreen {
        private final Screen parent;
        private final Consumer<CompanionApi.SettingsPage> content;
        Page(Screen parent,String title,String subtitle,Consumer<CompanionApi.SettingsPage> content){super(title,subtitle);this.parent=parent;this.content=java.util.Objects.requireNonNull(content);}
        @Override protected void describe(){content.accept(new CompanionApi.SettingsPage(){
            public void group(String title){Page.this.group(title);}
            public void info(String title,String help,Supplier<String> value){Page.this.info(title,help,value);}
            public void action(String title,String help,Supplier<String> value,Runnable callback){Page.this.action(title,help,value,callback);}
            public void toggle(String title,String help,BooleanSupplier value,Runnable callback){Page.this.toggle(title,help,value,callback);}
            public void number(String title,String help,DoubleSupplier value,double minimum,double maximum,String suffix,DoubleConsumer change){Page.this.slider(title,help,value,minimum,maximum,suffix,change);}
            public void text(String title,String help,Supplier<String> value,Consumer<String> change){Page.this.field(title,help,value,change);}
        });}
        @Override protected String backLabel(){return "Retour";}
        @Override public void onClose(){minecraft.gui.setScreen(parent);}
    }
    private JavaAddonUi(){}
}
