package kiru.swing.hud;
public final class UtilitySettingsScreen extends SettingsScreen {
    private final HudLayout.Widget widget;
    public UtilitySettingsScreen(HudLayout.Widget widget){super(switch(widget){case FPS->"FPS";case COORDINATES->"Coordinates";default->"Inventory preview";},"Live information / adjustable in the HUD editor");this.widget=widget;}
    @Override protected void describe(){
        group("Display");toggle("Enabled","Show this module during gameplay",()->HudLayout.panel(widget).visible,()->{HudLayout.panel(widget).visible=!HudLayout.panel(widget).visible;HudLayout.save();});
        if(widget==HudLayout.Widget.COORDINATES){
            toggle("Decimal coordinates","Show one decimal instead of block positions",()->HudLayout.settings.coordinateDecimals,()->{HudLayout.settings.coordinateDecimals=!HudLayout.settings.coordinateDecimals;HudLayout.save();});
            toggle("Yaw and pitch","Show your horizontal and vertical camera angles",()->HudLayout.settings.coordinateAngles,()->{HudLayout.settings.coordinateAngles=!HudLayout.settings.coordinateAngles;HudLayout.save();});
            toggle("Facing direction","Show north, south, east or west",()->HudLayout.settings.coordinateFacing,()->{HudLayout.settings.coordinateFacing=!HudLayout.settings.coordinateFacing;HudLayout.save();});
        }
        if(widget==HudLayout.Widget.INVENTORY){
            action("Maintenir pour afficher","Modifier cette touche dans le gestionnaire de raccourcis",UtilityHud::binding,()->minecraft.gui.setScreen(new kiru.swing.modules.KeybindScreen()));
            toggle("Include hotbar","Show the hotbar below the three inventory rows",()->HudLayout.settings.inventoryHotbar,()->{HudLayout.settings.inventoryHotbar=!HudLayout.settings.inventoryHotbar;HudLayout.save();});
        }
        action("Position and scale","Drag this widget or change its size",()->"Edit HUD",()->minecraft.gui.setScreen(new HudEditor(widget)));
    }
}
