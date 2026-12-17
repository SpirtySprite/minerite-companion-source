package kiru.swing.hud;
public final class UtilitySettingsScreen extends SettingsScreen {
    private final HudLayout.Widget widget;
    public UtilitySettingsScreen(HudLayout.Widget widget){super(switch(widget){case BPS->"Blocs par seconde";case FPS->"FPS";case COORDINATES->"Coordinates";default->"Inventory preview";},"Live information / adjustable in the HUD editor");this.widget=widget;}
    @Override protected void describe(){
        group("Display");
        if(inWorkbench()){
            slider("Taille du panneau","Échelle du panneau en jeu",()->HudLayout.panel(widget).scale*100,40,250," %",value->{HudLayout.panel(widget).scale=value/100;HudLayout.save();});
            slider("Opacité du fond","Conserve la lisibilité du texte et des valeurs",()->HudLayout.panel(widget).opacity*100,0,100," %",value->{HudLayout.panel(widget).opacity=value/100;HudLayout.save();});
        }else toggle("Enabled","Show this module during gameplay",()->HudLayout.panel(widget).visible,()->{HudLayout.panel(widget).visible=!HudLayout.panel(widget).visible;HudLayout.save();});
        if(widget==HudLayout.Widget.BPS){
            info("Fenêtre de mesure","Blocs observés sur les 30 dernières secondes, pauses comprises",()->"30 s");
            info("Blocs observés","Compte les passages de bloc à air confirmés par le serveur près de vos frappes, y compris le minage de zone",()->Long.toString(MiningRateHud.blocks()));
            info("Précision","Sans compteur personnel fourni par le serveur, le minage simultané à proximité peut affecter l’attribution",()->"≈ Estimation");
            action("Apparence du panneau","Fond, bordure, transparence et taille",()->"Personnaliser",()->minecraft.gui.setScreen(new kiru.swing.ui.HudPanelSettingsScreen(widget,this)));
        }
        if(widget==HudLayout.Widget.COORDINATES){
            toggle("Decimal coordinates","Show one decimal instead of block positions",()->HudLayout.settings.coordinateDecimals,()->{HudLayout.settings.coordinateDecimals=!HudLayout.settings.coordinateDecimals;HudLayout.save();});
            toggle("Yaw and pitch","Show your horizontal and vertical camera angles",()->HudLayout.settings.coordinateAngles,()->{HudLayout.settings.coordinateAngles=!HudLayout.settings.coordinateAngles;HudLayout.save();});
            toggle("Facing direction","Show north, south, east or west",()->HudLayout.settings.coordinateFacing,()->{HudLayout.settings.coordinateFacing=!HudLayout.settings.coordinateFacing;HudLayout.save();});
        }
        if(widget==HudLayout.Widget.INVENTORY){
            action("Maintenir pour afficher","Modifier cette touche dans le gestionnaire de raccourcis",UtilityHud::binding,()->minecraft.gui.setScreen(new kiru.swing.modules.KeybindScreen(this,"key.vector.inventory_preview")));
            toggle("Include hotbar","Show the hotbar below the three inventory rows",()->HudLayout.settings.inventoryHotbar,()->{HudLayout.settings.inventoryHotbar=!HudLayout.settings.inventoryHotbar;HudLayout.save();});
        }
        action("Position and scale","Drag this widget or change its size",()->"Edit HUD",()->minecraft.gui.setScreen(new HudEditor(widget,this)));
    }
}
