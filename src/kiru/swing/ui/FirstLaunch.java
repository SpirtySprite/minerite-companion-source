package kiru.swing.ui;

import kiru.swing.modules.ModuleSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

public final class FirstLaunch {
    public static boolean pending(){return ModuleSettings.data.setupVersion<1;}
    public static void tick(){var mc=Minecraft.getInstance();if(pending()&&mc.gui.screen() instanceof TitleScreen parent&&mc.gui.overlay()==null)mc.gui.setScreen(new FirstLaunchScreen(parent));}
    public static void finish(){ModuleSettings.data.setupVersion=1;ModuleSettings.save();}
    private FirstLaunch(){}
}
