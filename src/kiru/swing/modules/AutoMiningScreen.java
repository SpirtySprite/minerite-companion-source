package kiru.swing.modules;

import kiru.swing.hud.SettingsScreen;
import java.util.Locale;

public final class AutoMiningScreen extends SettingsScreen {
    private String yaw,pitch;
    public AutoMiningScreen(){
        super("Minage automatique","Regardez dans le sens de la première rangée et démarrez. À chaque bord, la pioche passe à la rangée voisine et repart en sens inverse.");
        var t=ModuleSettings.data.autoMining.target;var p=net.minecraft.client.Minecraft.getInstance().player;
        yaw=fmt(t.configured?t.yaw:p==null?0:ViewTarget.wrapYaw(p.getYRot()));pitch=fmt(t.configured?t.pitch:p==null?0:p.getXRot());
    }
    @Override protected void describe(){
        var s=ModuleSettings.data.autoMining;
        group("Pour commencer","Choisissez votre direction en jeu. Le minage commence à la fermeture du menu.");
        action("Démarrer le minage","Le mode adaptatif garde votre pioche si elle est en bon état, ou en équipe une depuis la barre rapide.",()->AutoMining.active()?"En cours":"Démarrer",AutoMining::start);
        identifyRow("start");
        action("Arrêter le minage","Rend immédiatement le contrôle du déplacement et de la visée",()->AutoMining.active()?"Arrêter":"À l’arrêt",AutoMining::stop);
        identifyRow("stop");
        info("État actuel","Le module explique ses pauses et son activité",AutoMining::status);
        toggle("Mode adaptatif","Le module choisit la pioche, ajuste la visée et adapte l’allure. Changer de mode arrête la session en cours.",()->s.adaptive,()->{if(AutoMining.active())AutoMining.stop();s.adaptive=!s.adaptive;ModuleSettings.save();});
        identifyRow("adaptive");
        info("Pioche détectée","Outil utilisé au démarrage. Entre plusieurs pioches disponibles, la vitesse de base sur la pierre départage les outils.",AutoMining::detectedTool);
        identifyRow("tool");
        info("Zone de minage","Dimensions indiquées sur la pioche et portée du joueur. Sans dimensions connues, le module vise un seul bloc.",AutoMining::dimensions);
        identifyRow("area");
        info("Pendant une interface","Le trajet reprend après la fermeture. Une pioche usée est remplacée si la barre rapide contient une autre pioche en bon état.",()->"En pause");
        group("Touches et rendement","Le mode adaptatif compare automatiquement la marche et le sprint à partir des blocs effectivement confirmés.");
        action("Raccourci de démarrage","Appuyez à nouveau sur cette touche pour arrêter",AutoMining::binding,()->minecraft.gui.setScreen(new KeybindScreen(this,"key.kiru.auto_mining")));
        identifyRow("shortcut");
        toggle("Enable shortcut","Autoriser le raccourci de ce module. Le bouton Démarrer l’active également.",()->ModuleSettings.data.autoMiningEnabled,()->{ModuleSettings.data.autoMiningEnabled=!ModuleSettings.data.autoMiningEnabled;if(!ModuleSettings.data.autoMiningEnabled)AutoMining.stop();ModuleSettings.save();});
        info("Débit observé","Estimation locale des deux dernières secondes ; ce n’est pas un compteur personnel du serveur",AutoMining::rate);
        action("Galeries automatiques","Minage intelligent reste indépendant pour les parcours en galeries",()->"Ouvrir",()->minecraft.gui.setScreen(new SmartMiningScreen()));
        advancedGroup("Commandes manuelles","Toutes les commandes d’origine restent ici. Le maintien en arrière-plan et le choix manuel marche/sprint restent disponibles en désactivant le mode adaptatif.");
        toggle("Walk forward",AutoMining.modeBinding()+" alterne marche et sprint en mode manuel",()->s.forward,()->{s.forward=!s.forward;ModuleSettings.save();});
        identifyRow("forward");
        toggle("Hold mining input","Autoriser le minage pendant une session ; le mode adaptatif n’attaque que les blocs accessibles",()->s.mine,()->{s.mine=!s.mine;if(!s.mine&&minecraft.gameMode!=null)minecraft.gameMode.stopDestroyBlock();ModuleSettings.save();});
        toggle("Optimiser les BPS","En mode manuel : adapter la visée et comparer marche/sprint. Le mode adaptatif le fait automatiquement.",()->s.optimiseBps,()->{s.optimiseBps=!s.optimiseBps;ModuleSettings.save();});
        advancedGroup("Direction enregistrée","Optionnel : utilisez votre direction actuelle, ou retrouvez ici tous les contrôles d’angles d’origine.");
        toggle("Apply direction on start","Utiliser les angles enregistrés pour orienter la première rangée",()->s.applyAngles,()->{s.applyAngles=!s.applyAngles;ModuleSettings.save();});
        field("Yaw","Direction horizontale ; tout nombre fini",()->yaw,v->{yaw=v;message="Direction non enregistrée";});
        field("Pitch","−90 vers le haut / 0 horizontal / 90 vers le bas",()->pitch,v->{pitch=v;message="Direction non enregistrée";});
        action("Capture view","Copier la direction actuelle, sans l’enregistrer immédiatement",()->"Capturer",()->{if(minecraft.player!=null){yaw=fmt(ViewTarget.wrapYaw(minecraft.player.getYRot()));pitch=fmt(minecraft.player.getXRot());message="Cliquez sur Enregistrer la direction pour la conserver";}});
        action("Use saved angles","Copier la cible du module Angles enregistrés",()->"Copier",()->{var t=ModuleSettings.data.viewTarget;if(t.configured){yaw=fmt(t.yaw);pitch=fmt(t.pitch);message="Direction copiée, non enregistrée";}else message="Aucun angle enregistré";});
        action("Save direction","Enregistrer les deux angles pour le prochain démarrage",()->"Enregistrer",this::saveDirection);
    }
    private void saveDirection(){
        try{double a=Double.parseDouble(yaw.strip().replace(',','.')),b=Double.parseDouble(pitch.strip().replace(',','.'));if(!Double.isFinite(a)||!Double.isFinite(b))throw new NumberFormatException();
            var t=ModuleSettings.data.autoMining.target;t.yaw=a;t.pitch=b;t.configured=true;t.sanitize();yaw=fmt(t.yaw);pitch=fmt(t.pitch);ModuleSettings.save();message="Direction enregistrée";
        }catch(NumberFormatException invalid){message="Saisissez des nombres valides pour les deux angles";}
    }
    @Override protected String defaultStatus(){return AutoMining.status();}
    @Override protected void addWebState(com.google.gson.JsonObject model){
        boolean active=AutoMining.active();
        var settings=ModuleSettings.data.autoMining;
        model.add("miningSession",kiru.swing.web.WebUi.object("active",active,"activity",AutoMining.status(),"issue",active?"":AutoMining.startIssue(),
                "mine",settings.mine,"forward",settings.forward));
    }
    private static String fmt(double value){return String.format(Locale.ROOT,"%.3f",value);}
}
