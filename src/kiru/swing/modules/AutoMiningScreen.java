package kiru.swing.modules;

import kiru.swing.hud.SettingsScreen;

public final class AutoMiningScreen extends SettingsScreen {
    public AutoMiningScreen(){
        super(ModuleCatalog.name("auto"),"Visez un bloc avec votre pioche. Au démarrage, vous vous alignez sur son centre puis minez jusqu’au bord.");
    }
    @Override protected void describe(){
        group("Trajet","La largeur creusée par votre pioche détermine le décalage. Deux blocs séparent les galeries.");
        action("Démarrer le minage","Utiliser la pioche en main et le bloc visé",()->AutoMining.active()?"En cours":"Démarrer",AutoMining::start);
        identifyRow("start");
        action("Arrêter le minage","Rendre le contrôle du déplacement et de la visée",()->AutoMining.active()?"Arrêter":"À l’arrêt",AutoMining::stop);
        identifyRow("stop");
        info("État actuel","Activité de la session",AutoMining::status);
        info("Pioche en main","Pioche utilisée pour cette galerie",AutoMining::detectedTool);
        identifyRow("tool");
        info("Zone de minage","Dimensions indiquées sur la pioche et largeur observée en jeu",AutoMining::dimensions);
        identifyRow("area");
        action("Raccourci de démarrage","Appuyez à nouveau sur cette touche pour arrêter",AutoMining::binding,()->minecraft.gui.setScreen(new KeybindScreen(this,"key.vector.auto_mining")));
        identifyRow("shortcut");
        toggle("Enable shortcut","Autoriser le raccourci de ce module",()->ModuleSettings.data.autoMiningEnabled,()->{ModuleSettings.data.autoMiningEnabled=!ModuleSettings.data.autoMiningEnabled;if(!ModuleSettings.data.autoMiningEnabled)AutoMining.stop();ModuleSettings.save();});
    }
    @Override protected String defaultStatus(){return AutoMining.status();}
    @Override protected void addWebState(com.google.gson.JsonObject model){
        boolean active=AutoMining.active();
        model.add("miningSession",kiru.swing.web.WebUi.object("active",active,"activity",AutoMining.status(),"issue",active?"":AutoMining.startIssue()));
    }
}
